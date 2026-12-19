package com.hibr.design.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** مقاطع موسيقى مدمجة أصلية + موسيقى يضيفها المستخدم من جهازه. */
class MusicStore(private val ctx: Context) {

    data class Track(val id: String, val ar: String, val en: String, val mood: String, val user: Boolean)

    private val userDir = File(ctx.filesDir, "music").apply { mkdirs() }

    val appTracks = listOf(
        Track("asset:music/dawn.ogg", "فجر", "Dawn", "ambient", false),
        Track("asset:music/neon.ogg", "نيون", "Neon", "synthwave", false),
        Track("asset:music/oud.ogg", "ليالي العود", "Oud Nights", "oriental", false),
        Track("asset:music/lofi.ogg", "هدوء", "Lo-fi Calm", "lofi", false),
    )

    var userTracks by mutableStateOf(loadUser())
        private set

    private fun loadUser(): List<Track> =
        (userDir.listFiles() ?: emptyArray()).filter { it.isFile }.sortedBy { it.name }.map {
            val n = it.name.substringAfter('_', it.name).substringBeforeLast('.').replace('_', ' ')
            Track("user:${it.name}", n, n, "user", true)
        }

    fun importTrack(uri: Uri): Boolean = try {
        val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "music.mp3"
        val ext = name.substringAfterLast('.', "mp3").lowercase().filter { it.isLetterOrDigit() }.ifBlank { "mp3" }
        val base = name.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9-]"), "_").ifBlank { "track" }
        val file = File(userDir, "${System.currentTimeMillis()}_$base.$ext")
        val ok = ctx.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { input.copyTo(it) }
            true
        } ?: false
        if (ok) {
            // تأكد أن الملف يمكن تشغيله فعلاً
            val mp = MediaPlayer()
            try {
                mp.setDataSource(file.absolutePath)
                mp.prepare()
            } catch (e: Exception) {
                file.delete()
                mp.release()
                throw e
            }
            mp.release()
            userTracks = loadUser()
        }
        ok
    } catch (e: Exception) {
        false
    }

    fun find(id: String): Track? = (appTracks + userTracks).firstOrNull { it.id == id }

    fun file(id: String): File? = if (id.startsWith("user:")) File(userDir, id.removePrefix("user:")) else null

    fun createPlayer(id: String): MediaPlayer? {
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            if (id.startsWith("asset:")) {
                ctx.assets.openFd(id.removePrefix("asset:")).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            } else {
                val f = file(id) ?: return null
                mp.setDataSource(f.absolutePath)
            }
            mp.prepare()
            mp.isLooping = true
            mp
        } catch (e: Exception) {
            mp.release()
            null
        }
    }
}
