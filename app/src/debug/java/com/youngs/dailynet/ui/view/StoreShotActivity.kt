package com.youngs.dailynet.ui.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.model.*
import com.youngs.dailynet.ui.theme.DailyNetTheme
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.Ink
import com.youngs.dailynet.util.FavoriteRank

/**
 * 스토어 스크린샷용 화면. 디버그 빌드에만 들어간다.
 * 실제 앱의 화면 부품에 지어낸 기록을 넣어 그린다. 로그인도 개인 기록도 필요 없다.
 *
 * adb shell am start -n com.youngs.dailynet/.ui.view.StoreShotActivity -e shot home
 * (home / over / report / month / input / empty / weight / ai / inbody)
 */
class StoreShotActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val shot = intent.getStringExtra("shot") ?: "home"
        setContent {
            DailyNetTheme {
                when (shot) {
                    "over" -> HomeShot(listOf(overDay) + homeRecords, -7879)
                    "report" -> ReportShot()
                    "month" -> MonthShot()
                    "input" -> InputShot(filled = true)
                    "empty" -> InputShot(filled = false)
                    "weight" -> WeightShot()
                    "ai" -> AiShot()
                    "inbody" -> InbodyShot()
                    else -> HomeShot(homeRecords, -8339)
                }
            }
        }
    }
}

private fun day(date: String, net: Int, exercise: Boolean = false, weight: Float = 0f) =
    DailyRecordModel(date = date, netCalories = net, hasExercise = exercise, weight = weight, finalized = true)

private val homeRecords = listOf(
    day("2026-08-03", -333, true).copy(
        breakfastKcal = 320, lunchKcal = 660, dinnerKcal = 560, bmr = 1513, exerciseKcal = 360
    ),
    day("2026-08-02", -735, true), day("2026-08-01", -310), day("2026-07-31", -167),
    day("2026-07-30", -380, true), day("2026-07-29", -416, true), day("2026-07-28", -480, true),
    day("2026-07-27", -360, true), day("2026-07-26", -522), day("2026-07-25", -20)
)
private val overDay = day("2026-08-04", 460).copy(
    breakfastKcal = 420, lunchKcal = 850, dinnerKcal = 1150, bmr = 1513, exerciseKcal = 447
)

private val julyNet = intArrayOf(
    -560, -190, 130, 80, -60, -40, -225, -700, -380, -120, 160, -300, -90, -30, -680, -480,
    -280, -80, -20, -570, -845, -200, -40, 190, -20, -522, -360, -480, -416, -380, -167
)
private val julyWeight = mapOf(
    1 to 70.9f, 3 to 71.1f, 5 to 70.8f, 7 to 71.2f, 9 to 70.6f, 11 to 70.9f, 13 to 70.4f, 15 to 70.5f,
    17 to 70.2f, 19 to 70.3f, 21 to 70.0f, 23 to 70.2f, 25 to 70.1f, 27 to 70.3f, 29 to 70.0f, 31 to 69.9f
)
private val july = julyNet.mapIndexed { i, v ->
    day("2026-07-%02d".format(i + 1), v, exercise = i % 6 != 3, weight = julyWeight[i + 1] ?: 0f)
}.reversed()

