package com.hibr.design.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hibr.design.Config
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * الخطوط المدمجة (فهرس assets/fonts/fonts.json) + خطوط المستخدم المستوردة.
 * المعرّف: "asset:<file>[#wght=700]" أو "user:<file>".
 */
class FontStore(private val ctx: Context) {

    data class Item(
        val id: String,
        val name: String,
        val family: String,
        val arabic: Boolean,
        val cat: String,
        val user: Boolean,
        /** true = الخط غير مدمج في التطبيق ويُحمَّل من Cloudflare عند الحاجة. */
        val remote: Boolean = false,
        val size: Long = 0L,
        val sha: String = "",
    ) {
        val file: String get() = id.removePrefix("asset:").substringBefore('#')
    }

    private val cache = HashMap<String, Typeface>()
    private val userDir = File(ctx.filesDir, "fonts").apply { mkdirs() }
    private val remoteDir = File(ctx.filesDir, "fontcache").apply { mkdirs() }
    private val bundled: Set<String> = (ctx.assets.list("fonts") ?: emptyArray()).toSet()

    /** يزداد عند اكتمال تنزيل خط، لتُعاد رسم النصوص. */
    var version by mutableIntStateOf(0)
        private set

    /** ملف الخط -> نسبة التقدّم (0..1) أثناء التنزيل. */
    var downloading by mutableStateOf<Map<String, Float>>(emptyMap())
        private set

    /** فهرس الخطوط: المدمج + المحدّث من Cloudflare (يُحدَّث بدون تحديث التطبيق). */
    var appFonts by mutableStateOf(loadCatalog())
        private set

    private val catalogFile = File(ctx.filesDir, "fontcatalog.json")

