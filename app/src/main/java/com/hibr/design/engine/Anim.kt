package com.hibr.design.engine

import com.hibr.design.model.Layer
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** حركات العناصر: تُحسب كدالة في الزمن t (ثوانٍ) فتصلح للمعاينة والفيديو بنفس الكود. */
object Anim {
    class State {
        var dx = 0f
        var dy = 0f
        var scale = 1f
        var rot = 0f
        var opacity = 1f
        fun reset() { dx = 0f; dy = 0f; scale = 1f; rot = 0f; opacity = 1f }
    }

    val ins = listOf("none", "fade", "slideUp", "slideDown", "slideLeft", "slideRight", "zoom", "pop", "rotate")
    val loops = listOf("none", "float", "pulse", "spin", "swing", "blink")

    private fun easeOutCubic(x: Float) = 1f - (1f - x).pow(3)
    private fun easeOutBack(x: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
    }

    /** t = Float.MAX_VALUE يعني: الحالة النهائية الثابتة (للصور وملفات PDF). */
    fun eval(l: Layer, docW: Int, docH: Int, t: Float, out: State) {
        out.reset()
        val static = t >= 1e6f
        if (l.animIn != "none") {
            val dur = l.animDur.coerceAtLeast(0.05f)
            val p = if (static) 1f else ((t - l.animDelay) / dur).coerceIn(0f, 1f)
            val e = easeOutCubic(p)
            when (l.animIn) {
                "fade" -> out.opacity = p
                "slideUp" -> { out.dy = (1f - e) * 0.15f * docH; out.opacity = p }
                "slideDown" -> { out.dy = -(1f - e) * 0.15f * docH; out.opacity = p }
                "slideLeft" -> { out.dx = (1f - e) * 0.25f * docW; out.opacity = p }
                "slideRight" -> { out.dx = -(1f - e) * 0.25f * docW; out.opacity = p }
                "zoom" -> { out.scale = 0.3f + 0.7f * e; out.opacity = p }
                "pop" -> { out.scale = easeOutBack(p).coerceAtLeast(0f); out.opacity = if (p > 0f) 1f else 0f }
                "rotate" -> { out.rot = -(1f - e) * 120f; out.scale = 0.5f + 0.5f * e; out.opacity = p }
            }
        }
        if (!static && l.animLoop != "none") {
            val tt = (t - l.animDelay - l.animDur).coerceAtLeast(0f)
            val tau = 2f * PI.toFloat()
            when (l.animLoop) {
                "float" -> out.dy += sin(tt * tau / 3f) * 0.012f * docH
                "pulse" -> out.scale *= 1f + 0.05f * sin(tt * tau / 1.6f)
                "spin" -> out.rot += tt * 45f
                "swing" -> out.rot += 6f * sin(tt * tau / 2.4f)
                "blink" -> out.opacity *= 0.65f + 0.35f * sin(tt * tau / 1.2f)
            }
        }
    }
}
