package com.hibr.design.engine

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class ElementCat(val id: String, val ar: String, val en: String)

class ElementDef(
    val id: String,
    val cat: String,
    val ar: String,
    val en: String,
    /** نسبة العرض إلى الارتفاع الافتراضية عند الإضافة. */
    val aspect: Float,
    val evenOdd: Boolean,
    val build: (Path, Float, Float) -> Unit,
)

/**
 * مكتبة العناصر الإجرائية (متجهية بالكامل): نجوم، زخارف إسلامية، زهور وأختام، إطارات، أسهم، رموز، فقاعات، خطوط.
 * كل عنصر يُبنى بإحداثيات وحدة [-1,1] ثم يُمدَّد على عرض وارتفاع العنصر.
 */
object Elements {

    val categories = listOf(
        ElementCat("stars", "نجوم", "Stars"),
        ElementCat("islamic", "إسلامية", "Islamic"),
        ElementCat("flowers", "زهور وأختام", "Flowers & seals"),
        ElementCat("blobs", "أشكال حرة", "Blobs"),
        ElementCat("frames", "إطارات", "Frames"),
        ElementCat("arrows", "أسهم", "Arrows"),
        ElementCat("symbols", "رموز", "Symbols"),
        ElementCat("bubbles", "فقاعات وشرائط", "Bubbles & banners"),
        ElementCat("lines", "خطوط وفواصل", "Lines"),
    )

    val all: List<ElementDef> by lazy { buildAll() }
    private val index: Map<String, ElementDef> by lazy { all.associateBy { it.id } }

    fun get(id: String): ElementDef? = index[id]

    private fun def(
        id: String, cat: String, ar: String, en: String,
        aspect: Float = 1f, eo: Boolean = false, gen: (Path) -> Unit,
    ) = ElementDef(id, cat, ar, en, aspect, eo) { p, w, h ->
        p.reset()
        gen(p)
        val m = Matrix()
        m.setScale(w / 2f, h / 2f)
        p.transform(m)
    }

    // ---------- أدوات بناء ----------
    private fun poly(p: Path, vararg v: Float) {
        p.moveTo(v[0], v[1])
        var i = 2
        while (i < v.size) { p.lineTo(v[i], v[i + 1]); i += 2 }
        p.close()
    }

