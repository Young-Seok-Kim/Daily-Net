package com.youngs.dailynet.ui.view

import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.util.ScaleEmoji
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/*
 * 칼로리 저울의 움직임. 어느 시각에 무엇이 떨어져 있고 저울이 몇 도 기울었는지를 센다.
 *
 * 시각만 주면 답이 정해지는 순수 함수로 둔다. 그래서 앱 화면과 영수증(DailyReceiptImage)이
 * 같은 저울을 그리고, 숫자가 맞는지 JVM 테스트로 확인할 수 있다.
 */

enum class ScaleKind(val isBurn: Boolean) {
    BREAKFAST(false), LUNCH(false), DINNER(false), SNACK(false), EXTRA_FOOD(false),
    BMR(true), STEPS(true), WORKOUT(true)
}

/** @param emoji 이름에 맞는 그림([ScaleEmoji]). 없으면 [kind]마다 정해 둔 그림을 그린다 */
data class ScaleItem(val kind: ScaleKind, val kcal: Int, val emoji: String? = null)

/** 저울에 올릴 것. 먹은 것을 끼니 순으로, 그다음 기초대사·걸음·운동. 0kcal은 올리지 않는다 */
fun scaleItemsOf(detail: AnalysisDetail): List<ScaleItem> {
    val (steps, workouts) = detail.exercises.partition { DailyReceiptBuilder.isStepsItem(it.name) }
    return listOf(
        ScaleItem(ScaleKind.BREAKFAST, detail.calories.breakfast, ScaleEmoji.of(detail.meals.breakfast, ScaleEmoji::food)),
        ScaleItem(ScaleKind.LUNCH, detail.calories.lunch, ScaleEmoji.of(detail.meals.lunch, ScaleEmoji::food)),
        ScaleItem(ScaleKind.DINNER, detail.calories.dinner, ScaleEmoji.of(detail.meals.dinner, ScaleEmoji::food)),
        ScaleItem(ScaleKind.SNACK, detail.calories.snack, ScaleEmoji.of(detail.meals.snack, ScaleEmoji::food)),
        ScaleItem(ScaleKind.BMR, detail.bmr),
        ScaleItem(ScaleKind.STEPS, steps.sumOf { it.kcal }),
        ScaleItem(ScaleKind.WORKOUT, workouts.sumOf { it.kcal }, ScaleEmoji.of(workouts, ScaleEmoji::sport))
    ).filter { it.kcal > 0 }
}

/**
 * 기록 한 건을 저울에 올린다. 항목별 결과가 없는 예전 기록은 저장된 집계값으로 올리고,
 * 집계값도 없으면(b24 이전) 빈 목록이다.
 */
fun scaleItemsOf(record: DailyRecordModel): List<ScaleItem> {
    record.analysisDetail?.takeIf { it.isRenderable }?.let { return scaleItemsOf(it) }
    if (!record.hasNutritionData) return emptyList()
    return listOf(
        ScaleItem(ScaleKind.BREAKFAST, record.breakfastKcal),
        ScaleItem(ScaleKind.LUNCH, record.lunchKcal),
        ScaleItem(ScaleKind.DINNER, record.dinnerKcal),
        ScaleItem(ScaleKind.SNACK, record.snackKcal),
        ScaleItem(ScaleKind.BMR, record.bmr),
        ScaleItem(ScaleKind.WORKOUT, record.exerciseKcal)
    ).filter { it.kcal > 0 }
}

/**
 * 한순간의 저울.
 * @param drops 물건마다 떨어진 정도. 0이면 아직 안 보이고 1이면 접시에 놓였다
 * @param angle 기울기(도). 양수면 오른쪽(쓴 것)이 내려간다
 */
data class ScaleFrame(
    val items: List<ScaleItem>,
    val drops: List<Float>,
    val angle: Float,
    val intake: Int,
    val burned: Int
) {
    val net: Int get() = intake - burned
}

class NetScaleStory(private val items: List<ScaleItem>) {

    /** 마지막 물건이 놓이고 저울이 멈출 때까지(초) */
    val duration: Float = if (items.isEmpty()) 0f else landAt(items.lastIndex) + SETTLE

    private fun landAt(index: Int): Float = START + index * GAP + DROP

    fun frame(seconds: Float): ScaleFrame {
        var intake = 0
        var burned = 0
        var angle = 0f
        val drops = items.mapIndexed { i, item ->
            val since = seconds - landAt(i)
            if (since >= 0f) {
                val before = angleFor(intake - burned)
                if (item.kind.isBurn) burned += item.kcal else intake += item.kcal
                // 놓일 때마다 늘어난 만큼의 흔들림을 더한다
                angle += (angleFor(intake - burned) - before) * settle(since)
            }
            ((since + DROP) / DROP).coerceIn(0f, 1f)
        }
        return ScaleFrame(items, drops, angle, intake, burned)
    }

    /** 연출이 끝난 모습. 기울기까지 완전히 멈춘 값 */
    fun end(): ScaleFrame {
        val intake = items.filterNot { it.kind.isBurn }.sumOf { it.kcal }
        val burned = items.filter { it.kind.isBurn }.sumOf { it.kcal }
        return ScaleFrame(items, items.map { 1f }, angleFor(intake - burned), intake, burned)
    }

    companion object {
        private const val START = 0.15f
        private const val GAP = 0.42f
        private const val DROP = 0.32f
        private const val SETTLE = 1.5f
        const val MAX_ANGLE = 14f

        /** 순칼로리를 기울기로. 차이가 커도 저울이 뒤집히지 않게 끝을 눌러 준다 */
        fun angleFor(net: Int): Float = -MAX_ANGLE * tanh(net / 750f)

        /** 감쇠 진동. 0에서 시작해 1을 살짝 넘었다가 1로 멈춘다 */
        private fun settle(t: Float): Float {
            val omega = 8f
            val zeta = 0.38f
            val damped = omega * sqrt(1 - zeta * zeta)
            return 1f - exp(-zeta * omega * t) * (cos(damped * t) + zeta * omega / damped * sin(damped * t))
        }
    }
}
