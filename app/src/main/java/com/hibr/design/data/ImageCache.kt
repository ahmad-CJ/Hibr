package com.hibr.design.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ImageCache(private val ctx: Context) {

    data class Imported(val path: String, val width: Int, val height: Int)

    /** يتغيّر كلما انتهى تحميل صورة، فتُعاد رسم اللوحة. */
    var version by mutableIntStateOf(0)
        private set

    private val dir = File(ctx.filesDir, "images").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loading = HashSet<String>()
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtLeast(16 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** غير حاجب: يرجع الصورة إن كانت جاهزة، وإلا يبدأ تحميلها ويرجع null. استدعِه من الخيط الرئيسي. */
    fun get(path: String): Bitmap? {
        if (path.isEmpty()) return null
        cache.get(path)?.let { return it }
        if (loading.add(path)) {
            scope.launch {
                val bmp = decodeFile(path, 2048)
                if (bmp != null) cache.put(path, bmp)
                withContext(Dispatchers.Main) {
                    loading.remove(path)
                    version++
                }
            }
        }
        return null
    }

    /** حاجب: للتصدير. */
    fun getBlocking(path: String): Bitmap? {
        if (path.isEmpty()) return null
        cache.get(path)?.let { return it }
        val bmp = decodeFile(path, 2048) ?: return null
        cache.put(path, bmp)
        return bmp
    }

    private fun decodeFile(path: String, maxSide: Int): Bitmap? = try {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (path.startsWith("asset:")) {
            val a = path.removePrefix("asset:")
            ctx.assets.open(a).use { BitmapFactory.decodeStream(it, null, o) }
            val o2 = BitmapFactory.Options().apply { inSampleSize = sampleFor(o.outWidth, o.outHeight, maxSide) }
            ctx.assets.open(a).use { BitmapFactory.decodeStream(it, null, o2) }
        } else {
            BitmapFactory.decodeFile(path, o)
            val o2 = BitmapFactory.Options().apply { inSampleSize = sampleFor(o.outWidth, o.outHeight, maxSide) }
            BitmapFactory.decodeFile(path, o2)
        }
    } catch (e: Throwable) {
        null
    }

    private fun sampleFor(w: Int, h: Int, maxSide: Int): Int {
        var s = 1
        while (w / (s * 2) >= maxSide || h / (s * 2) >= maxSide) s *= 2
        return s
    }

    /** يحفظ صورة (بخلفية شفافة مثلًا) كـ PNG في مساحة التطبيق ويرجع مسارها. */
    fun saveBitmap(bmp: Bitmap): Imported? = try {
        val file = File(dir, UUID.randomUUID().toString() + ".png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Imported(file.absolutePath, bmp.width, bmp.height)
    } catch (e: Throwable) {
        null
    }

    /** ينسخ الصورة المختارة إلى مساحة التطبيق بحجم معقول (حتى 2560 بكسل) ويصحّح اتجاهها. */
    fun import(uri: Uri): Imported? = try {
        val resolver = ctx.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) {
            null
        } else {
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleFor(o.outWidth, o.outHeight, 2560) }
            var bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (bmp == null) {
                null
            } else {
                val orientation = resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                val m = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
                }
                if (!m.isIdentity) {
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    if (rotated !== bmp) bmp.recycle()
                    bmp = rotated
                }
                val outBmp: Bitmap = bmp
                val hasAlpha = outBmp.hasAlpha()
                val file = File(dir, UUID.randomUUID().toString() + if (hasAlpha) ".png" else ".jpg")
                FileOutputStream(file).use {
                    if (hasAlpha) outBmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                    else outBmp.compress(Bitmap.CompressFormat.JPEG, 92, it)
                }
                val result = Imported(file.absolutePath, outBmp.width, outBmp.height)
                outBmp.recycle()
                result
            }
        }
    } catch (e: Throwable) {
        null
    }
}
