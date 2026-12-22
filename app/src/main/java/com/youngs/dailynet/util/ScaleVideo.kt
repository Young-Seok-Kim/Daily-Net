package com.youngs.dailynet.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.compose.ui.graphics.toArgb
import com.youngs.dailynet.ui.theme.Coral
import com.youngs.dailynet.ui.theme.CoralSoft
import com.youngs.dailynet.ui.theme.Ink
import com.youngs.dailynet.ui.theme.Mint
import com.youngs.dailynet.ui.theme.MintContainerLight
import com.youngs.dailynet.ui.theme.SubInkDark
import com.youngs.dailynet.ui.view.NetScaleArt
import com.youngs.dailynet.ui.view.NetScaleStory
import com.youngs.dailynet.ui.view.ScaleFrame
import com.youngs.dailynet.ui.view.ScalePalette
import com.youngs.dailynet.ui.view.formatKcal
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.ceil

/** 영상에 찍히는 문구. 화면에서 stringResource로 채운다 */
data class ScaleVideoLabels(
    val title: String,
    val date: String,
    val intake: String,
    val burned: String,
    val deficit: String,
    val surplus: String,
    val footer: String
)

/**
 * 저울 연출을 공유용 세로 mp4로 만든다. 소리는 없다.
 *
 * 메뉴 이름과 체중은 넣지 않는다. 끼니별 덩어리와 합계만 보인다.
 *
 * 프레임을 Bitmap에 그려 YUV 버퍼로 넣는다. 인코더 Surface에 바로 그리는 방법은 프레임 시각이
 * 실제 시계를 따라가서, 빨리 그리면 영상이 짧아지고 기기에 따라 프레임이 버려진다.
 */
object ScaleVideo {

    private const val WIDTH = 720
    private const val HEIGHT = 1280
    private const val FPS = 30

    /** 다 놓인 뒤 결과를 읽을 시간(초) */
    private const val HOLD = 1.8f
    private const val TIMEOUT_US = 10_000L

    /** 인코더가 이만큼 아무것도 내놓지 않으면 멈춘 것으로 본다 */
    private const val STALL_MS = 10_000L

