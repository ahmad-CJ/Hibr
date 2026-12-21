package com.hibr.design.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import com.hibr.design.data.Services
import com.hibr.design.model.Doc
import java.io.File
import java.io.FileOutputStream

object Exporter {
    private fun renderer() = Renderer(Services.fonts) { Services.images.getBlocking(it) }

    /** PNG مؤقت بدقة المستند الكاملة. يعمل في خيط خلفي. */
    fun pngFile(ctx: Context, doc: Doc): File? {
        var bmp: Bitmap? = null
        val tmp = File(ctx.cacheDir, "hibr_${System.currentTimeMillis()}.png")
        return try {
            val b = Bitmap.createBitmap(doc.width, doc.height, Bitmap.Config.ARGB_8888)
            bmp = b
            renderer().draw(Canvas(b), doc)
            FileOutputStream(tmp).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            tmp
        } catch (e: Throwable) {
            tmp.delete()
            null
        } finally {
            bmp?.recycle()
        }
    }

    /** PDF مؤقت بصفحة واحدة (150 نقطة/إنش). النصوص تبقى نصوصًا قابلة للتكبير. */
    fun pdfFile(ctx: Context, doc: Doc): File? {
        val tmp = File(ctx.cacheDir, "hibr_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        return try {
            val k = 72f / 150f
            val pw = (doc.width * k).toInt().coerceAtLeast(1)
            val ph = (doc.height * k).toInt().coerceAtLeast(1)
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pw, ph, 1).create())
            val c = page.canvas
            c.scale(k, k)
            renderer().draw(c, doc)
            pdf.finishPage(page)
            FileOutputStream(tmp).use { pdf.writeTo(it) }
            tmp
        } catch (e: Throwable) {
            tmp.delete()
            null
        } finally {
            pdf.close()
        }
    }
}
