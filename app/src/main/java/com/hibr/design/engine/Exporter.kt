package com.hibr.design.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.hibr.design.data.Services
import com.hibr.design.model.Doc
import java.io.File
import java.io.FileOutputStream

object Exporter {
    private fun renderer() = Renderer(Services.fonts) { Services.images.getBlocking(it) }

    /** PNG بدقة المستند الكاملة. يعمل في خيط خلفي. */
    fun exportPng(ctx: Context, doc: Doc): Uri? {
        var bmp: Bitmap? = null
        val tmp = File(ctx.cacheDir, "hibr_${System.currentTimeMillis()}.png")
        return try {
            val b = Bitmap.createBitmap(doc.width, doc.height, Bitmap.Config.ARGB_8888)
            bmp = b
            renderer().draw(Canvas(b), doc)
            FileOutputStream(tmp).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            MediaSaver.savePng(ctx, tmp)
        } catch (e: Throwable) {
            null
        } finally {
            bmp?.recycle()
            tmp.delete()
        }
    }

    /** PDF بصفحة واحدة، بحجم مناسب للطباعة (150 نقطة/إنش). النصوص تبقى نصوصًا قابلة للتكبير. */
    fun exportPdf(ctx: Context, doc: Doc): Uri? {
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
            MediaSaver.savePdf(ctx, tmp)
        } catch (e: Throwable) {
            null
        } finally {
            pdf.close()
            tmp.delete()
        }
    }
}