private val detail = AnalysisDetail(
    bmr = 1513,
    recommended = RecommendedIntake(calories = 1580, carb = 190, protein = 112, fat = 44),
    calories = MealCalories(breakfast = 210, lunch = 650, dinner = 400, snack = 15, exercise = 497),
    macros = MacroSet(115f, 48.5f, 52f),
    totals = CalorieTotals(intake = 1275, burned = 2010, net = -735),
    meals = MealItems(
        breakfast = listOf(AnalysisItem("그릭요거트", 150, amount = "150g"), AnalysisItem("블루베리", 60, amount = "50g")),
        lunch = listOf(AnalysisItem("비빔밥", 650, amount = "550g")),
        dinner = listOf(AnalysisItem("두부김치", 250, amount = "300g"), AnalysisItem("국", 150, amount = "1그릇 300ml")),
        snack = listOf(AnalysisItem("아메리카노", 15, amount = "300ml"))
    ),
    exercises = listOf(
        AnalysisItem("달리기", 260, minutes = 30, mets = 7.5f), AnalysisItem("걸음 8,412보", 237)
    ),
    mealMacros = MealMacros(
        MacroSet(15f, 14f, 8f), MacroSet(85f, 18f, 24f), MacroSet(12f, 16f, 20f), MacroSet(3f, 0.5f, 0f), present = true
    ),
    descriptions = MealTexts(
        breakfast = "단백질과 항산화 영양소가 고른 가벼운 식단입니다.",
        lunch = "탄수화물 비중이 높으니 저녁에 단백질을 더 채워보세요.",
        dinner = "식물성 단백질 위주로 구성돼 저녁 식사로 무난합니다."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun fieldBar(net: Int) = TopAppBarDefaults.topAppBarColors(
    containerColor = DnTheme.net.field(net),
    titleContentColor = DnTheme.net.onField,
    navigationIconContentColor = DnTheme.net.onField,
    actionIconContentColor = DnTheme.net.onField
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeShot(records: List<DailyRecordModel>, total: Int) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(fullDayText(records.first().date), style = MaterialTheme.typography.titleLarge) },
                colors = fieldBar(records.first().netCalories),
                actions = {
                    RoundIconButton(onClick = {}) { Icon(Icons.Default.AccountCircle, null) }
                    Spacer(Modifier.width(8.dp))
                    RoundIconButton(onClick = {}) { Icon(painterResource(R.drawable.ic_settings_gear), null) }
                    Spacer(Modifier.width(8.dp))
                }
            )
        },
        bottomBar = {
            HomeBottomBar(onRecord = {}) {
                Surface(
                    shape = RoundedCornerShape(DnDimens.RadiusTile), color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary), modifier = Modifier.size(56.dp)
                ) { Box(contentAlignment = Alignment.Center) { Text("AI", style = MaterialTheme.typography.titleMedium) } }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            TodayScaleField(records.first())
            TotalSentence(total, if (total == -8339) 34 else 35)
            LedgerAxisLabels()
            records.forEach {
                DailyRecordHistoryItem(
                    it, ledgerScale(records), {}, {}, dayColor = weekdayColor(it.date, emptySet(), DnTheme.net)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportShot() {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(fullDayText("2026-08-02"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton({}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            AnalysisReport(detail, edited = false, editable = false, onEditItem = {}, onPreview = {})
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthShot() {
    val summary = buildPeriodSummary(july, 70f)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(getMonthHeaderText("2026-07-01"), style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { IconButton({}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    IconButton({}) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null) }
                    IconButton({}) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                },
                colors = fieldBar(summary.netTotal)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            MonthHeadlineCard(summary, july.count { it.netCalories > 0 }, fullBleed = true)
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MonthCalendar("2026-07", july, {})
                MonthWeightCard(july)
                HighlightCard(july, summary, {})
            }
        }
    }
}

/** 뒤로가기만 있는 상단 바 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlainScreen(title: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = title,
                navigationIcon = { IconButton({}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), content = content)
    }
}

/** 정산 입력. DailyRecordScreen 과 같은 부품을 쓴다. 비운 모습은 "empty" */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun InputShot(filled: Boolean) {
    @Composable
    fun section(title: Int, hint: Int, text: String, vararg chips: String, photo: Boolean = true) {
        var value by remember { mutableStateOf(if (filled) text else "") }
        InputSection(
            title = stringResource(title), value = value, onValueChange = { value = it },
            hint = stringResource(hint), enabled = true,
            action = { if (photo) MealPhotoButton(busy = false, onClick = {}) }
        ) { focused ->
            val items = chips.map { FavoriteItemEntity(kind = FavoriteItemEntity.KIND_MEAL, text = it) }
            if (chips.isNotEmpty()) FavoriteChipRow(
                field = "", items = if (focused) FavoriteRank.matching(items, value) else items,
                onChip = { value = FavoriteRank.complete(value, it.text) }, onMore = {}, onBand = focused
            )
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(fullDayText("2026-08-03"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton({}) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            RecordBottomBar(visible = !WindowInsets.isImeVisible, onAnalyze = {}, showAnalyze = true, enabled = true, strong = true, side = {
                Surface(
                    shape = RoundedCornerShape(DnDimens.RadiusTile), color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary), modifier = Modifier.size(56.dp)
                ) { Box(contentAlignment = Alignment.Center) { Text("AI", style = MaterialTheme.typography.titleMedium) } }
            }) { Text(stringResource(R.string.analyze_today), style = MaterialTheme.typography.titleMedium) }
        }
    ) { padding ->
        var steps by remember { mutableStateOf(if (filled) "8412" else "") }
        var weight by remember { mutableStateOf(if (filled) "69.9" else "") }
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState())) {
            BodyNumbersRow(weight, { weight = it }, "70.1", steps, { steps = it }, {}, enabled = true)
            section(R.string.category_breakfast, R.string.category_breakfast_hint, "그릭요거트, 블루베리", "바나나 1개", "우유 200ml")
            section(R.string.category_lunch, R.string.category_lunch_hint, "비빔밥", "샐러드", "된장국", "김밥 1줄")
            section(R.string.category_dinner, R.string.category_dinner_hint, "두부김치, 국 1그릇", "두부", "닭가슴살 100g")
            section(R.string.category_snack, R.string.category_snack_hint, "아메리카노", "아몬드")
            section(R.string.category_exercise, R.string.category_exercise_hint, "달리기 30분", "걷기 30분", photo = false)
            section(R.string.category_remark, R.string.category_remark_hint, "", photo = false)
        }
    }
}

@Composable
private fun WeightShot() = PlainScreen(title = { Text(stringResource(R.string.weight_trend_title)) }) {
    val shown = july.filter { it.weight > 0f }
    Spacer(Modifier.height(8.dp))
    WeightSummaryCard(shown)
    Spacer(Modifier.height(12.dp))
    SelectedPointBar(shown.first()) {}
    Spacer(Modifier.height(8.dp))
    WeightLineChart(
        shown = shown, scrollState = rememberLazyListState(), focusDate = shown.first().date,
        selectedDate = shown.first().date, onDayClick = {}, modifier = Modifier.fillMaxWidth().weight(1f)
    )
    Text(
        stringResource(R.string.weight_trend_hint), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp)
    )
}

/** AI 시트. 대화 내용은 월 정산(MonthShot)의 숫자와 맞춘다 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiShot() = Box(Modifier.fillMaxSize()) {
    MonthShot()
    Box(Modifier.fillMaxSize().background(Ink.copy(alpha = 0.32f)))
    Surface(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.9f),
        shape = RoundedCornerShape(topStart = DnDimens.RadiusHero, topEnd = DnDimens.RadiusHero),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
            Row {
                Text(
                    stringResource(R.string.ai_ask_title), style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton({}) { Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.ai_ask_suggested), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiAskQuestions.forScreen(AiScreenTypes.MONTH_REPORT).forEach {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            stringResource(it), style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Bubble("이번 달 총평 해줘", true)
                Bubble("7월은 31일을 모두 기록했고 26일 운동했어요. 한 달 동안 7,675 kcal를 더 썼고, 체중도 1.0 kg 줄었습니다.", false)
                Bubble("어느 주가 제일 안 좋았어?", true)
                Bubble(
                    "첫 주(7/1~7/5)예요. 600 kcal를 더 쓰는 데 그쳤고, 금요일과 토요일은 더 먹은 날이었어요.\n" +
                        "마지막 주는 1,803 kcal를 더 써서 흐름이 좋습니다. 다음 달도 이대로 이어가 보세요.",
                    false, stringResource(R.string.ai_ask_goto_weight_trend)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = "", onValueChange = {}, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.ai_ask_placeholder), style = MaterialTheme.typography.bodyMedium) }
                )
                Spacer(Modifier.width(8.dp))
                SendButton(enabled = false) {}
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean, goto: String? = null) = MessageBubble(
    message = AiAskMessage(text, fromUser = mine), canRetry = false, onRetry = {}, gotoLabel = goto, onGoto = {}
)

@Composable
private fun InbodyShot() = PlainScreen(title = { Text("2026-08-02") }) {
    Text(stringResource(R.string.inbody_analysis_title), style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(10.dp))
    InbodyAnalysisReport(
        detail = InbodyAnalysisDetail(
            summary = "체지방률은 표준보다 조금 높고 골격근은 표준 안에 있어요. 지금처럼 천천히 줄이면서 근육을 지키면 좋겠습니다.",
            bodyFat = "표준보다 1.4%p 높아요. 저녁 간식을 줄이는 것부터 시작해 보세요.",
            muscle = "표준 범위 안이에요. 줄이는 동안에도 단백질을 챙기면 유지할 수 있습니다.",
            bmr = "공식으로 추정한 값보다 조금 낮아요. 근력 운동을 꾸준히 하면 도움이 됩니다.",
            actions = listOf(
                "근력 운동을 주 2회 이상 넣어 보세요.", "단백질은 끼니마다 30g씩 나눠 드세요.",
                "다음 측정은 4주 뒤 같은 시간에 해 보세요."
            ),
            metrics = InbodyMetrics(
                bmi = 23.1f, fatLevel = InbodyMetrics.LEVEL_HIGH, fatStandard = "10~20%", smmRatio = 44.3f,
                muscleLevel = InbodyMetrics.LEVEL_STANDARD, muscleStandard = "42~48%", formulaBmr = 1540, bmrDiff = -27,
                visceralLevel = InbodyMetrics.LEVEL_STANDARD, proteinTarget = 112
            )
        ),
        data = InbodyData(
            bmr = 1513, skeletalMuscle = 31.0f, bodyFat = 15.0f, bodyFatPercent = 21.4f, weight = 69.9f,
            visceralFatLevel = 6
        )
    )
}
