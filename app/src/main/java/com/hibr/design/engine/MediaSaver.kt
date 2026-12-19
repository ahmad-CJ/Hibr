package com.hibr.design.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** يحفظ الملفات الناتجة في المعرض (صور/فيديو) أو التنزيلات (PDF). */
object MediaSaver {
    fun saveVideo(ctx: Context, file: File): Uri? = save(
        ctx, file, "Hibr_${System.currentTimeMillis()}.mp4", "video/mp4",
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_MOVIES,
    )

    fun savePng(ctx: Context, file: File): Uri? = save(
        ctx, file, "Hibr_${System.currentTimeMillis()}.png", "image/png",
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_PICTURES,
    )

    fun savePdf(ctx: Context, file: File): Uri? {
        val name = "Hibr_${System.currentTimeMillis()}.pdf"
        return if (Build.VERSION.SDK_INT >= 29) {
            insertQ(ctx, file, name, "application/pdf", MediaStore.Downloads.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_DOWNLOADS + "/Hibr")
        } else {
            copyLegacy(ctx, file, name, Environment.DIRECTORY_DOWNLOADS)
        }
    }

    private fun save(ctx: Context, file: File, name: String, mime: String, collection: Uri, dir: String): Uri? =
        if (Build.VERSION.SDK_INT >= 29) insertQ(ctx, file, name, mime, collection, "$dir/Hibr")
        else copyLegacy(ctx, file, name, dir)

    private fun insertQ(ctx: Context, file: File, name: String, mime: String, collection: Uri, relPath: String): Uri? {
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            null
        }
    }

    /** أندرويد 9 وما دون: مجلد التطبيق الخاص (بدون أذونات تخزين). */
    private fun copyLegacy(ctx: Context, file: File, name: String, dirType: String): Uri? = try {
        val dir = File(ctx.getExternalFilesDir(dirType), "Hibr").apply { mkdirs() }
        val dest = File(dir, name)
        file.copyTo(dest, overwrite = true)
        Uri.fromFile(dest)
    } catch (e: Exception) {
        null
    }
}
