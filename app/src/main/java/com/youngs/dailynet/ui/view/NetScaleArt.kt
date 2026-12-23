package com.youngs.dailynet.ui.view

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** 저울에 쓰는 색(ARGB). 화면은 테마에서, 영수증은 라이트 팔레트로 채운다 */
data class ScalePalette(
    val metal: Int,
    val pan: Int,
    val line: Int,
    val text: Int,
    val subText: Int,
    val mint: Int,
    val coral: Int,
    val dark: Int
)

/**
 * 저울 그림. [WIDTH]×[HEIGHT] 도면 좌표로 그리고 캔버스 폭에 맞춰 늘린다.
 *
 * Compose가 아니라 android.graphics.Canvas로 그린다. 공유 영수증은 화면 밖에서 그려야 해서
 * 화면과 영수증이 그림 하나를 같이 쓰려면 이쪽이어야 한다 (DailyReceiptImage와 같은 이유).
 */
class NetScaleArt(
    private val palette: ScalePalette,
    private val inLabel: String,
    private val outLabel: String,
    /** 낮은 저울. 접시 아래 글자를 빼고 줄과 기둥을 줄인다. 합계는 화면이 옆에 따로 적는다 */
    private val compact: Boolean = false
) {

    private val hang = if (compact) 62f else 92f
    private val floor = if (compact) COMPACT_HEIGHT - 6f else 232f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    // 글자 크기 1로 그리면 뭉개지므로 크게 잡고 캔버스를 줄인다
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { textSize = 100f }
    private val bounds = Rect()
    private val path = Path()
    private val rect = RectF()

    fun draw(canvas: Canvas, width: Float, frame: ScaleFrame) {
        canvas.save()
        canvas.scale(width / WIDTH, width / WIDTH)

        // 받침과 기둥
        fill.color = palette.metal
        rect.set(CX - 46f, floor - 10f, CX + 46f, floor)
        canvas.drawRoundRect(rect, 5f, 5f, fill)
        rect.set(CX - 28f, floor - 18f, CX + 28f, floor - 8f)
        canvas.drawRoundRect(rect, 5f, 5f, fill)
        rect.set(CX - 4f, PIVOT_Y, CX + 4f, floor - 14f)
        canvas.drawRoundRect(rect, 4f, 4f, fill)

        val rad = Math.toRadians(frame.angle.toDouble())
        val dx = (ARM * cos(rad)).toFloat()
        val dy = (ARM * sin(rad)).toFloat()

        side(canvas, CX - dx, PIVOT_Y - dy, frame, burn = false)
        side(canvas, CX + dx, PIVOT_Y + dy, frame, burn = true)

        stroke.color = palette.metal
        stroke.strokeWidth = 6f
        canvas.drawLine(CX - dx, PIVOT_Y - dy, CX + dx, PIVOT_Y + dy, stroke)
        fill.color = palette.metal
        canvas.drawCircle(CX, PIVOT_Y, 9f, fill)
        fill.color = palette.coral
        canvas.drawCircle(CX, PIVOT_Y, 4f, fill)
        canvas.restore()
    }

    private fun side(canvas: Canvas, x: Float, y: Float, frame: ScaleFrame, burn: Boolean) {
        val panY = y + hang
        stroke.color = palette.line
        stroke.strokeWidth = 1.4f
        canvas.drawLine(x, y, x - PAN, panY, stroke)
        canvas.drawLine(x, y, x + PAN, panY, stroke)

        val shown = frame.items.indices.filter { frame.items[it].kind.isBurn == burn }
        val slot = 2 * (PAN - 6f) / shown.size.coerceAtLeast(1)
        shown.forEachIndexed { i, index ->
            val drop = frame.drops[index]
            if (drop <= 0f) return@forEachIndexed
            val item = frame.items[index]
            // 열량 차이가 눈에 보이되, 작은 것도 알아볼 수 있을 만큼만 줄인다
            val size = min(slot * 1.08f, 46f) * cbrt(item.kcal / 500f).coerceIn(0.62f, 1.12f)
            canvas.save()
            canvas.translate(x - PAN + 6f + slot * (i + 0.5f), panY - (1 - drop * drop) * 105f)
            canvas.scale(size, size)
            if (item.emoji == null || !emoji(canvas, item.emoji)) icon(canvas, item.kind)
            canvas.restore()
        }

        // 접시
        fill.color = palette.pan
        path.reset()
        path.moveTo(x - PAN - 3f, panY)
        path.lineTo(x + PAN + 3f, panY)
        path.quadTo(x + PAN - 8f, panY + 11f, x, panY + 11f)
        path.quadTo(x - PAN + 8f, panY + 11f, x - PAN - 3f, panY)
        path.close()
        canvas.drawPath(path, fill)

        if (compact) return
        text.typeface = Typeface.DEFAULT
        text.textSize = 11.5f
        text.color = palette.subText
        canvas.drawText(if (burn) outLabel else inLabel, x, panY + 27f, text)
        text.typeface = bold
        text.textSize = 17f
        text.color = palette.text
        canvas.drawText(formatKcal(if (burn) frame.burned else frame.intake), x, panY + 45f, text)
    }

    /** 이모지를 폭 1, 바닥 y=0에 맞춰 그린다. 이 기기 글꼴에 없는 이모지면 그리지 않고 false */
    private fun emoji(canvas: Canvas, value: String): Boolean {
        if (!glyph.hasGlyph(value)) return false
        glyph.getTextBounds(value, 0, value.length, bounds)
        if (bounds.isEmpty) return false
        canvas.save()
        val scale = 0.96f / maxOf(bounds.width(), bounds.height())
        canvas.scale(scale, scale)
        canvas.drawText(value, -bounds.exactCenterX(), -bounds.bottom.toFloat(), glyph)
        canvas.restore()
        return true
    }

    /** 폭 1, 바닥 y=0 기준 그림 */
    private fun icon(canvas: Canvas, kind: ScaleKind) {
        when (kind) {
            ScaleKind.BREAKFAST -> bowl(canvas, 0xFFFFFFFF.toInt(), 0xFFFFF1D6.toInt(), 0xFF5B6FC4.toInt())
            ScaleKind.LUNCH -> bowl(canvas, palette.dark, 0xFFF2B544.toInt(), 0xFF4F9A3C.toInt())
            ScaleKind.DINNER -> bowl(canvas, 0xFFE9D9C4.toInt(), 0xFFD9502F.toInt(), 0xFFFFE3C0.toInt())
            ScaleKind.EXTRA_FOOD -> bowl(canvas, palette.coral, 0xFFC9772B.toInt(), 0xFFFFD98A.toInt())
            ScaleKind.SNACK -> cup(canvas)
            ScaleKind.BMR -> weight(canvas)
            ScaleKind.STEPS -> shoe(canvas)
            ScaleKind.WORKOUT -> dumbbell(canvas)
        }
    }

    private fun bowl(canvas: Canvas, body: Int, food: Int, topping: Int) {
        fill.color = food
        rect.set(-0.42f, -0.66f, 0.42f, -0.18f)
        canvas.drawOval(rect, fill)
        fill.color = topping
        for (i in 0..3) canvas.drawCircle(-0.24f + i * 0.16f, -0.56f - (i % 2) * 0.05f, 0.085f, fill)
        fill.color = body
        path.reset()
        path.moveTo(-0.5f, -0.44f)
        path.lineTo(0.5f, -0.44f)
        path.cubicTo(0.47f, -0.12f, 0.28f, -0.05f, 0.2f, 0f)
        path.lineTo(-0.2f, 0f)
        path.cubicTo(-0.28f, -0.05f, -0.47f, -0.12f, -0.5f, -0.44f)
        path.close()
        canvas.drawPath(path, fill)
        // 흰 그릇이 흰 카드에 묻히지 않게 테두리를 얇게 두른다
        stroke.color = palette.line
        stroke.strokeWidth = 0.025f
        canvas.drawPath(path, stroke)
    }

    private fun cup(canvas: Canvas) {
        stroke.color = palette.coral
        stroke.strokeWidth = 0.06f
        canvas.drawLine(0.04f, -0.8f, 0.14f, -1.12f, stroke)
        fill.color = 0xFF6B3A20.toInt()
        path.reset()
        path.moveTo(-0.3f, -0.8f)
        path.lineTo(0.3f, -0.8f)
        path.lineTo(0.22f, 0f)
        path.lineTo(-0.22f, 0f)
        path.close()
        canvas.drawPath(path, fill)
        fill.color = palette.mint
        rect.set(-0.27f, -0.56f, 0.27f, -0.26f)
        canvas.drawRect(rect, fill)
        fill.color = palette.pan
        rect.set(-0.35f, -0.88f, 0.35f, -0.76f)
        canvas.drawRoundRect(rect, 0.05f, 0.05f, fill)
    }

    private fun weight(canvas: Canvas) {
        fill.color = palette.mint
        canvas.drawCircle(0f, -0.98f, 0.15f, fill)
        rect.set(-0.07f, -0.9f, 0.07f, -0.7f)
        canvas.drawRect(rect, fill)
        path.reset()
        path.moveTo(-0.34f, -0.76f)
        path.lineTo(0.34f, -0.76f)
        path.lineTo(0.46f, 0f)
        path.lineTo(-0.46f, 0f)
        path.close()
        canvas.drawPath(path, fill)
        fill.color = palette.dark
        rect.set(-0.2f, -0.42f, 0.2f, -0.34f)
        canvas.drawRoundRect(rect, 0.04f, 0.04f, fill)
    }

    private fun shoe(canvas: Canvas) {
        fill.color = palette.coral
        path.reset()
        path.moveTo(-0.48f, -0.1f)
        path.lineTo(-0.48f, -0.52f)
        path.quadTo(-0.3f, -0.4f, -0.12f, -0.56f)
        path.quadTo(0.04f, -0.32f, 0.32f, -0.3f)
        path.quadTo(0.5f, -0.27f, 0.5f, -0.1f)
        path.close()
        canvas.drawPath(path, fill)
        stroke.color = 0xFFFFFFFF.toInt()
        stroke.strokeWidth = 0.045f
        canvas.drawLine(-0.05f, -0.34f, 0.03f, -0.42f, stroke)
        canvas.drawLine(0.06f, -0.27f, 0.14f, -0.35f, stroke)
        fill.color = palette.dark
        rect.set(-0.5f, -0.12f, 0.52f, 0f)
        canvas.drawRoundRect(rect, 0.06f, 0.06f, fill)
    }

    private fun dumbbell(canvas: Canvas) {
        fill.color = palette.metal
        rect.set(-0.3f, -0.34f, 0.3f, -0.24f)
        canvas.drawRect(rect, fill)
        fill.color = palette.dark
        for (side in intArrayOf(-1, 1)) {
            rect.set(side * 0.28f - 0.08f, -0.58f, side * 0.28f + 0.08f, 0f)
            canvas.drawRoundRect(rect, 0.05f, 0.05f, fill)
            rect.set(side * 0.43f - 0.06f, -0.48f, side * 0.43f + 0.06f, -0.1f)
            canvas.drawRoundRect(rect, 0.05f, 0.05f, fill)
        }
    }

    companion object {
        const val WIDTH = 360f
        const val HEIGHT = 238f
        const val COMPACT_HEIGHT = 156f
        private const val CX = WIDTH / 2
        private const val PIVOT_Y = 42f
        private const val ARM = 106f
        private const val PAN = 58f
    }
}
