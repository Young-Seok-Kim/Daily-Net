package com.youngs.dailynet.ui.view

import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.ui.viewmodel.AiActions
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.FavoriteRank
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
    lookup: AiActions.PreviewLookupState,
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
    // 적어서 넣은 항목. 줄을 그 자리로 밀어 보여준다
    var addedSport by remember { mutableStateOf<String?>(null) }
    var addedFood by remember { mutableStateOf<String?>(null) }

    // 자주 먹는 것 전부에서 이름을 찾되, 단추로는 앞의 몇 개와 직접 고른 것만 보인다
    val known = remember(foods, lookup.foods) {
        // 저장소는 순서 없이, 숨긴 것까지 준다. 많이 먹은 순으로 세우고 숨긴 것은 뺀다
        (lookup.foods + FavoriteRank.rankOverall(foods, "").mapNotNull { item ->
            (item.myKcal ?: item.averageKcal)?.takeIf { it > 0 }?.let { PreviewFood(item.text, it) }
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

    val typedSport = NetPreview.sportName(sportText)
    // 적는 동안은 찾은 것만 보여준다. 키보드 위 좁은 자리에 저울과 다른 칸까지 있으면 찾은 것이 가려진다
    val searchingFood = foodText.isNotBlank()
    val searchingSport = !searchingFood && sportText.isNotBlank()
    val searching = searchingFood || searchingSport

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
        pinned = if (searching) null else ({
            NetScale(
                frame = { ScaleFrame(items, items.map { 1f }, angle, result.intake, result.burned) },
                modifier = Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally)
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                NetStatement(
                    net = result.net, onField = false,
                    numberSize = 38.sp, modifier = Modifier.weight(1f)
                )
                if (!extra.isEmpty) {
                    Text(
                        stringResource(R.string.preview_delta, before, result.net - before),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        })
    ) {
        if (!searching) {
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
                Text(stringResource(R.string.preview_often), style = MaterialTheme.typography.titleSmall)
                ChipRow(
                    names = menu.map { it.name },
                    focus = addedFood,
                    selected = { it in pickedFoods },
                    onClick = { name ->
                        pickedFoods = if (name in pickedFoods) pickedFoods - name else pickedFoods + name
                    }
                )
            }
        }
        if (!searchingSport) {
            SearchField(
                value = foodText,
                label = stringResource(R.string.preview_food_input),
                error = lookup.foodError,
                onChange = { foodText = it.take(PreviewLookup.MAX_NAME) }
            )
        }
        if (searchingFood) {
            SearchResults(
                title = stringResource(R.string.preview_found_food),
                found = PreviewLookup.findFoods(known, foodText).map { item ->
                    FoundItem(item.name, "${formatKcal(item.kcal)} kcal", ScaleEmoji.food(item.name) ?: "🍽️") { useFood(item) }
                },
                // 같은 것이 있으면 다시 물을 이유가 없다
                ask = foodText.trim().takeIf { PreviewLookup.sameFood(known, foodText) == null },
                loading = lookup.loading,
                onAsk = { onLookupFood(foodText.trim(), ::useFood) }
            )
        }

        if (weight > 0f) {
            if (!searching) {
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
                    names = sports.map { it.name },
                    focus = addedSport,
                    selected = { it == sport.name },
                    onClick = { sportName = it }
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
            }
            if (!searchingFood) {
                SearchField(
                    value = sportText,
                    label = stringResource(R.string.preview_sport_input),
                    error = lookup.sportError,
                    onChange = { sportText = it.take(PreviewLookup.MAX_NAME) }
                )
            }
            if (searchingSport) {
                SearchResults(
                    title = stringResource(R.string.preview_found_sport),
                    found = PreviewLookup.findSports(sports, typedSport).map { item ->
                        FoundItem(item.name, "${item.mets} METs", ScaleEmoji.sport(item.name) ?: "💪") { useSport(item) }
                    },
                    ask = typedSport.takeIf { it.isNotEmpty() && PreviewLookup.sameSport(sports, it) == null },
                    loading = lookup.loading,
                    onAsk = { onLookupSport(typedSport, ::useSport) }
                )
            }
        } else if (!searching) {
            Text(
                stringResource(R.string.preview_need_weight),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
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

/** 직접 적는 칸. 적기 시작하면 아래에 [SearchResults]가 뜬다. 여기서는 아무것도 묻거나 넣지 않는다 */
@Composable
private fun SearchField(value: String, label: String, error: String?, onChange: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(label, style = MaterialTheme.typography.bodyMedium) },
            singleLine = true,
            shape = RoundedCornerShape(DnDimens.RadiusChip),
            trailingIcon = if (value.isEmpty()) null else ({
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.preview_clear))
                }
            }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null || value.isEmpty()) {
            Text(
                text = error ?: stringResource(R.string.preview_ask_note),
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private class FoundItem(val name: String, val detail: String, val emoji: String, val onPick: () -> Unit)

/**
 * 적은 글자로 찾은 것. 전에 나온 것을 먼저 보이고 AI에 묻는 줄은 맨 끝에 둔다.
 * AI 단추를 칸 옆에 두면 찾은 것을 보기 전에 그것부터 누르게 된다.
 * @param ask AI에 물을 이름. null이면 묻는 줄을 두지 않는다
 */
@Composable
private fun SearchResults(title: String, found: List<FoundItem>, ask: String?, loading: Boolean, onAsk: () -> Unit) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun closing(action: () -> Unit): () -> Unit = {
        keyboard?.hide()
        focus.clearFocus()
        action()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (found.isNotEmpty()) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            found.forEach { item ->
                ResultRow(item.emoji, item.name, item.detail, filled = true, enabled = !loading, onClick = closing(item.onPick)) {
                    Text(
                        stringResource(R.string.preview_use),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        if (ask != null) {
            ResultRow(
                "✨", stringResource(R.string.preview_similar_ask, ask), stringResource(R.string.preview_similar_ask_note),
                filled = false, enabled = !loading, onClick = closing(onAsk)
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun ResultRow(
    emoji: String,
    name: String,
    detail: String,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(DnDimens.RadiusTile),
        color = if (filled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = if (filled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            trailing()
        }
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
