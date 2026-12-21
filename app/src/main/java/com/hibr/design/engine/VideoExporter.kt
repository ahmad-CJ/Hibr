package com.hibr.design.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.hibr.design.data.Services
import com.hibr.design.model.Doc
import java.io.File
import java.nio.ByteBuffer
import java.util.stream.IntStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class VideoTier(val shortSide: Int, val mbps: Int) {
    HD(720, 8), FHD(1080, 16), QHD(1440, 30), UHD(2160, 60)
}

class VideoOptions(val tier: VideoTier, val fps: Int, val durationSec: Float)

/** ملف الفيديو الناتج مع الأبعاد الفعلية (قد تقلّ عن المطلوب إن لم يدعمها الجهاز). */
class VideoResult(val file: File, val width: Int, val height: Int, val requestedW: Int, val requestedH: Int)

/**
 * مصدّر الفيديو: يرسم كل فريم بنفس محرك الرسم ويكتبه بتوقيت دقيق (30 أو 60 فريم/ث ثابتة)
 * بترميز H.264، مع صوت AAC اختياري. لا يعتمد على تسجيل الشاشة إطلاقًا.
 */
object VideoExporter {
    class Cancelled : Exception()

    /** الأبعاد الناتجة لمستند وجودة معيّنة (للعرض في واجهة التصدير). */
    fun outputSize(docW: Int, docH: Int, tier: VideoTier): Pair<Int, Int> {
        val f = tier.shortSide.toFloat() / min(docW, docH)
        return even(docW * f) to even(docH * f)
    }

    private fun even(v: Float): Int = max(2, (v / 2f).roundToInt() * 2)

    private class Choice(val name: String, val w: Int, val h: Int, val bitrate: Int)

    private fun alignDown(v: Int, a: Int): Int = max(2, v / a * a)

