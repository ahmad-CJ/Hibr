package com.hibr.design.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlin.math.max

/** أدوات الصور: إزالة الخلفية (تلقائيًا على الجهاز، أو حسب اللون). */
object ImageTools {

    private fun scaledCopy(src: Bitmap, maxSide: Int): Bitmap {
        val m = max(src.width, src.height)
        if (m <= maxSide) return src.copy(Bitmap.Config.ARGB_8888, true)
        val k = maxSide.toFloat() / m
        return Bitmap.createScaledBitmap(src, (src.width * k).toInt().coerceAtLeast(1), (src.height * k).toInt().coerceAtLeast(1), true)
            .copy(Bitmap.Config.ARGB_8888, true)
    }

    /**
     * إزالة الخلفية تلقائيًا بنموذج ML Kit للتجزئة. مجاني ويعمل على الجهاز،
     * ويحتاج اتصالًا بالإنترنت مرة واحدة فقط لتنزيل النموذج عبر Google Play services.
     */
    fun removeBackgroundAuto(src: Bitmap, onDone: (Bitmap?) -> Unit) {
        try {
            val input = scaledCopy(src, 1536)
            val options = SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
            val segmenter = SubjectSegmentation.getClient(options)
            segmenter.process(InputImage.fromBitmap(input, 0))
                .addOnSuccessListener { result ->
                    onDone(result.foregroundBitmap)
                    segmenter.close()
                }
                .addOnFailureListener {
                    onDone(null)
                    segmenter.close()
                }
        } catch (e: Throwable) {
            onDone(null)
        }
    }

    /**
     * إزالة الخلفية حسب اللون (تعمل بدون إنترنت): يبدأ من حواف الصورة ويزيل المساحات المتصلة
     * القريبة من لون الحواف. مناسبة للخلفيات الموحّدة. tolerance من 0 إلى 100.
     */
    fun removeBackgroundByColor(src: Bitmap, tolerance: Int): Bitmap {
        val bmp = scaledCopy(src, 2048)
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        // لون الخلفية المرجعي = متوسط ألوان الحواف (عيّنات من الإطار الخارجي)
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        fun sample(x: Int, y: Int) {
            val c = px[y * w + x]
            r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++
        }
        val stepX = max(1, w / 40)
        val stepY = max(1, h / 40)
        var x = 0
        while (x < w) { sample(x, 0); sample(x, h - 1); x += stepX }
        var y = 0
        while (y < h) { sample(0, y); sample(w - 1, y); y += stepY }
        val rr = (r / n).toInt()
        val gg = (g / n).toInt()
        val bb = (b / n).toInt()
        val tol = tolerance.coerceIn(1, 100) * 4.41f
        val tol2 = (tol * tol).toInt()

        fun close(c: Int): Boolean {
            val dr = Color.red(c) - rr
            val dg = Color.green(c) - gg
            val db = Color.blue(c) - bb
            return dr * dr + dg * dg + db * db <= tol2
        }

        val removed = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0
        fun push(px0: Int, py0: Int) {
            val i = py0 * w + px0
            if (!removed[i] && close(px[i])) {
                removed[i] = true
                queue[tail++] = i
            }
        }
        for (i in 0 until w) { push(i, 0); push(i, h - 1) }
        for (j in 0 until h) { push(0, j); push(w - 1, j) }
        while (head < tail) {
            val i = queue[head++]
            val cx = i % w
            val cy = i / w
            if (cx > 0) push(cx - 1, cy)
            if (cx < w - 1) push(cx + 1, cy)
            if (cy > 0) push(cx, cy - 1)
            if (cy < h - 1) push(cx, cy + 1)
        }
        // تنعيم الحافة: البكسل المجاور للمُزال يصبح شبه شفاف
        val out = IntArray(w * h)
        for (j in 0 until h) {
            for (i in 0 until w) {
                val idx = j * w + i
                if (removed[idx]) {
                    out[idx] = 0
                } else {
                    var edge = false
                    if (i > 0 && removed[idx - 1]) edge = true
                    else if (i < w - 1 && removed[idx + 1]) edge = true
                    else if (j > 0 && removed[idx - w]) edge = true
                    else if (j < h - 1 && removed[idx + w]) edge = true
                    val c = px[idx]
                    out[idx] = if (edge) (c and 0x00FFFFFF) or (0x99 shl 24) else c
                }
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }
}
