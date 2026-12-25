package com.youngs.dailynet.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.view.NetScaleStory
import com.youngs.dailynet.ui.view.ScaleItem
import com.youngs.dailynet.ui.view.ScaleKind
import com.youngs.dailynet.ui.view.formatKcal
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * 위젯에 넣을 그림. 위젯은 앱 글꼴도 회전도 쓸 수 없어 숫자와 저울을 비트맵으로 만든다.
 *
 * 색을 칠하지 않고 검은 도형만 그린다. 색은 위젯이 색 리소스로 입힌다(ColorFilter.tint).
 * 여기서 칠해 두면 다크 모드로 바뀌어도 다음 갱신까지 옛 색이 남는다. 그래서 색마다 한 장([Layer])이다.
 */
object WidgetArt {

    enum class Layer { BEAM, EAT, ON_EAT, BURN, ON_BURN }

    /** 저울 도면(dp). 홈 저울(NetScaleArt)을 줄이면 글자가 안 읽혀 위젯용 치수를 따로 둔다 */
    enum class Size(
        val width: Float, val height: Float, val arm: Float, val block: Float,
        val fulcrum: Float, val stack: Float, val minBlock: Float, val labeled: Boolean
    ) {
        /** 두 칸. 양쪽 합계만 막대 하나씩 */
        MINI(62f, 50f, 11.5f, 18f, 8f, 34f, 0f, false),
        /** 네 칸. 끼니별 블록과 이름·숫자 */
        FULL(232f, 150f, 51f, 92f, 22f, 94f, 15f, true)
    }

    /** 홈 저울과 같은 비율로 기울기를 줄인다 (NetScaleArt.TILT) */
    private const val TILT = 0.65f

    /** 비트맵 해상도 상한. 위젯 하나가 넘길 수 있는 비트맵 용량이 정해져 있다 */
    private const val MAX_SCALE = 2.5f

    private fun numberPaint(context: Context) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = runCatching { ResourcesCompat.getFont(context, R.font.barlow_condensed_digits) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
    }

    /** 숫자 글자에 딱 맞춘 그림. 크기는 위젯이 정한다 */
    fun number(context: Context, text: String): Bitmap {
        val paint = numberPaint(context).apply { textSize = 150f }
        val bounds = Rect()
        // 쉼표가 있어도 높이가 같도록 세로는 숫자 0에 맞추고, 쉼표 꼬리만큼 아래를 남긴다
        paint.getTextBounds("0", 0, 1, bounds)
        val top = bounds.top
        paint.getTextBounds(text, 0, text.length, bounds)
        val bitmap = Bitmap.createBitmap(
            max(1, bounds.width() + 4), max(1, max(bounds.bottom, 0) - top + 2), Bitmap.Config.ARGB_8888
        )
        Canvas(bitmap).drawText(text, 2f - bounds.left, 1f - top, paint)
        return bitmap
    }

    fun scale(
        context: Context, items: List<ScaleItem>, size: Size, layer: Layer, names: Map<ScaleKind, String>
    ): Bitmap {
        val px = min(context.resources.displayMetrics.density, MAX_SCALE)
        val bitmap = Bitmap.createBitmap(
            ceil(size.width * px).toInt(), ceil(size.height * px).toInt(), Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.scale(px, px)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        val cx = size.width / 2
        val beamY = size.height - size.fulcrum
        val (burn, eat) = items.partition { it.kind.isBurn }

        if (layer == Layer.BEAM) {
            val half = size.fulcrum * 0.7f
            canvas.drawPath(Path().apply {
                moveTo(cx, beamY)
                lineTo(cx + half, size.height)
                lineTo(cx - half, size.height)
                close()
            }, fill)
        }

        canvas.rotate(NetScaleStory.angleFor(eat.sumOf { it.kcal } - burn.sumOf { it.kcal }) * TILT, cx, beamY)
        val thick = if (size.labeled) 5f else 3.5f
        when (layer) {
            Layer.BEAM -> {
                val reach = size.arm + size.block / 2 + 4f
                canvas.drawRoundRect(
                    RectF(cx - reach, beamY - thick / 2, cx + reach, beamY + thick / 2), thick / 2, thick / 2, fill
                )
            }
            Layer.EAT, Layer.ON_EAT ->
                side(context, canvas, cx - size.arm, beamY - thick / 2, eat, burn, size, layer == Layer.ON_EAT, names, fill)
            Layer.BURN, Layer.ON_BURN ->
                side(context, canvas, cx + size.arm, beamY - thick / 2, burn, eat, size, layer == Layer.ON_BURN, names, fill)
        }
        return bitmap
    }

    private fun side(
        context: Context, canvas: Canvas, x: Float, floor: Float, items: List<ScaleItem>, other: List<ScaleItem>,
        size: Size, text: Boolean, names: Map<ScaleKind, String>, fill: Paint
    ) {
        if (text && !size.labeled) return
        val mine = items.map { it.kcal }
        val perKcal = perKcal(mine, other.map { it.kcal }, size.stack, size.minBlock)
        val left = x - size.block / 2
        if (!size.labeled) {
            canvas.drawRoundRect(RectF(left, floor - mine.sum() * perKcal, left + size.block, floor), 2f, 2f, fill)
            return
        }
        val number = numberPaint(context).apply { textAlign = Paint.Align.RIGHT }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        var bottom = floor
        items.forEach { item ->
            val h = max(size.minBlock, item.kcal * perKcal)
            val top = bottom - h
            if (!text) {
                canvas.drawRoundRect(RectF(left, top + 1f, left + size.block, bottom - 0.5f), 2f, 2f, fill)
            } else {
                val fit = min(1f, h / 18f)
                val value = formatKcal(item.kcal)
                number.textSize = 16f * fit
                canvas.drawText(value, left + size.block - 7f, top + h / 2 + 5.6f * fit, number)
                // 이름이 숫자에 닿으면 이름만 줄인다
                val name = names[item.kind].orEmpty()
                label.textSize = 11.5f * fit
                val room = size.block - 18f - number.measureText(value)
                val wide = label.measureText(name)
                if (wide > room) label.textSize *= room / wide
                canvas.drawText(name, left + 7f, top + h / 2 + 4.2f * fit, label)
            }
            bottom = top
        }
    }

    /** 더 높은 쪽이 [room]에 들어가는 1kcal의 높이. 작은 값은 [minBlock]까지 늘어나 나눗셈으로는 못 구한다 */
    internal fun perKcal(a: List<Int>, b: List<Int>, room: Float, minBlock: Float): Float {
        fun tall(k: Float) = listOf(a, b).maxOf { side -> side.sumOf { max(minBlock, it * k).toDouble() } }
        var low = 0f
        var high = room / max(1, max(a.sum(), b.sum()))
        if (tall(high) <= room) return high
        repeat(16) {
            val mid = (low + high) / 2
            if (tall(mid) <= room) low = mid else high = mid
        }
        return low
    }
}