    /** مرشّحو المشفّر بالترتيب: من الدقة المطلوبة نزولًا حسب قدرات الجهاز الفعلية. */
    private fun candidates(reqW: Int, reqH: Int, fps: Int, bitrate: Int): List<Choice> {
        val out = ArrayList<Choice>()
        val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { it.isEncoder && it.supportedTypes.any { t -> t.equals(MediaFormat.MIMETYPE_VIDEO_AVC, true) } }
            .sortedBy { if (it.name.startsWith("OMX.google") || it.name.startsWith("c2.android")) 1 else 0 }
        for (k in floatArrayOf(1f, 0.9f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f)) {
            for (info in infos) {
                try {
                    val caps = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).videoCapabilities ?: continue
                    val w = alignDown(even(reqW * k), max(2, caps.widthAlignment))
                    val h = alignDown(even(reqH * k), max(2, caps.heightAlignment))
                    if (caps.isSizeSupported(w, h) && caps.areSizeAndRateSupported(w, h, fps.toDouble())) {
                        val br = caps.bitrateRange.clamp((bitrate * k * k).toInt())
                        out += Choice(info.name, w, h, br)
                    }
                } catch (_: Exception) {
                }
            }
        }
        return out
    }

    private fun startEncoder(c: Choice, fps: Int): MediaCodec? {
        val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, c.w, c.h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, c.bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        var codec: MediaCodec? = null
        return try {
            codec = MediaCodec.createByCodecName(c.name)
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            codec
        } catch (e: Exception) {
            try { codec?.release() } catch (_: Exception) {}
            null
        }
    }

    /** هل يوجد في التصميم أي حركة عند الزمن t؟ (إن لم يوجد نعيد استخدام الفريم السابق ونوفّر المعالجة) */
    private fun hasMotion(doc: Doc, t: Float): Boolean {
        for (l in doc.layers) {
            if (l.hidden) continue
            if (l.animLoop != "none") return true
            if (l.animIn != "none" && t < l.animDelay + l.animDur + 0.05f) return true
        }
        return false
    }

    /** يرجع ملف MP4 مؤقتًا في cacheDir. يُستدعى من خيط خلفي. */
    fun export(
        ctx: Context,
        doc: Doc,
        opt: VideoOptions,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit,
    ): VideoResult {
        val fps = opt.fps
        val total = max(1, (opt.durationSec * fps).roundToInt())
        val durationUs = total * 1_000_000L / fps

        val f0 = opt.tier.shortSide.toFloat() / min(doc.width, doc.height)
        val reqW = even(doc.width * f0)
        val reqH = even(doc.height * f0)
        val baseBitrate = (opt.tier.mbps * 1_000_000.0 * (fps / 30.0)).toInt().coerceIn(1_000_000, 80_000_000)
        var found: MediaCodec? = null
        var w = 0
        var h = 0
        for (c in candidates(reqW, reqH, fps, baseBitrate)) {
            found = startEncoder(c, fps)
            if (found != null) { w = c.w; h = c.h; break }
        }
        val codec: MediaCodec = found ?: throw IllegalStateException("no encoder")

        onProgress(0.01f)
        val audio = if (doc.musicId.isNotEmpty()) AudioPipeline.encode(ctx, doc.musicId, durationUs, doc.musicVolume) else null
        onProgress(0.04f)

        val outFile = File(ctx.cacheDir, "hibr_${System.currentTimeMillis()}.mp4")
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var videoTrack = -1
        var audioTrack = -1
        var audioIdx = 0
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val renderer = Renderer(Services.fonts) { Services.images.getBlocking(it) }
        val pixels = IntArray(w * h)
        val yP = ByteArray(w * h)
        val uP = ByteArray(w * h / 4)
        val vP = ByteArray(w * h / 4)
        val sx = w.toFloat() / doc.width
        val sy = h.toFloat() / doc.height
        val info = MediaCodec.BufferInfo()
        val aInfo = MediaCodec.BufferInfo()

        fun flushAudio(upToUs: Long) {
            val a = audio ?: return
            while (audioIdx < a.samples.size && a.samples[audioIdx].ptsUs <= upToUs) {
                val s = a.samples[audioIdx++]
                aInfo.set(0, s.data.size, s.ptsUs, s.flags)
                muxer.writeSampleData(audioTrack, ByteBuffer.wrap(s.data), aInfo)
            }
        }

        var ok = false
        var lastStatic = false
        try {
            var frame = 0
            var eosSent = false
            var outDone = false
            while (!outDone) {
                if (isCancelled()) throw Cancelled()
                if (!eosSent) {
                    val idx = codec.dequeueInputBuffer(5_000)
                    if (idx >= 0) {
                        val pts = frame * 1_000_000L / fps
                        if (frame < total) {
                            val t = frame.toFloat() / fps
                            val moving = hasMotion(doc, t)
                            if (moving || !lastStatic || frame == 0) {
                                canvas.save()
                                canvas.scale(sx, sy)
                                renderer.draw(canvas, doc, t)
                                canvas.restore()
                                bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
                                toYuv(pixels, w, h, yP, uP, vP)
                            }
                            lastStatic = !moving
                            val img = codec.getInputImage(idx)
                            if (img != null) fillImage(img, w, h, yP, uP, vP)
                            codec.queueInputBuffer(idx, 0, w * h * 3 / 2, pts, 0)
                            frame++
                            onProgress(0.04f + 0.94f * frame / total)
                        } else {
                            codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eosSent = true
                        }
                    }
                }
                while (true) {
                    val o = codec.dequeueOutputBuffer(info, if (eosSent) 10_000 else 0)
                    if (o == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        videoTrack = muxer.addTrack(codec.outputFormat)
                        if (audio != null) audioTrack = muxer.addTrack(audio.format)
                        muxer.start()
                        muxerStarted = true
                    } else if (o >= 0) {
                        val data = codec.getOutputBuffer(o)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxerStarted) {
                            data.position(info.offset)
                            data.limit(info.offset + info.size)
                            flushAudio(info.presentationTimeUs)
                            muxer.writeSampleData(videoTrack, data, info)
                        }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) { outDone = true; break }
                    }
                }
            }
            if (muxerStarted) {
                flushAudio(Long.MAX_VALUE)
                muxer.stop()
            }
            ok = muxerStarted
        } finally {
            try { codec.stop() } catch (_: Exception) {}
            try { codec.release() } catch (_: Exception) {}
            try { if (!ok && muxerStarted) muxer.stop() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
            bitmap.recycle()
            if (!ok) outFile.delete()
        }
        if (!ok) throw IllegalStateException("muxer failed")
        onProgress(1f)
        return VideoResult(outFile, w, h, reqW, reqH)
    }

    /** ARGB -> YUV420 (BT.709، نطاق محدود)، بتوازي على الأسطر. */
    private fun toYuv(pix: IntArray, w: Int, h: Int, yP: ByteArray, uP: ByteArray, vP: ByteArray) {
        val cw = w / 2
        IntStream.range(0, h / 2).parallel().forEach { cy ->
            val y0 = cy * 2
            for (cx in 0 until cw) {
                val x0 = cx * 2
                var rs = 0
                var gs = 0
                var bs = 0
                for (dy in 0..1) {
                    val rowBase = (y0 + dy) * w
                    for (dx in 0..1) {
                        val p = pix[rowBase + x0 + dx]
                        val r = (p shr 16) and 255
                        val g = (p shr 8) and 255
                        val b = p and 255
                        yP[rowBase + x0 + dx] = (((47 * r + 157 * g + 16 * b + 128) shr 8) + 16).toByte()
                        rs += r; gs += g; bs += b
                    }
                }
                val r = rs shr 2
                val g = gs shr 2
                val b = bs shr 2
                uP[cy * cw + cx] = (((-26 * r - 87 * g + 112 * b + 128) shr 8) + 128).toByte()
                vP[cy * cw + cx] = (((112 * r - 102 * g - 10 * b + 128) shr 8) + 128).toByte()
            }
        }
    }

    private fun fillImage(img: Image, w: Int, h: Int, yP: ByteArray, uP: ByteArray, vP: ByteArray) {
        try {
            val planes = img.planes
            copyPlane(planes[0], yP, w, h)
            copyPlane(planes[1], uP, w / 2, h / 2)
            copyPlane(planes[2], vP, w / 2, h / 2)
        } finally {
            img.close()
        }
    }

    private fun copyPlane(pl: Image.Plane, src: ByteArray, pw: Int, ph: Int) {
        val buf = pl.buffer
        val rs = pl.rowStride
        val ps = pl.pixelStride
        if (ps == 1) {
            for (row in 0 until ph) {
                buf.position(row * rs)
                buf.put(src, row * pw, pw)
            }
        } else {
            for (row in 0 until ph) {
                val base = row * rs
                val sb = row * pw
                for (c in 0 until pw) buf.put(base + c * ps, src[sb + c])
            }
        }
    }
}
