package com.hibr.design.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.hibr.design.data.FontStore
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import com.hibr.design.model.LayerType
import kotlin.math.max
import kotlin.math.min

/**
 * محرك الرسم الوحيد في التطبيق. نفس الدالة تُستخدم للشاشة والصور المصغّرة والتصدير،
 * وستُستخدم لاحقاً لكتابة كل فريم من الفيديو.
 */
class Renderer(
    private val fonts: FontStore,
    private val imageProvider: (String) -> Bitmap?,
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val src = Rect()

    private class TextEntry(val layout: StaticLayout, val paint: TextPaint)

    private val textCache = HashMap<String, TextEntry>()
    private val anim = Anim.State()
    private var opacity = 1f

    /** t: زمن الحركة بالثواني. القيمة الافتراضية = الحالة النهائية الثابتة. */
    fun draw(canvas: Canvas, doc: Doc, t: Float = Float.MAX_VALUE) {
        drawBackground(canvas, doc)
        for (l in doc.layers) drawLayer(canvas, l, doc, t)
    }

    fun textHeight(l: Layer): Float = textEntry(l).layout.height.toFloat()

    private fun drawBackground(canvas: Canvas, doc: Doc) {
        val w = doc.width.toFloat()
        val h = doc.height.toFloat()
        val b2 = doc.bg2
        if (b2 != null) {
            fill.shader = LinearGradient(0f, 0f, w * 0.35f, h, doc.bg1.toInt(), b2.toInt(), Shader.TileMode.CLAMP)
            fill.alpha = 255
        } else {
            fill.shader = null
            fill.color = doc.bg1.toInt()
        }
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null
        if (doc.bgImage.isNotEmpty()) {
            val bmp = imageProvider(doc.bgImage)
            if (bmp != null) {
                val bw = bmp.width.toFloat()
                val bh = bmp.height.toFloat()
                val sc = max(w / bw, h / bh)
                val sw = w / sc
                val sh = h / sc
                src.set(((bw - sw) / 2f).toInt(), ((bh - sh) / 2f).toInt(), ((bw + sw) / 2f).toInt(), ((bh + sh) / 2f).toInt())
                rect.set(0f, 0f, w, h)
                bmpPaint.alpha = 255
                canvas.drawBitmap(bmp, src, rect, bmpPaint)
            }
        }
    }

    private fun drawLayer(canvas: Canvas, l: Layer, doc: Doc, t: Float) {
        Anim.eval(l, doc.width, doc.height, t, anim)
        opacity = l.opacity * anim.opacity
        if (opacity <= 0.002f || anim.scale <= 0.001f) return
        canvas.save()
        canvas.translate(l.cx + anim.dx, l.cy + anim.dy)
        val rot = l.rotation + anim.rot
        if (rot != 0f) canvas.rotate(rot)
        if (anim.scale != 1f) canvas.scale(anim.scale, anim.scale)
        when (l.type) {
            LayerType.TEXT -> drawText(canvas, l)
            LayerType.SHAPE -> drawShape(canvas, l)
            LayerType.IMAGE -> drawImage(canvas, l)
        }
        canvas.restore()
    }

    private fun alphaOf(color: Int, opacity: Float): Int =
        ((color ushr 24) * opacity.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)

    private fun textEntry(l: Layer): TextEntry {
        val key = "${l.text}|${l.fontId}|${l.fontSize}|${l.w.toInt()}|${l.align}|${fonts.version}"
        textCache[key]?.let { return it }
        if (textCache.size > 80) textCache.clear()
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = l.fontSize
            typeface = fonts.typeface(l.fontId)
        }
        val alignment = when (l.align) {
            0 -> Layout.Alignment.ALIGN_NORMAL
            2 -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        val width = max(1, l.w.toInt())
        val layout = StaticLayout.Builder.obtain(l.text, 0, l.text.length, tp, width)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.15f)
            .build()
        val entry = TextEntry(layout, tp)
        textCache[key] = entry
        return entry
    }

    private fun drawText(canvas: Canvas, l: Layer) {
        val e = textEntry(l)
        val c = l.color.toInt()
        e.paint.color = c
        e.paint.alpha = alphaOf(c, opacity)
        canvas.translate(-l.w / 2f, -e.layout.height / 2f)
        e.layout.draw(canvas)
    }

    private fun drawShape(canvas: Canvas, l: Layer) {
        ShapePaths.buildLayer(path, l)
        val c1 = l.color.toInt()
        val c2 = l.color2
        if (c2 != null) {
            fill.shader = LinearGradient(-l.w / 2f, -l.h / 2f, l.w / 2f, l.h / 2f, c1, c2.toInt(), Shader.TileMode.CLAMP)
            fill.alpha = alphaOf(c1, opacity)
        } else {
            fill.shader = null
            fill.color = c1
            fill.alpha = alphaOf(c1, opacity)
        }
        canvas.drawPath(path, fill)
        fill.shader = null
    }

    private fun drawImage(canvas: Canvas, l: Layer) {
        val hw = l.w / 2f
        val hh = l.h / 2f
        rect.set(-hw, -hh, hw, hh)
        val bmp = imageProvider(l.imagePath)
        if (bmp == null) {
            fill.shader = null
            fill.color = 0x33808080
            canvas.drawRect(rect, fill)
            return
        }
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val scale = max(l.w / bw, l.h / bh)
        val sw = l.w / scale
        val sh = l.h / scale
        src.set(
            ((bw - sw) / 2f).toInt(), ((bh - sh) / 2f).toInt(),
            ((bw + sw) / 2f).toInt(), ((bh + sh) / 2f).toInt(),
        )
        bmpPaint.alpha = (255 * opacity.coerceIn(0f, 1f)).toInt()
        if (l.corner > 0.001f) {
            val r = min(l.w, l.h) * l.corner.coerceIn(0f, 0.5f)
            canvas.save()
            path.reset()
            path.addRoundRect(rect, r, r, Path.Direction.CW)
            canvas.clipPath(path)
            canvas.drawBitmap(bmp, src, rect, bmpPaint)
            canvas.restore()
        } else {
            canvas.drawBitmap(bmp, src, rect, bmpPaint)
        }
    }
}