    private fun polar(p: Path, samples: Int, r: (Double) -> Double) {
        for (i in 0 until samples) {
            val t = 2 * PI * i / samples
            val rr = r(t)
            val x = (rr * cos(t - PI / 2)).toFloat()
            val y = (rr * sin(t - PI / 2)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    private fun star(p: Path, n: Int, inner: Float, cx: Float = 0f, cy: Float = 0f, s: Float = 1f) {
        for (i in 0 until 2 * n) {
            val a = -PI / 2 + i * PI / n
            val r = (if (i % 2 == 0) 1f else inner) * s
            val x = cx + (cos(a) * r).toFloat()
            val y = cy + (sin(a) * r).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    private fun starPoly(p: Path, n: Int, k: Int) {
        for (j in 0 until n) {
            val a = -PI / 2 + 2 * PI * j * k / n
            val x = cos(a).toFloat(); val y = sin(a).toFloat()
            if (j == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    private fun circle(p: Path, cx: Float, cy: Float, r: Float) = p.addCircle(cx, cy, r, Path.Direction.CW)

    private fun diff(a: Path, b: Path): Path { val r = Path(); r.op(a, b, Path.Op.DIFFERENCE); return r }

    private fun archPath(p: Path, hw: Float, top: Float, bottom: Float, shoulder: Float) {
        // قوس مدبّب: جانبان رأسيان ثم منحنى إلى القمة
        p.moveTo(-hw, bottom)
        p.lineTo(-hw, shoulder)
        p.cubicTo(-hw, shoulder - (shoulder - top) * 0.55f, -hw * 0.35f, top + (shoulder - top) * 0.18f, 0f, top)
        p.cubicTo(hw * 0.35f, top + (shoulder - top) * 0.18f, hw, shoulder - (shoulder - top) * 0.55f, hw, shoulder)
        p.lineTo(hw, bottom)
        p.close()
    }

    private fun blob(p: Path, seed: Int) {
        val rnd = Random(seed * 7919 + 13)
        val a = DoubleArray(5) { if (it < 2) 0.0 else rnd.nextDouble(0.04, 0.2) / (it - 0.5) }
        val ph = DoubleArray(5) { rnd.nextDouble(0.0, 2 * PI) }
        var mx = 0.0
        val vals = DoubleArray(120) { i ->
            val t = 2 * PI * i / 120
            var r = 1.0
            for (k in 2..4) r += a[k] * cos(k * t + ph[k])
            mx = max(mx, abs(r)); r
        }
        for (i in vals.indices) {
            val t = 2 * PI * i / 120
            val r = vals[i] / mx
            val x = (r * cos(t)).toFloat(); val y = (r * sin(t)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }

    private fun heart(p: Path, fat: Float) {
        p.moveTo(0f, 0.92f)
        p.cubicTo(-1.25f * fat, 0.15f, -1.0f * fat, -0.95f, 0f, -0.38f)
        p.cubicTo(1.0f * fat, -0.95f, 1.25f * fat, 0.15f, 0f, 0.92f)
        p.close()
    }

    private fun sparkle(p: Path, pinch: Float) {
        p.moveTo(0f, -1f)
        p.quadTo(pinch, -pinch, 1f, 0f)
        p.quadTo(pinch, pinch, 0f, 1f)
        p.quadTo(-pinch, pinch, -1f, 0f)
        p.quadTo(-pinch, -pinch, 0f, -1f)
        p.close()
    }

    private fun roundRect(p: Path, l: Float, t: Float, r: Float, b: Float, rad: Float) =
        p.addRoundRect(l, t, r, b, rad, rad, Path.Direction.CW)

    private fun bubbleTail(p: Path, x: Float) {
        val t = Path()
        t.moveTo(x - 0.22f, 0.55f); t.lineTo(x + 0.05f, 1f); t.lineTo(x + 0.3f, 0.55f); t.close()
        p.addPath(t)
    }

    private fun buildAll(): List<ElementDef> {
        val out = ArrayList<ElementDef>()

        // ---- نجوم ----
        for (n in 4..12) for ((i, inner) in listOf(0.4f, 0.55f, 0.72f).withIndex())
            out += def("star_${n}_$i", "stars", "نجمة $n", "Star $n") { p -> star(p, n, inner) }
        for ((n, k) in listOf(5 to 2, 6 to 2, 7 to 2, 7 to 3, 8 to 3, 9 to 2, 9 to 4, 10 to 3, 11 to 3, 12 to 5))
            out += def("starpoly_${n}_$k", "stars", "نجمة {$n/$k}", "Star {$n/$k}") { p -> starPoly(p, n, k) }
        out += def("spark_1", "stars", "لمعة", "Sparkle", gen = { p -> sparkle(p, 0.12f) })
        out += def("spark_2", "stars", "لمعة ناعمة", "Soft sparkle", gen = { p -> sparkle(p, 0.25f) })
        out += def("spark_3", "stars", "لمعة عريضة", "Wide sparkle", gen = { p -> sparkle(p, 0.38f) })

        // ---- إسلامية ----
        for ((i, off) in listOf(0.34f, 0.42f, 0.5f, 0.28f, 0.58f).withIndex()) {
            out += def("crescent_$i", "islamic", "هلال ${i + 1}", "Crescent ${i + 1}") { p ->
                val a = Path(); circle(a, 0f, 0f, 1f)
                val b = Path(); circle(b, off + 0.18f, 0f, 0.82f - i * 0.02f)
                p.addPath(diff(a, b))
            }
        }
        for ((i, sc) in listOf(0.26f, 0.34f, 0.42f).withIndex()) {
            out += def("moonstar_$i", "islamic", "هلال ونجمة ${i + 1}", "Crescent & star ${i + 1}", 1.1f) { p ->
                val a = Path(); circle(a, -0.15f, 0f, 1f)
                val b = Path(); circle(b, 0.15f, 0f, 0.8f)
                p.addPath(diff(a, b))
                star(p, 5, 0.42f, 0.5f, 0f, sc)
            }
        }
        for ((i, hw) in listOf(0.7f, 0.85f, 1f).withIndex()) {
            out += def("arch_$i", "islamic", "قوس ${i + 1}", "Arch ${i + 1}", 0.75f) { p -> archPath(p, hw, -1f, 1f, -0.1f) }
            out += def("archframe_$i", "islamic", "إطار قوس ${i + 1}", "Arch frame ${i + 1}", 0.75f, true) { p ->
                archPath(p, hw, -1f, 1f, -0.1f)
                archPath(p, hw - 0.16f, -0.82f, 0.9f, -0.05f)
            }
        }
        for ((i, fat) in listOf(0.5f, 0.62f, 0.75f).withIndex()) {
            out += def("lantern_$i", "islamic", "فانوس ${i + 1}", "Lantern ${i + 1}", 0.55f, true) { p ->
                circle(p, 0f, -0.95f, 0.07f)
                poly(p, -0.14f, -0.88f, 0.14f, -0.88f, 0.14f, -0.78f, -0.14f, -0.78f)
                poly(p, -fat * 0.55f, -0.7f, fat * 0.55f, -0.7f, fat * 0.8f, -0.55f, -fat * 0.8f, -0.55f)
                poly(p, -fat * 0.8f, -0.5f, fat * 0.8f, -0.5f, fat, 0f, fat * 0.8f, 0.5f, -fat * 0.8f, 0.5f, -fat, 0f)
                // نافذة داخلية (ثقب)
                poly(p, -fat * 0.38f, -0.32f, fat * 0.38f, -0.32f, fat * 0.55f, 0f, fat * 0.38f, 0.32f, -fat * 0.38f, 0.32f, -fat * 0.55f, 0f)
                poly(p, -fat * 0.8f, 0.56f, fat * 0.8f, 0.56f, fat * 0.55f, 0.72f, -fat * 0.55f, 0.72f)
                poly(p, -0.18f, 0.78f, 0.18f, 0.78f, 0.1f, 1f, -0.1f, 1f)
            }
        }
        for ((i, dome) in listOf(0.45f, 0.6f, 0.75f).withIndex()) {
            out += def("mosque_$i", "islamic", "مسجد ${i + 1}", "Mosque ${i + 1}", 1.5f) { p ->
                p.addArc(RectF(-dome, -0.7f, dome, 0.5f), 180f, 180f); p.close()
                poly(p, -1f, 0.5f, 1f, 0.5f, 1f, 1f, -1f, 1f)
                for (sx in floatArrayOf(-0.92f, 0.92f)) {
                    poly(p, sx - 0.07f, 0.5f, sx + 0.07f, 0.5f, sx + 0.07f, -0.55f, sx, -0.95f, sx - 0.07f, -0.55f)
                }
                poly(p, -0.03f, -0.95f, 0.03f, -0.95f, 0f, -1f)
            }
        }
        for ((i, hole) in listOf(0.18f, 0.3f, 0.42f).withIndex()) {
            out += def("mashrabiya_$i", "islamic", "نجمة مشربية ${i + 1}", "Mashrabiya ${i + 1}", 1f, true) { p ->
                star(p, 8, 0.62f)
                circle(p, 0f, 0f, hole)
            }
        }
        out += def("octa_ring", "islamic", "حلقة ثمانية", "Octagram ring", 1f, true) { p ->
            starPoly(p, 8, 3); circle(p, 0f, 0f, 0.4f)
        }

        // ---- زهور وأختام ----
        for (n in 5..12) for ((i, b) in listOf(0.12f, 0.2f, 0.3f).withIndex())
            out += def("flower_${n}_$i", "flowers", "زهرة $n", "Flower $n") { p ->
                polar(p, 180) { t -> (1.0 - b) + b * cos(n * t) }
            }
        for (n in listOf(12, 16, 20, 24, 28, 32, 36, 40)) {
            out += def("seal_zig_$n", "flowers", "ختم مسنّن $n", "Zigzag seal $n") { p ->
                for (i in 0 until 2 * n) {
                    val t = PI * i / n
                    val r = if (i % 2 == 0) 1.0 else 0.88
                    val x = (r * cos(t - PI / 2)).toFloat(); val y = (r * sin(t - PI / 2)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            out += def("seal_scal_$n", "flowers", "ختم متموّج $n", "Scalloped seal $n") { p ->
                polar(p, 240) { t -> 0.9 + 0.1 * abs(cos(n * t / 2)) }
            }
        }

        // ---- أشكال حرة ----
        for (s in 1..40) out += def("blob_$s", "blobs", "شكل حر $s", "Blob $s") { p -> blob(p, s) }

        // ---- إطارات ----
        for ((i, t) in listOf(0.06f, 0.1f, 0.16f).withIndex()) {
            out += def("frame_rect_$i", "frames", "إطار مستطيل ${i + 1}", "Rect frame ${i + 1}", 1f, true) { p ->
                p.addRect(-1f, -1f, 1f, 1f, Path.Direction.CW); p.addRect(-1f + 2 * t, -1f + 2 * t, 1f - 2 * t, 1f - 2 * t, Path.Direction.CW)
            }
            out += def("frame_round_$i", "frames", "إطار مدوّر ${i + 1}", "Round frame ${i + 1}", 1f, true) { p ->
                roundRect(p, -1f, -1f, 1f, 1f, 0.3f); roundRect(p, -1f + 2 * t, -1f + 2 * t, 1f - 2 * t, 1f - 2 * t, 0.3f - t)
            }
            out += def("frame_ring_$i", "frames", "حلقة ${i + 1}", "Ring ${i + 1}", 1f, true) { p ->
                circle(p, 0f, 0f, 1f); circle(p, 0f, 0f, 1f - 2 * t)
            }
            out += def("frame_double_$i", "frames", "إطار مزدوج ${i + 1}", "Double frame ${i + 1}", 1f, true) { p ->
                val a = 0.05f + i * 0.02f
                p.addRect(-1f, -1f, 1f, 1f, Path.Direction.CW)
                p.addRect(-1f + a, -1f + a, 1f - a, 1f - a, Path.Direction.CW)
                p.addRect(-1f + 3 * a, -1f + 3 * a, 1f - 3 * a, 1f - 3 * a, Path.Direction.CW)
                p.addRect(-1f + 4 * a, -1f + 4 * a, 1f - 4 * a, 1f - 4 * a, Path.Direction.CW)
            }
            out += def("frame_arch_$i", "frames", "إطار عقد ${i + 1}", "Arch window ${i + 1}", 0.8f, true) { p ->
                archPath(p, 1f, -1f, 1f, -0.1f)
                archPath(p, 1f - 1.5f * t - 0.04f, -1f + 1.5f * t + 0.04f, 1f - 1.5f * t, -0.1f + 0.02f)
            }
        }
        for ((i, t) in listOf(0.08f, 0.14f).withIndex())
            out += def("frame_octa_$i", "frames", "إطار ثماني ${i + 1}", "Octagon frame ${i + 1}", 1f, true) { p ->
                for ((k, sc) in listOf(1f, 1f - 2 * t).withIndex()) {
                    for (j in 0 until 8) {
                        val a = PI / 8 + j * PI / 4
                        val x = (cos(a) * sc * 1.08).toFloat(); val y = (sin(a) * sc * 1.08).toFloat()
                        if (j == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    p.close()
                    if (k == 5) break
                }
            }

        // ---- أسهم ----
        out += def("arrow_block", "arrows", "سهم عريض", "Block arrow", 1.6f) { p -> poly(p, -1f, -0.3f, 0.2f, -0.3f, 0.2f, -0.75f, 1f, 0f, 0.2f, 0.75f, 0.2f, 0.3f, -1f, 0.3f) }
        out += def("arrow_thin", "arrows", "سهم رفيع", "Thin arrow", 1.8f) { p -> poly(p, -1f, -0.1f, 0.4f, -0.1f, 0.4f, -0.5f, 1f, 0f, 0.4f, 0.5f, 0.4f, 0.1f, -1f, 0.1f) }
        out += def("arrow_chevron", "arrows", "شيفرون", "Chevron", 0.8f) { p -> poly(p, -1f, -1f, -0.3f, -1f, 1f, 0f, -0.3f, 1f, -1f, 1f, 0.3f, 0f) }
        out += def("arrow_chevron2", "arrows", "شيفرون مزدوج", "Double chevron", 1.2f) { p ->
            poly(p, -1f, -1f, -0.6f, -1f, 0.2f, 0f, -0.6f, 1f, -1f, 1f, -0.2f, 0f)
            poly(p, 0f, -1f, 0.4f, -1f, 1f, 0f, 0.4f, 1f, 0f, 1f, 0.6f, 0f)
        }
        out += def("arrow_pointer", "arrows", "مؤشر", "Pointer", 1.6f) { p ->
            poly(p, 0.15f, -0.7f, 1f, 0f, 0.15f, 0.7f); poly(p, -1f, -0.12f, 0.2f, -0.12f, 0.2f, 0.12f, -1f, 0.12f)
        }
        out += def("arrow_curve", "arrows", "سهم منحنٍ", "Curved arrow", 1.4f) { p ->
            val pts = ArrayList<Pair<Float, Float>>(); val inn = ArrayList<Pair<Float, Float>>()
            for (i in 0..24) {
                val a = PI * (1.05 + 0.75 * i / 24.0)
                pts += (cos(a) * 0.95).toFloat() to (sin(a) * 0.95 + 0.55).toFloat()
                inn += (cos(a) * 0.68).toFloat() to (sin(a) * 0.68 + 0.55).toFloat()
            }
            p.moveTo(pts[0].first, pts[0].second)
            for (q in pts) p.lineTo(q.first, q.second)
            val e = pts.last()
            p.lineTo(e.first + 0.22f, e.second + 0.0f)
            p.lineTo((e.first + inn.last().first) / 2 - 0.02f, e.second + 0.38f)
            p.lineTo(inn.last().first - 0.22f, inn.last().second)
            for (q in inn.reversed()) p.lineTo(q.first, q.second)
            p.close()
        }

        // ---- رموز ----
        for ((i, f) in listOf(0.85f, 1f, 1.12f).withIndex()) out += def("heart_$i", "symbols", "قلب ${i + 1}", "Heart ${i + 1}") { p -> heart(p, f) }
        out += def("cloud", "symbols", "سحابة", "Cloud", 1.6f) { p ->
            circle(p, -0.45f, 0.15f, 0.5f); circle(p, 0f, -0.15f, 0.62f); circle(p, 0.5f, 0.12f, 0.5f)
            p.addRect(-0.5f, 0.1f, 0.5f, 0.65f, Path.Direction.CW)
        }
        out += def("drop", "symbols", "قطرة", "Drop", 0.75f) { p ->
            p.moveTo(0f, -1f); p.cubicTo(0.2f, -0.55f, 0.9f, -0.1f, 0.9f, 0.4f)
            p.cubicTo(0.9f, 0.82f, 0.5f, 1f, 0f, 1f); p.cubicTo(-0.5f, 1f, -0.9f, 0.82f, -0.9f, 0.4f)
            p.cubicTo(-0.9f, -0.1f, -0.2f, -0.55f, 0f, -1f); p.close()
        }
        out += def("leaf", "symbols", "ورقة", "Leaf", 0.8f) { p ->
            p.moveTo(0f, -1f); p.cubicTo(1.1f, -0.5f, 0.9f, 0.7f, 0f, 1f)
            p.cubicTo(-0.9f, 0.7f, -1.1f, -0.5f, 0f, -1f); p.close()
        }
        out += def("bolt", "symbols", "برق", "Bolt", 0.7f) { p -> poly(p, 0.2f, -1f, -0.7f, 0.15f, -0.1f, 0.15f, -0.3f, 1f, 0.75f, -0.25f, 0.1f, -0.25f) }
        out += def("plus", "symbols", "زائد", "Plus") { p -> poly(p, -0.3f, -1f, 0.3f, -1f, 0.3f, -0.3f, 1f, -0.3f, 1f, 0.3f, 0.3f, 0.3f, 0.3f, 1f, -0.3f, 1f, -0.3f, 0.3f, -1f, 0.3f, -1f, -0.3f, -0.3f, -0.3f) }
        out += def("check", "symbols", "صح", "Check") { p -> poly(p, -1f, 0.1f, -0.7f, -0.2f, -0.3f, 0.2f, 0.7f, -0.8f, 1f, -0.5f, -0.3f, 0.8f) }
        out += def("xmark", "symbols", "إكس", "Cross") { p -> poly(p, -0.8f, -1f, 0f, -0.2f, 0.8f, -1f, 1f, -0.8f, 0.2f, 0f, 1f, 0.8f, 0.8f, 1f, 0f, 0.2f, -0.8f, 1f, -1f, 0.8f, -0.2f, 0f, -1f, -0.8f) }
        out += def("semicircle", "symbols", "نصف دائرة", "Semicircle", 2f) { p -> p.addArc(RectF(-1f, -1f, 1f, 1f), 180f, 180f); p.close() }
        out += def("pie_q", "symbols", "ربع دائرة", "Quarter pie") { p -> p.moveTo(0f, 0f); p.lineTo(1f, 0f); p.arcTo(RectF(-1f, -1f, 1f, 1f), 0f, 90f); p.close() }
        out += def("pie_3q", "symbols", "ثلاثة أرباع", "Pie 3/4") { p -> p.moveTo(0f, 0f); p.lineTo(1f, 0f); p.arcTo(RectF(-1f, -1f, 1f, 1f), 0f, 270f); p.close() }
        out += def("trapezoid", "symbols", "شبه منحرف", "Trapezoid", 1.5f) { p -> poly(p, -0.6f, -0.8f, 0.6f, -0.8f, 1f, 0.8f, -1f, 0.8f) }
        out += def("parallelogram", "symbols", "متوازي أضلاع", "Parallelogram", 1.6f) { p -> poly(p, -0.5f, -0.8f, 1f, -0.8f, 0.5f, 0.8f, -1f, 0.8f) }
        out += def("pentagon", "symbols", "خماسي", "Pentagon") { p -> for (i in 0 until 5) { val a = -PI / 2 + i * 2 * PI / 5; if (i == 0) p.moveTo(cos(a).toFloat(), sin(a).toFloat()) else p.lineTo(cos(a).toFloat(), sin(a).toFloat()) }; p.close() }
        out += def("octagon", "symbols", "ثماني", "Octagon") { p -> for (i in 0 until 8) { val a = PI / 8 + i * PI / 4; if (i == 0) p.moveTo(cos(a).toFloat(), sin(a).toFloat()) else p.lineTo(cos(a).toFloat(), sin(a).toFloat()) }; p.close() }
        out += def("squircle", "symbols", "مربع ناعم", "Squircle") { p ->
            for (i in 0 until 120) { val t = 2 * PI * i / 120; val c = cos(t); val s = sin(t)
                val x = (Math.signum(c) * Math.pow(abs(c), 0.5)).toFloat(); val y = (Math.signum(s) * Math.pow(abs(s), 0.5)).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
            p.close()
        }
        out += def("shield", "symbols", "درع", "Shield", 0.85f) { p ->
            p.moveTo(0f, -1f); p.cubicTo(0.35f, -0.8f, 0.7f, -0.75f, 1f, -0.75f); p.lineTo(1f, 0f)
            p.cubicTo(1f, 0.55f, 0.5f, 0.85f, 0f, 1f); p.cubicTo(-0.5f, 0.85f, -1f, 0.55f, -1f, 0f)
            p.lineTo(-1f, -0.75f); p.cubicTo(-0.7f, -0.75f, -0.35f, -0.8f, 0f, -1f); p.close()
        }
        out += def("crown", "symbols", "تاج", "Crown", 1.3f) { p -> poly(p, -1f, 0.8f, -1f, -0.5f, -0.5f, 0.1f, 0f, -0.9f, 0.5f, 0.1f, 1f, -0.5f, 1f, 0.8f) }
        out += def("teardrop", "symbols", "دمعة", "Teardrop") { p ->
            p.moveTo(0f, -1f); p.cubicTo(0.3f, -0.4f, 0.95f, -0.1f, 0.95f, 0.4f)
            p.cubicTo(0.95f, 0.8f, 0.55f, 1f, 0f, 1f); p.cubicTo(-0.55f, 1f, -0.95f, 0.8f, -0.95f, 0.4f)
            p.cubicTo(-0.95f, -0.1f, -0.3f, -0.4f, 0f, -1f); p.close()
        }

        // ---- فقاعات وشرائط ----
        out += def("bubble_round", "bubbles", "فقاعة مدوّرة", "Round bubble", 1.3f) { p -> roundRect(p, -1f, -1f, 1f, 0.55f, 0.35f); bubbleTail(p, -0.4f) }
        out += def("bubble_round_r", "bubbles", "فقاعة مدوّرة معكوسة", "Round bubble (flip)", 1.3f) { p -> roundRect(p, -1f, -1f, 1f, 0.55f, 0.35f); bubbleTail(p, 0.4f) }
        out += def("bubble_oval", "bubbles", "فقاعة بيضاوية", "Oval bubble", 1.3f) { p -> p.addOval(-1f, -1f, 1f, 0.55f, Path.Direction.CW); bubbleTail(p, -0.3f) }
        out += def("bubble_square", "bubbles", "فقاعة مربعة", "Square bubble", 1.3f) { p -> p.addRect(-1f, -1f, 1f, 0.55f, Path.Direction.CW); bubbleTail(p, -0.4f) }
        out += def("bubble_thought", "bubbles", "فقاعة تفكير", "Thought bubble", 1.2f) { p ->
            p.addOval(-1f, -1f, 1f, 0.35f, Path.Direction.CW); circle(p, -0.55f, 0.62f, 0.16f); circle(p, -0.75f, 0.92f, 0.09f)
        }
        out += def("ribbon_1", "bubbles", "شريط", "Ribbon", 3f) { p ->
            poly(p, -0.8f, -0.6f, 0.8f, -0.6f, 0.8f, 0.6f, -0.8f, 0.6f)
            poly(p, -1f, -0.35f, -0.8f, -0.35f, -0.8f, 0.9f, -1f, 0.9f, -0.9f, 0.28f)
            poly(p, 1f, -0.35f, 0.8f, -0.35f, 0.8f, 0.9f, 1f, 0.9f, 0.9f, 0.28f)
        }
        out += def("ribbon_2", "bubbles", "شريط بذيل", "Swallowtail ribbon", 3f) { p -> poly(p, -1f, -0.7f, 1f, -0.7f, 0.8f, 0f, 1f, 0.7f, -1f, 0.7f, -0.8f, 0f) }
        out += def("ribbon_3", "bubbles", "شريط مائل", "Tilted ribbon", 3f) { p -> poly(p, -1f, -0.5f, 0.85f, -0.7f, 1f, 0.5f, -0.85f, 0.7f) }
        out += def("tag", "bubbles", "بطاقة سعر", "Price tag", 1.5f, true) { p ->
            poly(p, -1f, -0.8f, 0.4f, -0.8f, 1f, 0f, 0.4f, 0.8f, -1f, 0.8f); circle(p, 0.45f, 0f, 0.16f)
        }
        out += def("badge_banner", "bubbles", "شارة", "Badge", 1f) { p -> poly(p, -0.7f, -1f, 0.7f, -1f, 0.7f, 0.6f, 0f, 1f, -0.7f, 0.6f) }

        // ---- خطوط ----
        out += def("line_wave", "lines", "خط متموّج", "Wave line", 6f) { p ->
            val top = ArrayList<Float>(); val n = 60
            for (i in 0..n) { val x = -1f + 2f * i / n; val y = (0.5 * sin(i * 2 * PI * 3 / n)).toFloat(); if (i == 0) p.moveTo(x, y - 0.18f) else p.lineTo(x, y - 0.18f) }
            for (i in n downTo 0) { val x = -1f + 2f * i / n; val y = (0.5 * sin(i * 2 * PI * 3 / n)).toFloat(); p.lineTo(x, y + 0.18f) }
            p.close()
        }
        out += def("line_zigzag", "lines", "خط متعرّج", "Zigzag", 6f) { p ->
            val n = 12
            for (i in 0..n) { val x = -1f + 2f * i / n; val y = if (i % 2 == 0) -0.5f else 0.5f; if (i == 0) p.moveTo(x, y - 0.2f) else p.lineTo(x, y - 0.2f) }
            for (i in n downTo 0) { val x = -1f + 2f * i / n; val y = if (i % 2 == 0) -0.5f else 0.5f; p.lineTo(x, y + 0.2f) }
            p.close()
        }
        out += def("line_scallop", "lines", "حافة متموّجة", "Scallop edge", 8f) { p ->
            val n = 10
            p.moveTo(-1f, -1f); p.lineTo(1f, -1f); p.lineTo(1f, 0f)
            for (i in n - 1 downTo 0) { val x0 = -1f + 2f * (i + 1) / n; val x1 = -1f + 2f * i / n; p.quadTo((x0 + x1) / 2, 1f, x1, 0f) }
            p.close()
        }
        out += def("line_dots", "lines", "نقاط", "Dots", 8f) { p -> for (i in 0 until 7) circle(p, -0.85f + i * 0.283f, 0f, 0.1f) }
        out += def("line_divider", "lines", "فاصل زخرفي", "Divider", 8f) { p ->
            poly(p, -1f, -0.05f, -0.2f, -0.05f, -0.2f, 0.05f, -1f, 0.05f)
            poly(p, 1f, -0.05f, 0.2f, -0.05f, 0.2f, 0.05f, 1f, 0.05f)
            poly(p, 0f, -0.6f, 0.15f, 0f, 0f, 0.6f, -0.15f, 0f)
        }
        out += def("line_double", "lines", "خط مزدوج", "Double line", 8f) { p -> p.addRect(-1f, -0.5f, 1f, -0.25f, Path.Direction.CW); p.addRect(-1f, 0.25f, 1f, 0.5f, Path.Direction.CW) }
        out += def("line_dash", "lines", "خط متقطّع", "Dashed", 8f) { p -> for (i in 0 until 6) p.addRect(-1f + i * 0.35f, -0.12f, -1f + i * 0.35f + 0.22f, 0.12f, Path.Direction.CW) }
        out += def("line_stars", "lines", "فاصل نجوم", "Star divider", 8f) { p ->
            star(p, 5, 0.45f, -0.5f, 0f, 0.35f); star(p, 5, 0.45f, 0f, 0f, 0.5f); star(p, 5, 0.45f, 0.5f, 0f, 0.35f)
        }
        return out
    }
}
