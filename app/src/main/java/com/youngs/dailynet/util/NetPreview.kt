package com.youngs.dailynet.util

import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.data.model.DailyRecordModel
import kotlin.math.roundToInt

/**
 * "여기서 더 움직이면 / 더 먹으면" 순칼로리가 얼마가 되는지 세는 산수.
 *
 * 기록을 바꾸지 않는다. 화면에서 밀어 보는 동안만 쓰는 값이라 저장도, 서버 호출도, 분석 횟수 차감도 없다.
 *
 * 식과 상수는 서버(functions/exerciseCalc.js)와 같아야 한다. 다르면 미리 본 값과 실제로 하고 나서
 * 분석한 값이 어긋난다. 서버 쪽을 고치면 여기도 같이 고친다.
 */
object NetPreview {

    /** 걸음 하나에 체중 1kg당 소모 kcal (exerciseCalc.js KCAL_PER_STEP_PER_KG) */
    private const val KCAL_PER_STEP_PER_KG = 0.0004

    /** 체지방 1kg에 해당하는 kcal (periodEval.js KCAL_PER_KG_FAT) */
    private const val KCAL_PER_KG_FAT = 7700.0

    /** 더해 볼 양. 전부 0이면 지금 기록 그대로다 */
    data class Extra(val steps: Int = 0, val mets: Double = 0.0, val minutes: Int = 0, val foodKcal: Int = 0) {
        val isEmpty: Boolean get() = steps == 0 && minutes == 0 && foodKcal == 0
    }

    data class Result(val intake: Int, val burned: Int, val stepKcal: Int, val workoutKcal: Int) {
        val net: Int get() = intake - burned
    }

    /** 고를 수 있는 운동 하나와 그 강도 */
    data class Sport(val name: String, val mets: Double)

    /** 이름에 붙은 양. "킥복싱 50분"과 "킥복싱 1시간"을 같은 운동으로 묶으려고 뗀다 */
    private val AMOUNT = Regex(
        """\d[\d,.]*\s*(시간|분|초|km|m|회|개|세트|hours?|hrs?|h|minutes?|mins?|sec|reps?|sets?)(?![a-z])""",
        RegexOption.IGNORE_CASE
    )

    /** 이만큼의 최근 정산에서만 찾는다. 몇 달 전에 그만둔 운동이 앞에 오지 않게 한다 */
    private const val RECENT_RECORDS = 60

    /**
     * 내가 했던 운동을 자주 한 순서로.
     *
     * 강도(METs)는 정산할 때 AI가 정해 기록에 남긴 값이다. 그걸 다시 쓰므로 복싱처럼 종목마다 다른
     * 강도도 AI를 또 부르지 않고 셀 수 있다. 같은 운동은 가장 최근 강도를 쓴다.
     * 강도가 없는 항목(걸음, b53 이전 기록)은 셀 수 없어 뺀다.
     */
    fun pastSports(records: List<DailyRecordModel>, limit: Int = 20): List<Sport> =
        records.filter { it.analysisDetail != null }
            .sortedByDescending { it.date }
            .take(RECENT_RECORDS)
            .flatMap { it.analysisDetail?.exercises.orEmpty() }
            .filter { it.mets > 0f }
            .map { Sport(sportName(it.name), it.mets.toString().toDouble()) }
            .filter { it.name.isNotEmpty() && !isWalking(it.name) }
            .groupBy { it.name }
            .values
            .sortedByDescending { it.size }
            .take(limit)
            .map { it.first() }

    /** 걷기는 걸음 수로 따로 더한다. 운동 목록에도 두면 같은 걸 두 군데서 고르게 된다 */
    private val WALKING = Regex("""걷기|산책|도보|워킹|\bwalk""", RegexOption.IGNORE_CASE)

    fun isWalking(name: String): Boolean = WALKING.containsMatchIn(name)

    /** 운동 이름에서 시간·횟수를 뗀다 */
    fun sportName(raw: String): String =
        raw.replace(AMOUNT, " ").replace(Regex("""\(\s*\)"""), " ").replace(Regex("""\s+"""), " ").trim(' ', ',', '·')

    /** 했던 운동 뒤에 기본 종목을 붙인다. 이미 한 운동과 이름이 겹치는 기본 종목은 뺀다 */
    fun sportChoices(past: List<Sport>, basics: List<Sport>): List<Sport> =
        past + basics.filter { basic -> past.none { it.name.contains(basic.name, ignoreCase = true) } }

    fun stepKcal(weightKg: Float, steps: Int): Int =
        (KCAL_PER_STEP_PER_KG * weightKg * steps).roundToInt().coerceAtLeast(0)

    /** METs × 3.5 × 체중 ÷ 200 × 분 */
    fun workoutKcal(mets: Double, weightKg: Float, minutes: Int): Int =
        (mets * 3.5 * weightKg / 200 * minutes).roundToInt().coerceAtLeast(0)

    fun apply(detail: AnalysisDetail, weightKg: Float, extra: Extra): Result {
        val steps = stepKcal(weightKg, extra.steps)
        val workout = workoutKcal(extra.mets, weightKg, extra.minutes)
        return Result(
            intake = detail.totals.intake + extra.foodKcal,
            burned = detail.totals.burned + steps + workout,
            stepKcal = steps,
            workoutKcal = workout
        )
    }

    /** 이런 날이 7일 이어졌을 때의 순칼로리 합 */
    fun weekNet(net: Int): Int = net * 7

    /** 순칼로리를 체지방으로 환산한 예상 변화(kg). 음수가 감량 */
    fun fatKg(net: Int): Double = net / KCAL_PER_KG_FAT
}
