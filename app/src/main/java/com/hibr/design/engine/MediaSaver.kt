package com.hibr.design.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** نتيجة الحفظ: إمّا uri أو سبب الفشل (يُعرض للمستخدم لتسهيل التشخيص). */
class SaveResult(val uri: Uri?, val error: String?)

/** يحفظ الملفات الناتجة في المعرض (صور/فيديو) أو التنزيلات (PDF). */
object MediaSaver {
    fun saveVideo(ctx: Context, file: File): SaveResult = save(
        ctx, file, "Hibr_${System.currentTimeMillis()}.mp4", "video/mp4",
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_MOVIES,
    )

    fun savePng(ctx: Context, file: File): SaveResult = save(
        ctx, file, "Hibr_${System.currentTimeMillis()}.png", "image/png",
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_PICTURES,
    )

    fun savePdf(ctx: Context, file: File): SaveResult {
        val name = "Hibr_${System.currentTimeMillis()}.pdf"
        return if (Build.VERSION.SDK_INT >= 29) {
            insertQ(ctx, file, name, "application/pdf", MediaStore.Downloads.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_DOWNLOADS + "/Hibr")
        } else {
            copyLegacy(ctx, file, name, Environment.DIRECTORY_DOWNLOADS)
        }
    }

    private fun save(ctx: Context, file: File, name: String, mime: String, collection: Uri, dir: String): SaveResult =
        if (Build.VERSION.SDK_INT >= 29) insertQ(ctx, file, name, mime, collection, "$dir/Hibr")
        else copyLegacy(ctx, file, name, dir)

    private fun insertQ(ctx: Context, file: File, name: String, mime: String, collection: Uri, relPath: String): SaveResult {
        val resolver = ctx.contentResolver
        if (!file.exists() || file.length() == 0L) return SaveResult(null, "empty output file")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        var uri: Uri? = null
        return try {
            uri = resolver.insert(collection, values) ?: return SaveResult(null, "MediaStore insert returned null")
            val pfd = resolver.openFileDescriptor(uri, "w")
            if (pfd != null) {
                pfd.use { p ->
                    FileOutputStream(p.fileDescriptor).use { out ->
                        file.inputStream().use { input -> input.copyTo(out, 1 shl 20) }
                        out.flush()
                    }
                }
            } else {
                resolver.openOutputStream(uri, "w")?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out, 1 shl 20) }
                } ?: return SaveResult(null, "cannot open output stream")
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SaveResult(uri, null)
        } catch (e: Throwable) {
            try { uri?.let { resolver.delete(it, null, null) } } catch (_: Throwable) {}
            SaveResult(null, "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    /** أندرويد 9 وما دون: مجلد التطبيق الخاص (بدون أذونات تخزين). */
    private fun copyLegacy(ctx: Context, file: File, name: String, dirType: String): SaveResult = try {
        val dir = File(ctx.getExternalFilesDir(dirType), "Hibr").apply { mkdirs() }
        val dest = File(dir, name)
        file.copyTo(dest, overwrite = true)
        SaveResult(Uri.fromFile(dest), null)
    } catch (e: Throwable) {
        SaveResult(null, "${e.javaClass.simpleName}: ${e.message}")
    }

    /** مشاركة ملف مؤقت مباشرة عبر FileProvider (حل بديل إن تعذّر الحفظ في المعرض). */
    fun shareTempFile(ctx: Context, file: File, mime: String) {
        try {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
        }
    }
}
