package com.hibr.design.engine

import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object Geometry {
    private const val DEG = Math.PI.toFloat() / 180f

    /** يحوّل نقطة محلية (بالنسبة لمركز العنصر) إلى إحداثيات المستند. */
    fun localToDoc(l: Layer, lx: Float, ly: Float): Pair<Float, Float> {
        val r = l.rotation * DEG
        val c = cos(r)
        val s = sin(r)
        return (l.cx + lx * c - ly * s) to (l.cy + lx * s + ly * c)
    }

    /** الزوايا بترتيب: أعلى-بداية، أعلى-نهاية، أسفل-نهاية، أسفل-بداية. */
    fun corners(l: Layer): List<Pair<Float, Float>> {
        val hw = l.w / 2f
        val hh = l.h / 2f
        return listOf(
            localToDoc(l, -hw, -hh), localToDoc(l, hw, -hh),
            localToDoc(l, hw, hh), localToDoc(l, -hw, hh),
        )
    }

    fun hit(l: Layer, x: Float, y: Float, pad: Float): Boolean {
        val dx = x - l.cx
        val dy = y - l.cy
        val r = -l.rotation * DEG
        val c = cos(r)
        val s = sin(r)
        val lx = dx * c - dy * s
        val ly = dx * s + dy * c
        return abs(lx) <= l.w / 2f + pad && abs(ly) <= l.h / 2f + pad
    }

    fun hitTest(doc: Doc, x: Float, y: Float, pad: Float): Layer? {
        for (i in doc.layers.indices.reversed()) {
            val l = doc.layers[i]
            if (l.hidden || l.locked) continue
            if (hit(l, x, y, pad)) return l
        }
        return null
    }
}
