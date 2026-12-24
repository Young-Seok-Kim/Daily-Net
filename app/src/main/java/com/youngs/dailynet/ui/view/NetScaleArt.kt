package com.youngs.dailynet.ui.view

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** 저울에 쓰는 색(ARGB). 화면은 테마에서, 영수증은 라이트 팔레트로 채운다 */
data class ScalePalette(
    /** 저울대와 받침 */
    val beam: Int,
    /** 블록 위 합계 글자 */
    val text: Int,
    val eat: Int,
    val onEat: Int,
    val burn: Int,
    val onBurn: Int
)

/**
 * 블록 저울. 왼쪽에 먹은 것, 오른쪽에 쓴 것을 쌓는다. 블록 높이가 kcal에 비례하고 무거운 쪽으로 기운다.
 * [WIDTH]×높이 도면 좌표로 그리고 캔버스 폭에 맞춰 늘린다.
 *
 * Compose가 아니라 android.graphics.Canvas로 그린다. 공유 영수증은 화면 밖에서 그려야 해서
 * 화면과 영수증이 그림 하나를 같이 쓰려면 이쪽이어야 한다 (DailyReceiptImage와 같은 이유).
 */
class NetScaleArt(
    private val palette: ScalePalette,
    private val inLabel: String,
    private val outLabel: String,
    private val names: Map<ScaleKind, String>,
    /** 숫자 글꼴. 없으면 기본 굵은 글꼴 */
    numberFace: Typeface? = null,
    private val height: Float = HEIGHT
) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val number = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = numberFace ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        fontFeatureSettings = "tnum"
    }
    // 기본 글꼴은 숫자 폭이 넓어 한 단계 줄인다
    private val numberScale = if (numberFace == null) 0.82f else 1f
    private val path = Path()
    private val rect = RectF()

    fun draw(canvas: Canvas, width: Float, frame: ScaleFrame) {
        canvas.save()
        canvas.scale(width / WIDTH, width / WIDTH)

        val beamY = height - FULCRUM
        fill.color = palette.beam
        path.reset()
        path.moveTo(CX, beamY)
        path.lineTo(CX + 20f, height)
        path.lineTo(CX - 20f, height)
        path.close()
        canvas.drawPath(path, fill)

        val perKcal = perKcal(frame.items, height)
        val angle = frame.angle * TILT

        canvas.save()
        canvas.rotate(angle, CX, beamY)
        val eatTop = stack(canvas, CX - ARM, beamY, frame, burn = false, perKcal)
        val burnTop = stack(canvas, CX + ARM, beamY, frame, burn = true, perKcal)
        fill.color = palette.beam
        rect.set(CX - 150f, beamY - 4f, CX + 150f, beamY + 2f)
        canvas.drawRoundRect(rect, 3f, 3f, fill)
        canvas.restore()

        caption(canvas, -ARM, eatTop - beamY, angle, beamY, inLabel, frame.intake)
        caption(canvas, ARM, burnTop - beamY, angle, beamY, outLabel, frame.burned)
        canvas.restore()
    }

    /** 블록을 아래부터 쌓고 맨 위 y를 돌려준다 */
    private fun stack(
        canvas: Canvas, x: Float, beamY: Float, frame: ScaleFrame, burn: Boolean, perKcal: Float
    ): Float {
        var top = beamY - 4f
        val left = x - BLOCK / 2
        val ink = if (burn) palette.onBurn else palette.onEat
        frame.items.forEachIndexed { i, item ->
            val drop = frame.drops[i]
            if (item.kind.isBurn != burn || drop <= 0f) return@forEachIndexed
            val h = blockHeight(item, perKcal)
            top -= h
            val y = top - (1 - drop * drop) * 70f
            fill.color = if (burn) palette.burn else palette.eat
            rect.set(left, y + 1f, left + BLOCK, y + h - 0.5f)
            canvas.drawRoundRect(rect, 2f, 2f, fill)

            number.color = ink
            // 낮은 블록에서는 글자를 블록 높이에 맞춰 줄인다
            val fit = min(1f, h / 18f)
            number.textSize = 15f * numberScale * fit
            number.textAlign = Paint.Align.RIGHT
            val value = formatKcal(item.kcal)
            canvas.drawText(value, left + BLOCK - 8f, y + h / 2 + 5.2f * numberScale * fit, number)
            // 이름이 숫자에 닿으면 이름만 줄인다
            label.color = ink
            label.textSize = 11.5f * fit
            val name = names[item.kind].orEmpty()
            val room = BLOCK - 22f - number.measureText(value)
            val wide = label.measureText(name)
            if (wide > room) label.textSize *= room / wide
            canvas.drawText(name, left + 8f, y + h / 2 + 4.2f * fit, label)
        }
        return top
    }

    /** 블록 위 "먹은 것 1,540". 기울어도 글자는 눕히지 않는다 */
    private fun caption(canvas: Canvas, dx: Float, dy: Float, angle: Float, beamY: Float, name: String, kcal: Int) {
        val rad = Math.toRadians(angle.toDouble())
        val x = CX + (dx * cos(rad) - dy * sin(rad)).toFloat()
        val y = beamY + (dx * sin(rad) + dy * cos(rad)).toFloat() - 13f
        val value = formatKcal(kcal)
        label.color = palette.text
        label.textSize = 12.5f
        number.color = palette.text
        number.textSize = 17f * numberScale
        number.textAlign = Paint.Align.LEFT
        val nameWidth = label.measureText(name) + 4f
        val start = x - (nameWidth + number.measureText(value)) / 2
        canvas.drawText(name, start, y, label)
        canvas.drawText(value, start + nameWidth, y, number)
    }

    companion object {
        const val WIDTH = 344f
        const val HEIGHT = 214f
        const val COMPACT_HEIGHT = 204f
        private const val CX = WIDTH / 2
        private const val FULCRUM = 24f
        private const val ARM = 86f
        private const val BLOCK = 104f

        /** 블록의 최소 높이. 걸음·간식처럼 작은 값도 이름과 숫자가 읽혀야 한다. 이보다 작은 값끼리는 높이가 같다 */
        private const val MIN_BLOCK = 13f
        private const val MAX_PER_KCAL = 0.066f

        /** 받침·저울대·합계 글자와 기울어 올라가는 몫 */
        private const val RESERVED = 76f

        /** 연출의 기울기(최대 14도)를 블록이 쓰러져 보이지 않는 만큼으로 줄인다 */
        private const val TILT = 0.65f

        /** 얇은 블록도 손가락으로 누를 수 있게 보장하는 높이 */
        private const val MIN_TOUCH = 32f

        /** 다 올렸을 때 더 높은 쪽이 들어가도록 배율을 잡는다. 올리는 동안 블록 크기가 변하지 않는다 */
        private fun perKcal(items: List<ScaleItem>, height: Float): Float {
            val (burn, eat) = items.partition { it.kind.isBurn }
            fun tallest(perKcal: Float) =
                listOf(eat, burn).maxOf { side -> side.sumOf { blockHeight(it, perKcal).toDouble() } }

            val room = height - RESERVED
            if (tallest(MAX_PER_KCAL) <= room) return MAX_PER_KCAL
            // 최소 높이로 늘어난 블록이 있어 나눗셈 한 번으로는 못 구한다. 반씩 좁혀 찾는다
            var low = 0f
            var high = MAX_PER_KCAL
            repeat(16) {
                val mid = (low + high) / 2
                if (tallest(mid) <= room) low = mid else high = mid
            }
            return low
        }

        private fun blockHeight(item: ScaleItem, perKcal: Float): Float = max(MIN_BLOCK, item.kcal * perKcal)

        /**
         * 도면 좌표 ([x], [y])에 놓인 블록. 다 올린 저울을 기준으로 한다. 블록 밖이면 null.
         * 얇은 블록은 [MIN_TOUCH]만큼 넓혀 보고, 겹치면 가운데에 더 가까운 쪽을 고른다.
         */
        fun hit(x: Float, y: Float, frame: ScaleFrame, height: Float = HEIGHT): ScaleKind? {
            val beamY = height - FULCRUM
            // 저울이 기운 만큼 손가락 자리를 되돌리면 블록이 똑바로 선 좌표가 된다
            val rad = Math.toRadians((-frame.angle * TILT).toDouble())
            val dx = x - CX
            val dy = y - beamY
            val ux = (dx * cos(rad) - dy * sin(rad)).toFloat()
            val uy = (dx * sin(rad) + dy * cos(rad)).toFloat()
            val burn = ux > 0
            if (kotlin.math.abs(kotlin.math.abs(ux) - ARM) > BLOCK / 2 + 8f) return null

            val perKcal = perKcal(frame.items, height)
            var bottom = -4f
            return frame.items.filter { it.kind.isBurn == burn }.map { item ->
                val h = blockHeight(item, perKcal)
                val center = bottom - h / 2
                bottom -= h
                item.kind to kotlin.math.abs(uy - center) / (max(h, MIN_TOUCH) / 2)
            }.filter { it.second <= 1f }.minByOrNull { it.second }?.first
        }
    }
}
