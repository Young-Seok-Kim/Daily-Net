package com.youngs.dailynet.ui.view

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.PreviewFood
import com.youngs.dailynet.util.PreviewLookup
import kotlin.math.roundToInt

private const val STEP_UNIT = 500
private const val MINUTE_UNIT = 5
private const val FOOD_UNIT = 50
private const val MAX_MINUTES = 180

/**
 * 기록에 없어도 고를 수 있는 기본 종목과 표준 강도(METs).
 * 값은 서버가 상식 범위로 보는 구간(functions/exerciseCheck.js BANDS) 안에 있어야 한다.
 */
private val BASIC_SPORTS = listOf(
    R.string.preview_walk to 4.3,
    R.string.preview_run to 9.8,
    R.string.preview_strength to 3.5,
    R.string.preview_bike to 6.8,
    R.string.preview_boxing to 7.8,
    R.string.preview_swim to 5.8
)

/**
 * "더 하면 / 더 먹으면" 미리보기. 밀어 보는 동안 저울과 순칼로리가 바로 바뀐다.
 * 기록은 바꾸지 않는다. 계산은 앱이 하고([NetPreview]), 처음 보는 운동·음식을 적고 단추를 눌렀을 때만
 * AI에 강도나 열량을 한 번 묻는다([PreviewLookup]).
 *
 * @param weight 계산에 쓸 체중. 0이면 소모량을 셀 수 없어 먹는 쪽만 보여준다
 * @param pastSports 내가 했던 운동과 그때 AI가 정한 강도 ([NetPreview.pastSports])
 * @param foods 자주 먹는 메뉴. 예전 분석에서 쌓인 평균 열량이 있는 것만 단추로 보인다
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetPreviewSheet(
    detail: AnalysisDetail,
    weight: Float,
    pastSports: List<NetPreview.Sport>,
    foods: List<FavoriteItemEntity>,
    lookup: MainViewModel.PreviewLookupState,
    onLookupSport: (String, (NetPreview.Sport) -> Unit) -> Unit,
    onLookupFood: (String, (PreviewFood) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var steps by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    var sportName by rememberSaveable { mutableStateOf<String?>(null) }
    var food by rememberSaveable { mutableIntStateOf(0) }
    var pickedFoods by rememberSaveable { mutableStateOf(emptyList<String>()) }

    var sportText by rememberSaveable { mutableStateOf("") }
    var foodText by rememberSaveable { mutableStateOf("") }

    // 자주 먹는 것 전부에서 이름을 찾되, 단추로는 앞의 몇 개와 직접 고른 것만 보인다
    val known = remember(foods, lookup.foods) {
        (lookup.foods + foods.mapNotNull { item ->
            item.averageKcal?.takeIf { it > 0 }?.let { PreviewFood(item.text, it) }
        }).distinctBy { it.name }
    }
    val menu = known.filterIndexed { i, item -> i < lookup.foods.size + 6 || item.name in pickedFoods }
    val menuKcal = menu.filter { it.name in pickedFoods }.sumOf { it.kcal }
    val basics = BASIC_SPORTS.map { (name, mets) -> NetPreview.Sport(stringResource(name), mets) }
    val sports = remember(pastSports, basics, lookup.sports) {
        (lookup.sports + NetPreview.sportChoices(pastSports, basics)).distinctBy { it.name }
    }
    val sport = sports.firstOrNull { it.name == sportName } ?: sports.first()
    val extra = NetPreview.Extra(steps, sport.mets, minutes, food + menuKcal)
    val result = NetPreview.apply(detail, weight, extra)
    val before = detail.totals.net

    val items = remember(detail, result, extra) { previewItems(detail, extra.foodKcal, result) }
    val angle by animateFloatAsState(
        targetValue = NetScaleStory.angleFor(result.net),
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow),
        label = "previewAngle"
    )

    fun useSport(choice: NetPreview.Sport) {
        sportName = choice.name
        // 적은 시간이 있으면 그 시간으로, 없으면 바로 차이가 보이게 30분으로 맞춘다
        val written = PreviewLookup.minutesOf(sportText)
        if (written > 0) minutes = written.coerceAtMost(MAX_MINUTES) else if (minutes == 0) minutes = 30
        sportText = ""
    }

    fun useFood(choice: PreviewFood) {
        if (choice.name !in pickedFoods) pickedFoods = pickedFoods + choice.name
        foodText = ""
    }

    // 적은 이름이 이미 아는 것이면 AI를 부르지 않는다
    val typedSport = NetPreview.sportName(sportText)
    val knownSport = sports.firstOrNull { PreviewLookup.sameName(it.name, typedSport) }
    val knownFood = known.firstOrNull { PreviewLookup.sameName(it.name, foodText) }

    DnFormSheet(
        title = stringResource(R.string.preview_title),
        subtitle = stringResource(R.string.preview_subtitle),
        onDismiss = onDismiss,
        primaryLabel = stringResource(R.string.preview_reset),
        primaryEnabled = !extra.isEmpty,
        // 슬라이더를 밀다가 시트가 같이 내려가지 않게 한다
        swipeDismissible = false,
        onPrimary = {
            steps = 0
            minutes = 0
            food = 0
            pickedFoods = emptyList()
        },
        // 아래쪽 칸을 밀 때도 저울이 어떻게 바뀌는지 보여야 한다
        pinned = {
            NetScale(
                frame = { ScaleFrame(items, items.map { 1f }, angle, result.intake, result.burned) },
                modifier = Modifier.fillMaxWidth(0.68f).align(Alignment.CenterHorizontally)
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                KcalValue(
                    value = result.net, style = MaterialTheme.typography.headlineMedium,
                    withUnit = true, modifier = Modifier.weight(1f)
                )
                if (!extra.isEmpty) {
                    Text(
                        stringResource(R.string.preview_delta, before, result.net - before),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Text(
            stringResource(R.string.preview_week, weekKgText(result.net)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (weight > 0f) {
            PreviewSlider(
                label = stringResource(R.string.preview_steps),
                value = if (steps == 0) "0" else stringResource(R.string.preview_steps_value, steps, result.stepKcal),
                position = steps, max = 15000, unit = STEP_UNIT, onChange = { steps = it }
            )
            PreviewSlider(
                label = stringResource(R.string.preview_minutes),
                value = if (minutes == 0) "0" else stringResource(R.string.preview_minutes_value, minutes, result.workoutKcal),
                position = minutes, max = MAX_MINUTES, unit = MINUTE_UNIT, onChange = { minutes = it }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sports.forEach { choice ->
                    FilterChip(
                        selected = sport == choice,
                        onClick = { sportName = choice.name },
                        label = { Text(choice.name) }
                    )
                }
            }
            Text(
                stringResource(
                    when (sport) {
                        in lookup.sports -> R.string.preview_mets_ai
                        in pastSports -> R.string.preview_mets_past
                        else -> R.string.preview_mets_basic
                    },
                    sport.mets.toString()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LookupField(
                value = sportText,
                label = stringResource(R.string.preview_sport_input),
                known = knownSport != null,
                loading = lookup.loadingSport,
                enabled = typedSport.isNotEmpty() && !lookup.loading,
                error = lookup.sportError,
                onChange = { sportText = it.take(PreviewLookup.MAX_NAME) },
                onSubmit = { if (knownSport != null) useSport(knownSport) else onLookupSport(typedSport, ::useSport) }
            )
        } else {
            Text(
                stringResource(R.string.preview_need_weight),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PreviewSlider(
            label = stringResource(R.string.preview_food),
            value = if (extra.foodKcal == 0) "0" else stringResource(R.string.preview_food_value, extra.foodKcal),
            position = food, max = 1500, unit = FOOD_UNIT, onChange = { food = it }
        )
        LookupField(
            value = foodText,
            label = stringResource(R.string.preview_food_input),
            known = knownFood != null,
            loading = lookup.loadingFood,
            enabled = foodText.isNotBlank() && !lookup.loading,
            error = lookup.foodError,
            onChange = { foodText = it.take(PreviewLookup.MAX_NAME) },
            onSubmit = { if (knownFood != null) useFood(knownFood) else onLookupFood(foodText.trim(), ::useFood) }
        )
        if (menu.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                menu.forEach { item ->
                    val on = item.name in pickedFoods
                    FilterChip(
                        selected = on,
                        onClick = { pickedFoods = if (on) pickedFoods - item.name else pickedFoods + item.name },
                        label = { Text(stringResource(R.string.preview_menu, item.name, item.kcal)) }
                    )
                }
            }
        }
    }
}

/**
 * 직접 적는 칸. 이미 아는 이름이면 바로 넣고, 처음 보는 이름이면 AI에 묻는 단추가 된다.
 * 단추 글자를 갈라 두는 이유: AI 질문 횟수가 줄어드는 순간을 누르기 전에 알 수 있어야 한다.
 */
