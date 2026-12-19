package com.hibr.design.engine

import android.graphics.Matrix
import android.graphics.Path
import com.hibr.design.model.Layer
import com.hibr.design.model.ShapeKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object ShapePaths {
    private val matrix = Matrix()

    /** يبني مسار العنصر: شكل أساسي، أو عنصر من المكتبة، أو أيقونة. */
    fun buildLayer(path: Path, l: Layer) {
        val el = l.element
        if (el.isEmpty()) {
            build(path, l.shape, l.w, l.h, l.corner)
            path.fillType = Path.FillType.WINDING
            return
        }
        if (el.startsWith("ic:")) {
            val ic = IconStore.get(el.removePrefix("ic:"))
            val src = ic?.let { IconStore.pathFor(it) }
            if (ic == null || src == null) { path.reset(); return }
            path.set(src)
            matrix.setTranslate(-ic.view / 2f, -ic.view / 2f)
            matrix.postScale(l.w / ic.view, l.h / ic.view)
            path.transform(matrix)
            path.fillType = if (ic.evenOdd) Path.FillType.EVEN_ODD else Path.FillType.WINDING
            return
        }
        val d = Elements.get(el)
        if (d == null) { path.reset(); return }
        d.build(path, l.w, l.h)
        path.fillType = if (d.evenOdd) Path.FillType.EVEN_ODD else Path.FillType.WINDING
    }

    /** يبني مسار الشكل بإحداثيات محلية مركزها (0,0). */
    fun build(path: Path, kind: ShapeKind, w: Float, h: Float, corner: Float) {
        path.reset()
        val hw = w / 2f
        val hh = h / 2f
        when (kind) {
            ShapeKind.RECT -> path.addRect(-hw, -hh, hw, hh, Path.Direction.CW)
            ShapeKind.ROUND_RECT -> {
                val r = min(w, h) * corner.coerceIn(0f, 0.5f)
                path.addRoundRect(-hw, -hh, hw, hh, r, r, Path.Direction.CW)
            }
            ShapeKind.ELLIPSE -> path.addOval(-hw, -hh, hw, hh, Path.Direction.CW)
            ShapeKind.TRIANGLE -> {
                path.moveTo(0f, -hh); path.lineTo(hw, hh); path.lineTo(-hw, hh); path.close()
            }
            ShapeKind.DIAMOND -> {
                path.moveTo(0f, -hh); path.lineTo(hw, 0f); path.lineTo(0f, hh); path.lineTo(-hw, 0f); path.close()
            }
            ShapeKind.STAR -> {
                for (i in 0 until 10) {
                    val a = -PI / 2 + i * PI / 5
                    val r = if (i % 2 == 0) 1f else 0.42f
                    val x = (cos(a) * r).toFloat() * hw
                    val y = (sin(a) * r).toFloat() * hh
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            ShapeKind.HEART -> {
                path.moveTo(0f, hh * 0.9f)
                path.cubicTo(-hw * 1.2f, hh * 0.1f, -hw * 0.9f, -hh * 0.95f, 0f, -hh * 0.35f)
                path.cubicTo(hw * 0.9f, -hh * 0.95f, hw * 1.2f, hh * 0.1f, 0f, hh * 0.9f)
                path.close()
            }
            ShapeKind.HEXAGON -> {
                for (i in 0 until 6) {
                    val a = -PI / 2 + i * PI / 3
                    val x = cos(a).toFloat() * hw
                    val y = sin(a).toFloat() * hh
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
    }
}