    suspend fun encode(file: File, story: NetScaleStory, labels: ScaleVideoLabels) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT601_NTSC)
            setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
            setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val painter = FramePainter(bitmap, labels)
        var muxer: MediaMuxer? = null
        var started = false
        var track = 0
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val moving = ceil(story.duration * FPS).toInt()
            val total = moving + (HOLD * FPS).toInt()
            val yuv = YuvFrame()
            val info = MediaCodec.BufferInfo()
            var next = 0
            var done = false
            var lastProgress = System.currentTimeMillis()

            while (!done) {
                currentCoroutineContext().ensureActive()
                if (next <= total) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val pts = next * 1_000_000L / FPS
                        if (next == total) {
                            codec.queueInputBuffer(index, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        } else {
                            // 멈춘 뒤에는 같은 그림이라 다시 그리지 않는다
                            if (next <= moving) {
                                painter.draw(if (next == moving) story.end() else story.frame(next / FPS.toFloat()))
                                yuv.read(bitmap)
                            }
                            // 줄 간격(stride)이 폭보다 넓은 기기가 있어 크기는 버퍼에서 얻는다
                            val size = codec.getInputBuffer(index)?.capacity() ?: throw IOException("no input buffer")
                            yuv.write(codec.getInputImage(index) ?: throw IOException("no input image"))
                            codec.queueInputBuffer(index, 0, size, pts, 0)
                        }
                        next++
                        lastProgress = System.currentTimeMillis()
                    }
                }
                while (true) {
                    val out = codec.dequeueOutputBuffer(info, if (next > total) TIMEOUT_US else 0)
                    if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        started = true
                    } else if (out >= 0) {
                        val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                        if (info.size > 0 && started && !config) {
                            codec.getOutputBuffer(out)?.let { muxer.writeSampleData(track, it, info) }
                        }
                        codec.releaseOutputBuffer(out, false)
                        lastProgress = System.currentTimeMillis()
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            done = true
                            break
                        }
                    } else {
                        break
                    }
                }
                if (System.currentTimeMillis() - lastProgress > STALL_MS) throw IOException("encoder stalled")
            }
            started = false
            muxer.stop()
        } catch (e: Throwable) {
            file.delete()
            throw e
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (started) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            bitmap.recycle()
        }
    }

    private class FramePainter(bitmap: Bitmap, private val labels: ScaleVideoLabels) {
        private val canvas = Canvas(bitmap)
        private val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val white = 0xFFFFFFFF.toInt()
        private val sub = SubInkDark.toArgb()
        private val art = NetScaleArt(
            ScalePalette(
                metal = MintContainerLight.toArgb(),
                pan = white,
                line = sub,
                text = white,
                subText = sub,
                mint = Mint.toArgb(),
                coral = Coral.toArgb(),
                dark = 0xFF5F8F99.toInt()
            ),
            labels.intake, labels.burned
        )

        fun draw(frame: ScaleFrame) {
            canvas.drawColor(Ink.toArgb())
            text(labels.title, 190f, 52f, white, bold)
            text(labels.date, 244f, 30f, sub, Typeface.DEFAULT)
            canvas.save()
            canvas.translate(20f, 350f)
            art.draw(canvas, WIDTH - 40f, frame)
            canvas.restore()
            val net = frame.net
            val sign = if (net > 0) "+" else if (net < 0) "-" else ""
            text("$sign${formatKcal(abs(net))} kcal", 990f, 92f, (if (net <= 0) Mint else CoralSoft).toArgb(), bold)
            // 다 놓이기 전에는 적자인지 흑자인지 말하지 않는다
            if (frame.drops.all { it >= 1f }) {
                text(if (net <= 0) labels.deficit else labels.surplus, 1050f, 34f, white, Typeface.DEFAULT)
            }
            text(labels.footer, 1200f, 26f, sub, Typeface.DEFAULT)
        }

        private fun text(value: String, y: Float, size: Float, color: Int, face: Typeface) {
            paint.textSize = size
            paint.color = color
            paint.typeface = face
            // 영어 문구가 길어져도 화면 밖으로 나가지 않게 줄인다
            val max = WIDTH - 60f
            val width = paint.measureText(value)
            if (width > max) paint.textSize = size * max / width
            canvas.drawText(value, WIDTH / 2f, y, paint)
        }
    }

    /** ARGB 한 장을 BT.601 제한 범위 YUV420으로 바꿔 들고 있는다 */
    private class YuvFrame {
        private val argb = IntArray(WIDTH * HEIGHT)
        private val y = ByteArray(WIDTH * HEIGHT)
        private val u = ByteArray(WIDTH * HEIGHT / 4)
        private val v = ByteArray(WIDTH * HEIGHT / 4)

        fun read(bitmap: Bitmap) {
            bitmap.getPixels(argb, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
            var chroma = 0
            for (row in 0 until HEIGHT) {
                val start = row * WIDTH
                for (col in 0 until WIDTH) {
                    val c = argb[start + col]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    y[start + col] = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).toByte()
                    if (row % 2 == 0 && col % 2 == 0) {
                        u[chroma] = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).toByte()
                        v[chroma] = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).toByte()
                        chroma++
                    }
                }
            }
        }

        fun write(image: Image) {
            plane(image.planes[0], y, WIDTH, HEIGHT)
            plane(image.planes[1], u, WIDTH / 2, HEIGHT / 2)
            plane(image.planes[2], v, WIDTH / 2, HEIGHT / 2)
        }

        private fun plane(plane: Image.Plane, data: ByteArray, width: Int, height: Int) {
            val buffer = plane.buffer
            for (row in 0 until height) {
                val at = row * plane.rowStride
                if (plane.pixelStride == 1) {
                    buffer.position(at)
                    buffer.put(data, row * width, width)
                } else {
                    for (col in 0 until width) buffer.put(at + col * plane.pixelStride, data[row * width + col])
                }
            }
        }
    }
}
