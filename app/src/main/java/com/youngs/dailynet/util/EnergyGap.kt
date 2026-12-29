package com.youngs.dailynet.util

import com.youngs.dailynet.data.model.DailyRecordModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 기록한 칼로리로 계산한 몸무게 변화와 체중계가 보여준 변화를 견준다.
 *
 * 알려주기만 한다. 기초대사량이나 정산 값을 이 결과로 고치지 않는다. 차이에는 덜 적은 음식,
 * 틀린 추정, 활동량, 몸속 수분이 섞여 있어 어느 하나의 탓으로 돌릴 수 없다.
 */
object EnergyGap {

    /** 체지방 1kg에 해당하는 kcal (periodEval.js KCAL_PER_KG_FAT) */
    private const val KCAL_PER_KG_FAT = 7700.0

    /** 최근 이만큼만 본다. 너무 길면 예전 생활이 섞이고, 짧으면 수분 변동에 묻힌다 */
    const val WINDOW_DAYS = 28L
    const val MIN_SPAN_DAYS = 14
    const val MIN_WEIGH_INS = 5

    /** 기간 중 정산한 날이 이보다 적으면 빠진 날을 짐작해야 해서 견주지 않는다 */
    private const val MIN_COVERAGE = 0.7

    /** 이보다 작은 차이는 맞는 것으로 본다. 음식 추정 오차보다 잘게 말하지 않는다 */
    private const val MIN_GAP_KCAL = 100.0

    data class Result(
        val days: Int,
        val predictedKg: Double,
        val actualKg: Double,
        /** 하루 차이(10 kcal 단위). 양수면 몸무게가 계산보다 덜 빠졌거나 더 늘었다 */
        val dailyGapKcal: Int,
        /** 차이가 몸무게의 들쭉날쭉함으로 설명되는 정도인지 */
        val withinNoise: Boolean
    )

    /** 견줄 만큼 기록이 없으면 null */
    fun of(records: List<DailyRecordModel>, today: LocalDate): Result? {
        val byDate = records
            .mapNotNull { r -> runCatching { LocalDate.parse(r.date) }.getOrNull()?.let { it to r } }
            .filter { (date, _) -> !date.isAfter(today) && date.isAfter(today.minusDays(WINDOW_DAYS + 1)) }

        val weighed = byDate.filter { it.second.weight > 0f }.sortedBy { it.first }
        if (weighed.size < MIN_WEIGH_INS) return null
        val start = weighed.first().first
        val span = ChronoUnit.DAYS.between(start, weighed.last().first).toInt()
        if (span < MIN_SPAN_DAYS) return null

        // 마지막으로 잰 날 먹은 것은 그날 몸무게에 아직 없다. 그 전날까지만 센다
        val nets = byDate.filter { (date, r) ->
            r.finalized && r.hasNutritionData && date >= start && date < weighed.last().first
        }.map { it.second.netCalories.toDouble() }
        if (nets.size < span * MIN_COVERAGE) return null
        val meanNet = nets.average()

        // 첫날과 마지막 날만 빼면 그 이틀의 수분에 결과가 휘둘린다. 전체에 맞는 직선의 기울기를 쓴다
        val x = weighed.map { ChronoUnit.DAYS.between(start, it.first).toDouble() }
        val y = weighed.map { it.second.weight.toDouble() }
        val mx = x.average()
        val my = y.average()
        val sxx = x.sumOf { (it - mx) * (it - mx) }
        val slope = x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / sxx
        val residual = x.indices.sumOf { i -> (y[i] - my - slope * (x[i] - mx)).let { it * it } }
        val slopeError = sqrt(residual / (x.size - 2) / sxx)

        val gap = slope * KCAL_PER_KG_FAT - meanNet
        return Result(
            days = span,
            predictedKg = meanNet * span / KCAL_PER_KG_FAT,
            actualKg = slope * span,
            dailyGapKcal = (gap / 10).roundToInt() * 10,
            withinNoise = abs(gap) < max(MIN_GAP_KCAL, 2 * slopeError * KCAL_PER_KG_FAT)
        )
    }
}