@Composable
private fun LookupField(
    value: String,
    label: String,
    known: Boolean,
    loading: Boolean,
    enabled: Boolean,
    error: String?,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun submit() {
        if (!enabled) return
        keyboard?.hide()
        focus.clearFocus()
        onSubmit()
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                placeholder = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                singleLine = true,
                shape = RoundedCornerShape(DnDimens.RadiusChip),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = { submit() }, enabled = enabled, modifier = Modifier.height(48.dp)) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(if (known) R.string.preview_use else R.string.preview_ask))
                }
            }
        }
        Text(
            text = error ?: stringResource(R.string.preview_ask_note),
            style = MaterialTheme.typography.bodySmall,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 지금 기록에 더해 볼 양을 얹은 저울 목록. 걸음·운동은 이미 있는 것에 합친다 */
internal fun previewItems(detail: AnalysisDetail, foodKcal: Int, result: NetPreview.Result): List<ScaleItem> {
    val base = scaleItemsOf(detail).associate { it.kind to it.kcal }.toMutableMap()
    fun add(kind: ScaleKind, kcal: Int) {
        if (kcal > 0) base[kind] = (base[kind] ?: 0) + kcal
    }
    add(ScaleKind.EXTRA_FOOD, foodKcal)
    add(ScaleKind.STEPS, result.stepKcal)
    add(ScaleKind.WORKOUT, result.workoutKcal)
    return base.entries.sortedBy { it.key.ordinal }.map { ScaleItem(it.key, it.value) }
}

@Composable
private fun PreviewSlider(label: String, value: String, position: Int, max: Int, unit: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge.tabular())
        }
        // 눈금 점이 촘촘해 지저분해져서 steps 대신 값을 직접 단위에 맞춘다
        Slider(
            value = position.toFloat(),
            onValueChange = { onChange((it / unit).roundToInt() * unit) },
            valueRange = 0f..max.toFloat()
        )
    }
}
