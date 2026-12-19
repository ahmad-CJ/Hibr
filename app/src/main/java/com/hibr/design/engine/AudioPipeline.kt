package com.hibr.design.engine

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import com.hibr.design.data.Services
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min

/**
 * يفكّ ترميز الموسيقى (OGG / MP3 / AAC ...) ثم يعيد ترميزها AAC داخل MP4،
 * مع تكرار المقطع ليغطي مدة الفيديو وتخفيت البداية والنهاية.
 */
object AudioPipeline {
    class Sample(val data: ByteArray, val ptsUs: Long, val flags: Int)
    class Encoded(val format: MediaFormat, val samples: List<Sample>)
    private class Pcm(val sampleRate: Int, val channels: Int, val data: ShortArray)

    fun encode(ctx: Context, musicId: String, durationUs: Long, volume: Float): Encoded? = try {
        val pcm = decode(ctx, musicId, durationUs)
        if (pcm == null || pcm.data.isEmpty()) null else encodeAac(pcm, durationUs, volume)
    } catch (e: Throwable) {
        null
    }

    private fun decode(ctx: Context, id: String, maxUs: Long): Pcm? {
        val ex = MediaExtractor()
        var afd: AssetFileDescriptor? = null
        try {
            if (id.startsWith("asset:")) {
                afd = ctx.assets.openFd(id.removePrefix("asset:"))
                ex.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            } else {
                val f = Services.music.file(id) ?: return null
                ex.setDataSource(f.absolutePath)
            }
            var track = -1
            var fmt: MediaFormat? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) { track = i; fmt = f; break }
            }
            if (track < 0 || fmt == null) return null
            ex.selectTrack(track)
            var sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            dec.configure(fmt, null, null, 0)
            dec.start()
            var out = ShortArray(sr * max(ch, 1) * 8)
            var n = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val i = dec.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val buf = dec.getInputBuffer(i)!!
                            val size = ex.readSampleData(buf, 0)
                            if (size < 0) {
                                dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                dec.queueInputBuffer(i, 0, size, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }
                    val o = dec.dequeueOutputBuffer(info, 10_000)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val of = dec.outputFormat
                        sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else if (o >= 0) {
                        val ob = dec.getOutputBuffer(o)!!
                        ob.position(info.offset)
                        ob.limit(info.offset + info.size)
                        val sb = ob.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val count = sb.remaining()
                        if (n + count > out.size) out = out.copyOf(max(out.size * 2, n + count))
                        sb.get(out, n, count)
                        n += count
                        dec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        val needed = maxUs * sr.toLong() * ch / 1_000_000L
                        if (n >= needed) outputDone = true
                    }
                }
            } finally {
                try { dec.stop() } catch (_: Exception) {}
                dec.release()
            }
            if (ch < 1 || ch > 2) return null
            return Pcm(sr, ch, out.copyOf(n))
        } finally {
            ex.release()
            afd?.close()
        }
    }

    private fun encodeAac(pcm: Pcm, durationUs: Long, volume: Float): Encoded? {
        val sr = pcm.sampleRate
        val ch = pcm.channels
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sr, ch).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 160_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65_536)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        enc.start()
        val totalFrames = durationUs * sr / 1_000_000L
        val pcmFrames = pcm.data.size / ch
        if (pcmFrames <= 0) { enc.release(); return null }
        val fadeIn = (sr * 0.3f).toLong()
        val fadeOut = (sr * 1.2f).toLong()
        var fed = 0L
        var eos = false
        var done = false
        var outFormat: MediaFormat? = null
        val samples = ArrayList<Sample>()
        val info = MediaCodec.BufferInfo()
        try {
            while (!done) {
                if (!eos) {
                    val idx = enc.dequeueInputBuffer(10_000)
                    if (idx >= 0) {
                        val buf = enc.getInputBuffer(idx)!!
                        buf.clear()
                        val cap = buf.capacity() / (2 * ch)
                        val n = min(cap.toLong(), totalFrames - fed).toInt()
                        val pts = fed * 1_000_000L / sr
                        if (n <= 0) {
                            enc.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eos = true
                        } else {
                            val sb = buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            for (f in 0 until n) {
                                val gpos = fed + f
                                var g = volume
                                if (gpos < fadeIn) g *= gpos.toFloat() / fadeIn
                                val rem = totalFrames - gpos
                                if (rem < fadeOut) g *= rem.toFloat() / fadeOut
                                val base = ((gpos % pcmFrames).toInt()) * ch
                                for (c in 0 until ch) {
                                    val v = (pcm.data[base + c] * g).toInt().coerceIn(-32768, 32767)
                                    sb.put(v.toShort())
                                }
                            }
                            enc.queueInputBuffer(idx, 0, n * ch * 2, pts, 0)
                            fed += n
                        }
                    }
                }
                while (true) {
                    val o = enc.dequeueOutputBuffer(info, if (eos) 10_000 else 0)
                    if (o == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        outFormat = enc.outputFormat
                    } else if (o >= 0) {
                        val ob = enc.getOutputBuffer(o)!!
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            ob.position(info.offset)
                            ob.limit(info.offset + info.size)
                            val bytes = ByteArray(info.size)
                            ob.get(bytes)
                            samples += Sample(bytes, info.presentationTimeUs, info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME)
                        }
                        enc.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) { done = true; break }
                    }
                }
            }
        } finally {
            try { enc.stop() } catch (_: Exception) {}
            enc.release()
        }
        val f = outFormat ?: return null
        return Encoded(f, samples)
    }
}
