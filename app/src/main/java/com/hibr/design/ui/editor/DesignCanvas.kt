package com.hibr.design.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hibr.design.data.Services
import com.hibr.design.engine.Geometry
import com.hibr.design.engine.IconStore
import com.hibr.design.engine.Renderer
import com.hibr.design.model.Doc
import com.hibr.design.model.Layer
import com.hibr.design.ui.theme.Gold
import com.hibr.design.ui.theme.Rose
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

private class Fit(val s: Float, val ox: Float, val oy: Float) {
    fun toDoc(p: Offset) = Offset((p.x - ox) / s, (p.y - oy) / s)
    fun toScreen(x: Float, y: Float) = Offset(x * s + ox, y * s + oy)
}

private fun fitFor(size: IntSize, doc: Doc, pad: Float): Fit {
    val s = min((size.width - 2 * pad) / doc.width, (size.height - 2 * pad) / doc.height).coerceAtLeast(0.01f)
    return Fit(s, (size.width - doc.width * s) / 2f, (size.height - doc.height * s) / 2f)
}

private enum class Mode { NONE, MOVE, RESIZE, ROTATE, BG }

private fun rotateHandleDoc(l: Layer, offsetDoc: Float): Pair<Float, Float> =
    Geometry.localToDoc(l, 0f, -l.h / 2f - offsetDoc)

@Composable
fun DesignCanvas(
    state: EditorState,
    renderer: Renderer,
    modifier: Modifier = Modifier,
    time: Float = Float.MAX_VALUE,
    previewing: Boolean = false,
) {
    val density = LocalDensity.current.density
    val padPx = 20f * density
    val handleTouch = 30f * density
    val rotateOffsetPx = 44f * density

    Canvas(
        modifier
            .fillMaxSize()
            .pointerInput(state, previewing) {
                if (previewing) return@pointerInput
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val fit = fitFor(size, state.doc, padPx)
                    val p0 = down.position
                    var mode = Mode.NONE
                    val sel = state.selected
                    if (sel != null) {
                        val rh = rotateHandleDoc(sel, rotateOffsetPx / fit.s)
                        val rs = fit.toScreen(rh.first, rh.second)
                        if (hypot(p0.x - rs.x, p0.y - rs.y) <= handleTouch) {
                            mode = Mode.ROTATE
                        } else {
                            for (c in Geometry.corners(sel)) {
                                val cs = fit.toScreen(c.first, c.second)
                                if (hypot(p0.x - cs.x, p0.y - cs.y) <= handleTouch) {
                                    mode = Mode.RESIZE
                                    break
                                }
                            }
                        }
                    }
                    if (mode == Mode.NONE) {
                        val d = fit.toDoc(p0)
                        val hit = Geometry.hitTest(state.doc, d.x, d.y, 8f * density / fit.s)
                        if (hit != null) {
                            state.select(hit.id)
                            mode = Mode.MOVE
                        } else {
                            mode = Mode.BG
                        }
                    }
                    val base: Layer? = state.selected
                    val centerScreen = base?.let { fit.toScreen(it.cx, it.cy) } ?: Offset.Zero
                    val dist0 = hypot(p0.x - centerScreen.x, p0.y - centerScreen.y).coerceAtLeast(1f)
                    var moved = false
                    var total = Offset.Zero
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        when (mode) {
                            Mode.MOVE -> {
                                val pan = event.calculatePan()
                                val zoom = event.calculateZoom()
                                val rot = event.calculateRotation()
                                total += pan
                                var apply = pan
                                if (!moved && (total.getDistance() > slop || zoom != 1f || rot != 0f)) {
                                    moved = true
                                    state.beginGesture()
                                    apply = total
                                }
                                if (moved) {
                                    state.transformSelected(apply.x / fit.s, apply.y / fit.s, zoom, rot)
                                }
                            }
                            Mode.RESIZE -> {
                                val p = event.changes.firstOrNull()?.position
                                if (p != null && base != null) {
                                    val d = hypot(p.x - centerScreen.x, p.y - centerScreen.y)
                                    if (abs(d - dist0) > slop || moved) {
                                        moved = true
                                        state.resizeFrom(base, (d / dist0).coerceIn(0.1f, 12f))
                                    }
                                }
                            }
                            Mode.ROTATE -> {
                                val p = event.changes.firstOrNull()?.position
                                if (p != null && base != null) {
                                    var deg = Math.toDegrees(
                                        atan2((p.y - centerScreen.y).toDouble(), (p.x - centerScreen.x).toDouble())
                                    ).toFloat() + 90f
                                    val snapped = Math.round(deg / 45f) * 45f
                                    if (abs(snapped - deg) < 4f) deg = snapped
                                    moved = true
                                    state.rotateTo(base.id, deg)
                                }
                            }
                            else -> Unit
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } while (event.changes.any { it.pressed })
                    if (mode == Mode.BG && !moved) state.select(null)
                    state.finish()
                }
            }
    ) {
        Services.images.version // اشتراك: إعادة الرسم عند اكتمال تحميل صورة
        IconStore.version
        Services.fonts.version
        val doc = state.doc
        val fit = fitFor(IntSize(size.width.toInt(), size.height.toInt()), doc, padPx)
        val w = doc.width * fit.s
        val h = doc.height * fit.s

        // ظل ناعم خلف الصفحة
        drawRoundRect(
            color = Color(0x66000000),
            topLeft = Offset(fit.ox, fit.oy + 6f * density),
            size = Size(w, h),
            cornerRadius = CornerRadius(4f * density),
        )
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.translate(fit.ox, fit.oy)
            nc.scale(fit.s, fit.s)
            nc.clipRect(0f, 0f, doc.width.toFloat(), doc.height.toFloat())
            renderer.draw(nc, doc, time)
            nc.restore()
        }

        val sel = if (previewing) null else state.selected
        if (sel != null) {
            val pts = Geometry.corners(sel).map { fit.toScreen(it.first, it.second) }
            val outline = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1..3) lineTo(pts[i].x, pts[i].y)
                close()
            }
            drawPath(outline, Color.White, style = Stroke(width = 1.6f * density))
            drawPath(outline, Rose.copy(alpha = 0.9f), style = Stroke(width = 1f * density))
            // مقبض الدوران
            val topMid = fit.toScreen(
                Geometry.localToDoc(sel, 0f, -sel.h / 2f).first,
                Geometry.localToDoc(sel, 0f, -sel.h / 2f).second,
            )
            val rh = rotateHandleDoc(sel, rotateOffsetPx / fit.s)
            val rs = fit.toScreen(rh.first, rh.second)
            drawLine(Color.White.copy(alpha = 0.8f), topMid, rs, strokeWidth = 1.2f * density)
            drawCircle(Gold, radius = 11f * density, center = rs)
            drawCircle(Color(0xFF17143A), radius = 4f * density, center = rs)
            for (p in pts) {
                drawCircle(Color.White, radius = 9f * density, center = p)
                drawCircle(Rose, radius = 6f * density, center = p)
            }
        }
    }
}
