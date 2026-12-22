package com.youngs.dailynet.ui.view

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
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
import com.youngs.dailynet.util.ScaleEmoji
import kotlin.math.roundToInt

private const val STEP_UNIT = 500
private const val MINUTE_UNIT = 5
private const val FOOD_UNIT = 50
/** 적지 않았을 때 보여줄 자주 먹는 메뉴 수. 나머지는 이름을 적으면 나온다 */
private const val MENU_COUNT = 12
private const val MAX_MINUTES = 180

/**
 * 기록에 없어도 고를 수 있는 기본 종목과 표준 강도(METs). 걷기는 걸음 수 칸이 맡으므로 넣지 않는다.
 * 값은 서버가 상식 범위로 보는 구간(functions/exerciseCheck.js BANDS) 안에 있어야 한다.
 */
private val BASIC_SPORTS = listOf(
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
    // 비슷한 것이 있어 고르는 창을 띄운 칸
    var choosing by remember { mutableStateOf<Choosing?>(null) }
    // 적어서 넣은 항목. 줄을 그 자리로 밀어 보여준다
    var addedSport by remember { mutableStateOf<String?>(null) }
    var addedFood by remember { mutableStateOf<String?>(null) }

    // 자주 먹는 것 전부에서 이름을 찾되, 단추로는 앞의 몇 개와 직접 고른 것만 보인다
    val known = remember(foods, lookup.foods) {
        (lookup.foods + foods.mapNotNull { item ->
            item.averageKcal?.takeIf { it > 0 }?.let { PreviewFood(item.text, it) }
        }).distinctBy { it.name }
    }
    // 앞에 안 나오는 것을 찾아 골랐으면 줄 끝에 묻히지 않게 앞으로 뺀다
    val shown = lookup.foods.size + MENU_COUNT
    val menu = known.drop(shown).filter { it.name in pickedFoods } + known.take(shown)
    val menuKcal = menu.filter { it.name in pickedFoods }.sumOf { it.kcal }
    val basics = BASIC_SPORTS.map { (name, mets) -> NetPreview.Sport(stringResource(name), mets) }
    val sports = remember(pastSports, basics, lookup.sports) {
        (lookup.sports + NetPreview.sportChoices(pastSports, basics)).distinctBy { it.name }
    }
    val sport = sports.firstOrNull { it.name == sportName } ?: sports.first()
    val extra = NetPreview.Extra(steps, sport.mets, minutes, food + menuKcal)
    val result = NetPreview.apply(detail, weight, extra)
    val before = detail.totals.net

    val foodEmoji = menu.filter { it.name in pickedFoods }.sortedByDescending { it.kcal }
        .firstNotNullOfOrNull { ScaleEmoji.food(it.name) }
    val sportEmoji = ScaleEmoji.sport(sport.name)
    val items = remember(detail, result, extra, foodEmoji, sportEmoji) {
        previewItems(detail, extra.foodKcal, result, foodEmoji, sportEmoji)
    }
    val angle by animateFloatAsState(
        targetValue = NetScaleStory.angleFor(result.net),
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow),
        label = "previewAngle"
    )

    fun useSport(choice: NetPreview.Sport) {
        sportName = choice.name
        addedSport = choice.name
        // 적은 시간이 있으면 그 시간으로, 없으면 바로 차이가 보이게 30분으로 맞춘다
        val written = PreviewLookup.minutesOf(sportText)
        if (written > 0) minutes = written.coerceAtMost(MAX_MINUTES) else if (minutes == 0) minutes = 30
        sportText = ""
    }

    fun useFood(choice: PreviewFood) {
        if (choice.name !in pickedFoods) pickedFoods = pickedFoods + choice.name
        addedFood = choice.name
        foodText = ""
    }

    // 적은 이름이 이미 아는 것이면 AI를 부르지 않는다
    val typedSport = NetPreview.sportName(sportText)
    val knownSport = PreviewLookup.sameSport(sports, typedSport)
    val knownFood = PreviewLookup.sameFood(known, foodText)

    when (choosing) {
        Choosing.FOOD -> SimilarSheet(
            typed = foodText.trim(),
            choices = PreviewLookup.similarFoods(known, foodText).map { item ->
                SimilarChoice(item.name, "${formatKcal(item.kcal)} kcal", ScaleEmoji.food(item.name) ?: "🍽️") { useFood(item) }
            },
            onAsk = { onLookupFood(foodText.trim(), ::useFood) },
            onDismiss = { choosing = null }
        )
        Choosing.SPORT -> SimilarSheet(
            typed = typedSport,
            choices = PreviewLookup.similarSports(sports, typedSport).map { item ->
                SimilarChoice(item.name, "${item.mets} METs", ScaleEmoji.sport(item.name) ?: "💪") { useSport(item) }
            },
            onAsk = { onLookupSport(typedSport, ::useSport) },
            onDismiss = { choosing = null }
        )
        null -> Unit
    }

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

        PreviewSlider(
            label = stringResource(R.string.preview_food),
            value = if (extra.foodKcal == 0) "0 kcal" else stringResource(R.string.preview_food_value, extra.foodKcal),
            position = food, max = 1500, unit = FOOD_UNIT, onChange = { food = it }
        )
        if (menu.isNotEmpty()) {
            ChipRow(
                names = (PreviewLookup.matching(known, foodText) { it.name } ?: menu).map { it.name },
                focus = addedFood,
                selected = { it in pickedFoods },
                onClick = { name ->
                    if (foodText.isNotBlank()) known.firstOrNull { it.name == name }?.let(::useFood)
                    else pickedFoods = if (name in pickedFoods) pickedFoods - name else pickedFoods + name
                }
            )
        }
        LookupField(
            value = foodText,
            label = stringResource(R.string.preview_food_input),
            known = knownFood != null,
            loading = lookup.loadingFood,
            enabled = foodText.isNotBlank() && !lookup.loading,
            error = lookup.foodError,
            onChange = { foodText = it.take(PreviewLookup.MAX_NAME) },
            onSubmit = {
                when {
                    knownFood != null -> useFood(knownFood)
                    PreviewLookup.similarFoods(known, foodText).isNotEmpty() -> choosing = Choosing.FOOD
                    else -> onLookupFood(foodText.trim(), ::useFood)
                }
            }
        )

        if (weight > 0f) {
            PreviewSlider(
                label = stringResource(R.string.preview_steps),
                value = if (steps == 0) "0 kcal" else stringResource(R.string.preview_steps_value, steps, result.stepKcal),
                position = steps, max = 15000, unit = STEP_UNIT, onChange = { steps = it }
            )
            PreviewSlider(
                label = stringResource(R.string.preview_minutes),
                value = if (minutes == 0) "0 kcal" else stringResource(R.string.preview_minutes_value, minutes, result.workoutKcal),
                position = minutes, max = MAX_MINUTES, unit = MINUTE_UNIT, onChange = { minutes = it }
            )
            ChipRow(
                names = (PreviewLookup.matching(sports, typedSport) { it.name } ?: sports).map { it.name },
                focus = addedSport,
                selected = { it == sport.name },
                onClick = { name ->
                    if (sportText.isNotBlank()) sports.firstOrNull { it.name == name }?.let(::useSport)
                    else sportName = name
                }
            )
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
                onSubmit = {
                    when {
                        knownSport != null -> useSport(knownSport)
                        PreviewLookup.similarSports(sports, typedSport).isNotEmpty() -> choosing = Choosing.SPORT
                        else -> onLookupSport(typedSport, ::useSport)
                    }
                }
            )
        } else {
            Text(
                stringResource(R.string.preview_need_weight),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private enum class Choosing { FOOD, SPORT }

private class SimilarChoice(val name: String, val detail: String, val emoji: String, val onPick: () -> Unit)

/** 적은 것과 비슷한 이전 항목을 고르는 창. 맞는 게 없으면 적은 대로 AI에 묻는다 */
@Composable
private fun SimilarSheet(typed: String, choices: List<SimilarChoice>, onAsk: () -> Unit, onDismiss: () -> Unit) {
    fun action(name: String, detail: String, emoji: String, onPick: () -> Unit) = DnSheetAction(
        title = name,
        subtitle = detail,
        leading = { Text(emoji, style = MaterialTheme.typography.titleMedium) },
        onClick = {
            onDismiss()
            onPick()
        }
    )
    DnActionSheet(
        title = stringResource(R.string.preview_similar_title),
        subtitle = stringResource(R.string.preview_similar_note),
        onDismiss = onDismiss,
        actions = choices.map { action(it.name, it.detail, it.emoji, it.onPick) } +
            action(
                stringResource(R.string.preview_similar_ask, typed),
                stringResource(R.string.preview_similar_ask_note), "✨", onAsk
            )
    )
}

/**
 * 옆으로 넘기는 한 줄 단추. 항목이 늘어도 아래 칸이 밀려나지 않는다.
 * @param focus 방금 넣은 항목. 줄 밖에 있으면 보이는 자리로 민다
 */
@Composable
private fun ChipRow(names: List<String>, focus: String?, selected: (String) -> Boolean, onClick: (String) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(focus, names) {
        val index = names.indexOf(focus)
        if (index >= 0) state.animateScrollToItem(index)
    }
    LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        items(names, key = { it }) { name ->
            FilterChip(selected = selected(name), onClick = { onClick(name) }, label = { Text(name) })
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
internal fun previewItems(
    detail: AnalysisDetail,
    foodKcal: Int,
    result: NetPreview.Result,
    foodEmoji: String? = null,
    sportEmoji: String? = null
): List<ScaleItem> {
    val base = scaleItemsOf(detail).associateBy { it.kind }.toMutableMap()
    // 방금 고른 것의 그림을 앞세워 무엇을 더했는지 보이게 한다
    fun add(kind: ScaleKind, kcal: Int, emoji: String? = null) {
        if (kcal > 0) base[kind] = ScaleItem(kind, (base[kind]?.kcal ?: 0) + kcal, emoji ?: base[kind]?.emoji)
    }
    add(ScaleKind.EXTRA_FOOD, foodKcal, foodEmoji)
    add(ScaleKind.STEPS, result.stepKcal)
    add(ScaleKind.WORKOUT, result.workoutKcal, sportEmoji)
    return base.values.sortedBy { it.kind.ordinal }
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