    private fun parseCatalog(text: String): List<Item> {
        val arr = JSONArray(text)
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Item(
                "asset:" + o.getString("id"), o.getString("name"), o.getString("family"),
                o.getBoolean("ar"), o.getString("cat"), false,
                o.optBoolean("r", false), o.optLong("size", 0L), o.optString("sha", ""),
            )
        }
    }

    private fun loadCatalog(): List<Item> {
        val base = try {
            parseCatalog(ctx.assets.open("fonts/fonts.json").bufferedReader().use { it.readText() })
        } catch (e: Throwable) {
            emptyList()
        }
        val cached = try {
            if (File(ctx.filesDir, "fontcatalog.json").exists()) parseCatalog(File(ctx.filesDir, "fontcatalog.json").readText()) else emptyList()
        } catch (e: Throwable) {
            emptyList()
        }
        val ids = base.map { it.id }.toHashSet()
        return base + cached.filter { it.id !in ids }
    }

    /** يجلب أحدث فهرس للخطوط من Cloudflare (في الخلفية). يفشل بصمت إن لم يتوفر إنترنت. */
    suspend fun refreshCatalog() = withContext(Dispatchers.IO) {
        try {
            val conn = URL("${Config.FONTS_BASE_URL}/fonts/fonts.json").openConnection() as HttpURLConnection
            conn.connectTimeout = 8_000
            conn.readTimeout = 15_000
            if (conn.responseCode == 200) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                parseCatalog(text) // تحقق من الصلاحية قبل الحفظ
                catalogFile.writeText(text)
                val merged = loadCatalog()
                withContext(Dispatchers.Main) { appFonts = merged }
            }
            conn.disconnect()
        } catch (_: Throwable) {
        }
    }

    private fun loadUserFonts(): List<Item> =
        (userDir.listFiles() ?: emptyArray())
            .filter { it.isFile }
            .sortedBy { it.name }
            .map {
                val n = it.name.substringAfter('_', it.name).substringBeforeLast('.').replace('-', ' ').replace('_', ' ')
                Item("user:${it.name}", n, n, true, "user", true)
            }

    fun isAvailable(id: String): Boolean = when {
        id.startsWith("user:") -> File(userDir, id.removePrefix("user:")).exists()
        id.startsWith("asset:") -> {
            val file = id.removePrefix("asset:").substringBefore('#')
            file in bundled || File(remoteDir, file).exists()
        }
        else -> true
    }

    fun typeface(id: String): Typeface = synchronized(cache) {
        cache[id]?.let { return it }
        val tf = load(id) ?: return Typeface.DEFAULT
        cache[id] = tf
        tf
    }

    private fun load(id: String): Typeface? = try {
        when {
            id.startsWith("asset:") -> {
                val spec = id.removePrefix("asset:")
                val file = spec.substringBefore('#')
                val variation = if (spec.contains('#')) spec.substringAfter('#') else ""
                val wght = Regex("wght=(\\d+)").find(variation)?.groupValues?.get(1)
                val inAssets = file in bundled
                val cached = File(remoteDir, file)
                if (!inAssets && !cached.exists()) {
                    null
                } else {
                    var tf: Typeface? = null
                    if (wght != null && Build.VERSION.SDK_INT >= 26) {
                        val b = if (inAssets) Typeface.Builder(ctx.assets, "fonts/$file") else Typeface.Builder(cached)
                        tf = b.setFontVariationSettings("'wght' $wght").build()
                    }
                    tf ?: if (inAssets) Typeface.createFromAsset(ctx.assets, "fonts/$file") else Typeface.createFromFile(cached)
                }
            }
            id.startsWith("user:") -> Typeface.createFromFile(File(userDir, id.removePrefix("user:")))
            else -> Typeface.DEFAULT
        }
    } catch (e: Exception) {
        null
    }

    /** يحمّل ملف الخط من Cloudflare إن لم يكن موجودًا. يرجع true إن صار الخط متاحًا. */
    suspend fun download(item: Item): Boolean = withContext(Dispatchers.IO) {
        if (isAvailable(item.id)) return@withContext true
        val file = item.file
        if (downloading.containsKey(file)) return@withContext false
        downloading = downloading + (file to 0f)
        val part = File(remoteDir, "$file.part")
        var ok = false
        try {
            val conn = URL("${Config.FONTS_BASE_URL}/fonts/$file").openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            if (conn.responseCode == 200) {
                val total = if (item.size > 0) item.size else conn.contentLengthLong
                val md = MessageDigest.getInstance("SHA-256")
                var read = 0L
                conn.inputStream.use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            md.update(buf, 0, n)
                            read += n
                            if (total > 0) downloading = downloading + (file to (read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                val hex = md.digest().joinToString("") { "%02x".format(it) }
                val sizeOk = item.size <= 0 || read == item.size
                val shaOk = item.sha.isEmpty() || hex.equals(item.sha, ignoreCase = true)
                if (sizeOk && shaOk && part.renameTo(File(remoteDir, file))) ok = true
            }
            conn.disconnect()
        } catch (e: Exception) {
            ok = false
        }
        if (!ok) part.delete()
        downloading = downloading - file
        if (ok) {
            synchronized(cache) { cache.keys.removeAll { it.startsWith("asset:$file") } }
            withContext(Dispatchers.Main) { version++ }
        }
        ok
    }

    /** يتأكد من توفر كل الخطوط المطلوبة (مثلًا قبل فتح مشروع أو التصدير). */
    suspend fun ensure(ids: Collection<String>): Boolean {
        var all = true
        for (id in ids.distinct()) {
            if (isAvailable(id)) continue
            val item = appFonts.firstOrNull { it.file == id.removePrefix("asset:").substringBefore('#') }
            if (item == null || !download(item)) all = false
        }
        return all
    }

    /** يستورد ملف خط (TTF / OTF / TTC). يرجع true عند النجاح. */
    fun importFont(uri: Uri): Boolean {
        return try {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return false
            if (bytes.size < 12 || bytes.size > 30_000_000 || !looksLikeFont(bytes)) return false
            val display = displayName(uri) ?: "font.ttf"
            val safe = display.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val ext = if (bytes[0] == 'O'.code.toByte()) "otf" else "ttf"
            val base = safe.substringBeforeLast('.').ifBlank { "font" }
            val file = File(userDir, "${System.currentTimeMillis()}_$base.$ext")
            file.writeBytes(bytes)
            Typeface.createFromFile(file)
            userFonts = loadUserFonts()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun looksLikeFont(b: ByteArray): Boolean {
        fun at(vararg v: Int) = v.indices.all { b[it].toInt() and 0xFF == v[it] }
        return at(0x00, 0x01, 0x00, 0x00) ||
            at('O'.code, 'T'.code, 'T'.code, 'O'.code) ||
            at('t'.code, 'r'.code, 'u'.code, 'e'.code) ||
            at('t'.code, 't'.code, 'c'.code, 'f'.code)
    }

    private fun displayName(uri: Uri): String? =
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
}
