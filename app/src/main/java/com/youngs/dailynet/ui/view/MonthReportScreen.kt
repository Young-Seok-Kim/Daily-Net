package com.youngs.dailynet.ui.view

import kotlin.math.sqrt
import java.time.format.TextStyle
import java.time.LocalDate
import java.time.DayOfWeek
import com.youngs.dailynet.ui.theme.number
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.RectangleShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.tabular
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.material3.FilledTonalButton
import com.youngs.dailynet.data.model.AiScreenTypes
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/**
 * 체중 차트 치수. 눈금 숫자를 막대와 같은 높이에 맞춰야 해서
 * 캔버스와 라벨이 같은 값을 봐야 한다. 한쪽만 고치면 숫자가 선에서 어긋난다.
 */
private val CHART_HEIGHT = 160.dp

/** 눈금선 바깥 여유. 눈금을 넘는 날은 선 위로 삐져나와 "이 정도 넘었다"가 보인다. */
private val CHART_OVERSHOOT = 18.dp

/**
 * 왼쪽 눈금 숫자 자리.
 *
 * 이만큼이 막대에서 빠진다. 하루 칸이 31개라 한 칸이 8dp 남짓으로 줄어드는데,
 * 크기를 못 읽는 막대는 있으나 마나라 눈금 쪽을 택했다.
 */
private val AXIS_LABEL_WIDTH = 44.dp

/**
 * 한 달 정산을 한 화면에 펼쳐 보는 화면.
 *
 * 목록의 월 구분선을 펼친 뒤 [MonthSummaryPanel] 하단 줄을 눌러 들어온다.
 * 인라인 패널과 역할을 나눠 갖는다.
 * - 패널: 스크롤하다 흘깃 보는 핵심 숫자 몇 개
 * - 이 화면: 목록 사이에 낀 패널이 구조적으로 담을 수 없는 것 (그래프, 주차 비교, 하이라이트)
 *
 * 좌우로 넘기면(또는 상단 화살표) 이전·다음 달로 간다. 목록으로 돌아가 다른 달 구분선을
 * 찾아 들어오는 것보다 지난달과 견주기가 훨씬 빠르다. 넘길 수 있는 범위는
 * [monthRangeOf] 참고. 기록이 없는 달은 비어 있다고만 보여준다.
 *
 * @param yearMonth 처음 열 달. "yyyy-MM"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthReportScreen(
    mainViewModel: MainViewModel,
    yearMonth: String,
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val allRecords by mainViewModel.visibleRecords.collectAsState()
    val userProfile by mainViewModel.userProfile.collectAsState()

    // 넘길 수 있는 달 목록 (오름차순). 기록이 바뀌어 달이 늘면 아래 key()로 페이저를 다시 만든다.
    val months = remember(allRecords, yearMonth) { monthRangeOf(allRecords, yearMonth) }

    // 목록에서 새로 들어온 것인지, 상세에 갔다 돌아온 것인지.
    //
    // 돌아온 것이면 들어올 때의 달이 아니라 **넘겨서 보던 달**과 그 스크롤 위치를 되살려야 한다.
    // 9월에서 열어 8월로 넘긴 뒤 어떤 날을 눌러 상세에 갔다 오면 8월이 그대로 있어야지,
    // 9월로 튕기면 다시 넘겨야 한다.
    // 새로 들어온 것이면(다른 달 구분선에서 열었으면) 그 달을 맨 위부터 보여준다.
    val freshEntry = mainViewModel.monthReportEntryMonth != yearMonth
    if (freshEntry) {
        mainViewModel.monthReportEntryMonth = yearMonth
        mainViewModel.monthReportShownMonth = yearMonth
        mainViewModel.monthReportScrollStates.clear()
    }
    val shownMonth = mainViewModel.monthReportShownMonth ?: yearMonth

    BackHandler(enabled = true) { onBack() }

    // 달 목록이 바뀌면(기록 로딩·새 달 생김) 페이지 번호가 다른 달을 가리키게 되므로
    // 페이저를 통째로 다시 만들어 보던 달의 새 번호에서 시작한다.
    // 드문 일이라 다시 만드는 비용은 신경 쓰지 않는다. 스크롤 위치는 ViewModel에 있어 살아남는다.
    key(months) {
        val pagerState = rememberPagerState(
            initialPage = months.indexOf(shownMonth).coerceAtLeast(0)
        ) { months.size }
        val scope = rememberCoroutineScope()

        // 넘기기가 끝나 멈춘 달을 기억해 둔다. 제목도 이 값이 아니라 currentPage를 따라
        // 손가락을 따라 바뀌게 둔다 (멈추기 전에 제목이 바뀌어야 어디로 가는지 보인다).
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect { page ->
                months.getOrNull(page)?.let { mainViewModel.monthReportShownMonth = it }
            }
        }

        val currentMonth = months.getOrNull(pagerState.currentPage) ?: shownMonth
        val canGoPrev = pagerState.currentPage > 0
        val canGoNext = pagerState.currentPage < months.lastIndex

        // 보이는 달의 결과 색이 상단 바까지 이어진다. 기록이 없는 달은 결과가 없으니 배경색 그대로
        val shownNet = remember(allRecords, currentMonth) {
            allRecords.filter { it.date.take(7) == currentMonth }.takeIf { it.isNotEmpty() }?.sumOf { it.netCalories }
        }
        val barColor = shownNet?.let { DnTheme.net.field(it) } ?: MaterialTheme.colorScheme.background

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = monthTitleOf(currentMonth),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = barColor,
                        titleContentColor = DnTheme.net.onField,
                        navigationIconContentColor = DnTheme.net.onField,
                        actionIconContentColor = DnTheme.net.onField
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    },
                    actions = {
                        // 손가락으로 넘길 수 있다는 걸 모르는 사용자를 위한 버튼.
                        // 끝 달에서는 흐리게 두어 더 없다는 걸 알린다.
                        IconButton(
                            enabled = canGoPrev,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_month)
                            )
                        }
                        IconButton(
                            enabled = canGoNext,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month)
                            )
                        }
                    }
                )
            },
            // 지금 화면에 보이는 달의 요약을 AI에 넘긴다. 옆 달 페이지는 미리 그려지지만
            // 그쪽 데이터를 보내면 안 되므로 페이지 밖(현재 달을 아는 여기)에서 만든다
            floatingActionButton = {
                val monthRecords = remember(allRecords, currentMonth) {
                    allRecords.filter { it.date.take(7) == currentMonth }
                }
                val fallbackWeight = remember(allRecords, userProfile) {
                    allRecords.firstOrNull { it.weight > 0f }?.weight
                        ?: userProfile?.initialWeight
                        ?: 0f
                }
                val monthSummary = remember(monthRecords, fallbackWeight) {
                    buildPeriodSummary(monthRecords, fallbackWeight)
                }
                AiAskFab(
                    mainViewModel = mainViewModel,
                    screenType = AiScreenTypes.MONTH_REPORT,
                    screenTitle = monthTitleOf(currentMonth),
                    contextData = remember(monthRecords, monthSummary, currentMonth) {
                        AiAskContext.periodSummary(monthSummary, monthRecords, monthTitleOf(currentMonth))
                    }
                )
            }
        ) { padding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                // 옆 달을 미리 그려 두면 넘길 때 빈 화면이 잠깐 비치는 일이 없다
                beyondViewportPageCount = 1
            ) { page ->
                val month = months[page]
                MonthReportPage(
                    mainViewModel = mainViewModel,
                    yearMonth = month,
                    allRecords = allRecords,
                    today = mainViewModel.todayDate,
                    // 달마다 스크롤 위치를 따로 둔다. 옆 달로 갔다 돌아와도 보던 자리가 남는다.
                    scrollState = mainViewModel.monthReportScrollStates.getOrPut(month) { ScrollState(0) },
                    onNavigateToDetail = onNavigateToDetail
                )
            }
        }
    }
}

/**
 * 좌우로 넘길 수 있는 달의 범위. "yyyy-MM" 오름차순, 빈 달도 빠뜨리지 않고 이어진다.
 *
 * 가장 오래된 기록이 있는 달부터 이번 달까지다. 이번 달까지 두는 이유는 기록이 한 건도 없는
 * 달 초에도 "이번 달"로 넘어가 비어 있음을 볼 수 있게 하기 위해서다. 미래 달은 볼 게 없어 뺀다.
 * [yearMonth]는 어느 쪽이든 범위에 꼭 들어가야 한다. 안 그러면 처음 연 달이 페이저에 없다.
 */
internal fun monthRangeOf(records: List<DailyRecordModel>, yearMonth: String): List<String> {
    val recordMonths = records.map { it.date.take(7) }.filter { it.length == 7 }
    val thisMonth = Calendar.getInstance().let {
        String.format(Locale.US, "%04d-%02d", it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1)
    }
    val first = (recordMonths + yearMonth).min()
    val last = (recordMonths + yearMonth + thisMonth).max()

    val result = mutableListOf<String>()
    var cursor = first
    while (cursor <= last && result.size < 600) { // 50년 상한. 날짜가 깨져도 무한히 돌지 않게
        result += cursor
        cursor = nextMonth(cursor)
    }
    return result
}

/** "yyyy-MM"의 다음 달 */
private fun nextMonth(yearMonth: String): String {
    val year = yearMonth.substring(0, 4).toInt()
    val month = yearMonth.substring(5, 7).toInt()
    return if (month == 12) String.format(Locale.US, "%04d-01", year + 1)
    else String.format(Locale.US, "%04d-%02d", year, month + 1)
}

/**
 * 한 달 분량의 본문. 페이저의 한 페이지다.
 *
 * 선택한 날(selectedDate)은 페이지 안에 둔다. 옆 달로 넘어가면 그 달의 선택은 의미가 없다.
 */
@Composable
private fun MonthReportPage(
    mainViewModel: MainViewModel,
    yearMonth: String,
    allRecords: List<DailyRecordModel>,
    today: String,
    scrollState: ScrollState,
    onNavigateToDetail: (String) -> Unit
) {
    val userProfile by mainViewModel.userProfile.collectAsState()

    // date가 고정폭이라 앞 7글자가 곧 그 달이다. (최신순 DESC 유지)
    val records = remember(allRecords, yearMonth) {
        allRecords.filter { it.date.take(7) == yearMonth }
    }
    val summary = remember(records, allRecords, userProfile) {
        val fallbackWeight = allRecords.firstOrNull { it.weight > 0f }?.weight
            ?: userProfile?.initialWeight
            ?: 0f
        buildPeriodSummary(records, fallbackWeight)
    }

    if (records.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.month_report_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // 이번 달이 비어 있으면 바로 기록하러 갈 수 있게 한다. 지난 달은 채울 수 없으니 글만 둔다
                if (today.take(7) == yearMonth) {
                    Spacer(modifier = Modifier.height(16.dp))
                    FilledTonalButton(onClick = { onNavigateToDetail(today) }) {
                        Text(stringResource(R.string.month_report_go_record))
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        MonthHeadlineCard(
            summary = summary, surplusDays = records.count { it.netCalories > 0 }, fullBleed = true
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonthCalendar(yearMonth = yearMonth, records = records, onDayClick = onNavigateToDetail)

            // 목록의 월 패널과 같은 평가(같은 저장 키)다. 여기서 받으면 목록에서도 바로 보인다.
            PeriodEvaluationSection(
                mainViewModel = mainViewModel,
                kind = PeriodKind.MONTH,
                label = yearMonth,
                title = monthTitleOf(yearMonth),
                records = records
            )

            MonthWeightCard(records)

            HighlightCard(records = records, summary = summary, onOpenDay = onNavigateToDetail)

            // 아래 AI 버튼이 마지막 카드를 가리지 않게
            Spacer(modifier = Modifier.height(88.dp))
        }
    }
}

/** 화면 제목 "2026년 8월". 그 달 1일을 만들어 기존 표기 함수를 그대로 쓴다. */
private fun monthTitleOf(yearMonth: String): String = getMonthHeaderText("$yearMonth-01")

/**
 * 맨 위 결과 면: "7,675 kcal 더 썼어요"와 기록·운동·체중을 문장으로.
 * 주·연 정산 상세(PeriodReportScreen)도 같은 면을 쓴다.
 *
 * @param fullBleed 화면 폭을 꽉 채울지. 아니면 모서리가 둥근 카드로 그린다
 */
@Composable
internal fun MonthHeadlineCard(summary: PeriodSummary, surplusDays: Int, fullBleed: Boolean = false) {
    val net = DnTheme.net
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = if (fullBleed) RectangleShape else RoundedCornerShape(DnDimens.RadiusCard),
        color = net.field(summary.netTotal),
        contentColor = net.onField
    ) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = if (fullBleed) 0.dp else 14.dp, bottom = 18.dp)) {
            NetStatement(net = summary.netTotal)
            Text(
                text = stringResource(R.string.month_headline_days, summary.recordDays, summary.exerciseDays),
                style = MaterialTheme.typography.bodyLarge
            )
            if (surplusDays > 0) {
                Text(
                    text = stringResource(R.string.month_headline_surplus, surplusDays),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Text(
                text = stringResource(R.string.week_summary_net_avg, netFullText(summary.netAverage)),
                style = MaterialTheme.typography.bodyLarge,
                color = net.of(summary.netAverage),
                modifier = Modifier.padding(top = 6.dp).netPlate()
            )
        }
    }
}

/** "1.0 kg 줄었어요" */
@Composable
internal fun weightDiffText(diff: Float): String = stringResource(
    if (diff <= 0f) R.string.weight_down else R.string.weight_up,
    String.format(Locale.getDefault(), "%.1f", abs(diff))
)

/** 도형이 가장 클 때의 지름. 그 달에서 차이가 가장 큰 날이 이 크기다 */
private val CALENDAR_DOT = 36.dp

/**
 * 달력이 곧 차트다. 도형의 넓이가 그날 순칼로리 차이에 비례한다.
 * 더 쓴 날은 민트 원, 더 먹은 날은 코랄 네모라 색을 못 가려도 읽힌다.
 *
 * 날짜마다 자리가 있어서 기록하지 않은 날은 짧은 선으로 남는다. 줄 끝은 그 주의 합계이고,
 * **이 달에 속한 날만** 더한다. 그래야 주 합계가 월 합계와 맞아떨어진다.
 */
@Composable
internal fun MonthCalendar(
    yearMonth: String,
    records: List<DailyRecordModel>,
    onDayClick: (String) -> Unit
) {
    val byDay = remember(records) { records.associateBy { it.date } }
    val days = remember(yearMonth, records) { daysToDraw(yearMonth) }
    val weeks = remember(days) { calendarWeeks(days) }
    val largest = remember(records) { records.maxOf { abs(it.netCalories) }.coerceAtLeast(1) }
    val net = DnTheme.net
    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    val locale = Locale.getDefault()

    Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach {
                Text(
                    text = it.getDisplayName(TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.month_calendar_week),
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(56.dp)
            )
        }
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f))
                        return@forEach
                    }
                    val record = byDay[date]
                    val spoken = getDayLabelText(date) + ", " +
                        (record?.let { netFullText(it.netCalories) } ?: stringResource(R.string.month_report_no_record))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(DnDimens.RadiusChip))
                            .clickable(enabled = record != null) { onDayClick(date) }
                            .clearAndSetSemantics { contentDescription = spoken }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(modifier = Modifier.size(CALENDAR_DOT)) {
                            if (record == null) {
                                drawLine(
                                    emptyColor, Offset(size.width / 2 - 5.dp.toPx(), size.height / 2),
                                    Offset(size.width / 2 + 5.dp.toPx(), size.height / 2), 2.dp.toPx()
                                )
                                return@Canvas
                            }
                            val value = record.netCalories
                            // 넓이가 비례해야 하므로 지름은 제곱근. 0에 가까운 날도 점으로는 보이게 한다
                            val side = (size.width * sqrt(abs(value).toFloat() / largest)).coerceAtLeast(5.dp.toPx())
                            if (value <= 0) {
                                drawCircle(net.area(value), side / 2)
                            } else {
                                // 같은 kcal이면 원과 네모의 넓이가 같게 한다
                                val edge = side * CIRCLE_TO_SQUARE
                                drawRoundRect(
                                    net.area(value), Offset((size.width - edge) / 2, (size.height - edge) / 2),
                                    Size(edge, edge), CornerRadius(3.dp.toPx())
                                )
                            }
                        }
                        Text(
                            text = date.takeLast(2).trimStart('0'),
                            style = MaterialTheme.typography.labelLarge.number(),
                            maxLines = 1
                        )
                    }
                }
                val total = week.sumOf { d -> d?.let { byDay[it]?.netCalories } ?: 0 }
                val spokenTotal = stringResource(R.string.month_calendar_week) + " " + netFullText(total)
                Column(
                    modifier = Modifier.width(56.dp).clearAndSetSemantics { contentDescription = spokenTotal },
                    horizontalAlignment = Alignment.End
                ) {
                    if (week.any { it != null && it in byDay }) {
                        Text(
                            text = formatKcal(abs(total)),
                            style = MaterialTheme.typography.titleMedium.number(),
                            color = DnTheme.net.of(total),
                            maxLines = 1
                        )
                        // 대부분 더 쓴 주라 말은 반대일 때만 붙인다
                        if (total > 0) {
                            Text(
                                text = netSideText(total),
                                style = MaterialTheme.typography.labelSmall,
                                color = DnTheme.net.of(total),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 원과 넓이가 같은 정사각형의 한 변 = 지름 × √π/2 */
private const val CIRCLE_TO_SQUARE = 0.886f

/** 날짜들을 월요일에 시작하는 주로 나눈다. 앞뒤 빈칸은 null, 한 줄은 늘 일곱 칸이다 */
internal fun calendarWeeks(days: List<String>): List<List<String?>> {
    val first = days.firstOrNull() ?: return emptyList()
    val blanks = LocalDate.parse(first).dayOfWeek.value - 1
    return (List<String?>(blanks) { null } + days).chunked(7) { it + List(7 - it.size) { null } }
}

/**
 * 왼쪽 눈금 숫자 한 개. [y]는 눈금선이 그어진 높이 — 글자를 그 선 가운데에 맞춘다.
 */
@Composable
private fun BoxScope.AxisLabel(text: String, y: Dp, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(y = y - 8.dp)
            .padding(end = 4.dp)
    )
}

/** "7/1" 식 짧은 월/일 */
private fun shortMonthDay(date: String): String {
    val parts = date.split("-")
    if (parts.size != 3) return date
    return "${parts[1].toIntOrNull() ?: parts[1]}/${parts[2].toIntOrNull() ?: parts[2]}"
}

/**
 * 그 달 체중 곡선.
 *
 * x축은 날짜 위치 그대로다. 기록이 드문 구간은 점 사이가 넓게 벌어지는데,
 * 그게 실제로 그 기간에 잰 적이 없다는 뜻이라 균등 간격으로 펴지 않는다.
 */
@Composable
internal fun MonthWeightCard(records: List<DailyRecordModel>) {
    val net = DnTheme.net
    val points = remember(records) {
        records.filter { it.weight > 0f }.sortedBy { it.date }
    }
    val diff = if (points.size >= 2) points.last().weight - points.first().weight else null

    DnCard {
        SectionHeader(title = stringResource(R.string.month_report_weight_title)) {
            diff?.let {
                Text(
                    text = weightDiffText(it),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = DnTheme.net.of(it)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (points.size < 2) {
            Text(
                text = stringResource(R.string.month_report_weight_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@DnCard
        }

        // 눈금 범위. 위·아래 선에 실제 최고·최저 체중이 걸리도록 잡는다.
        // 폭이 너무 좁으면(하루 사이 0.1kg 같은) 곡선이 위아래로 요동쳐 보이므로 최소 0.5kg은 벌려둔다.
        val minWeight = points.minOf { it.weight }
        val maxWeight = points.maxOf { it.weight }
        val center = (minWeight + maxWeight) / 2f
        val half = ((maxWeight - minWeight) / 2f).coerceAtLeast(0.25f)
        val axisTop = center + half
        val axisBottom = center - half

        val firstDay = points.first().date.takeLast(2).toInt()
        val lastDay = points.last().date.takeLast(2).toInt()
        val daySpan = (lastDay - firstDay).coerceAtLeast(1)

        val lineColor = MaterialTheme.colorScheme.onSurface
        val dotFill = MaterialTheme.colorScheme.surface
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        val maxIdx = points.indexOfFirst { it.weight == maxWeight }
        val minIdx = points.indexOfLast { it.weight == minWeight }

        // 누른 점. 왼쪽 눈금만으로는 0.1kg 단위를 읽을 수 없어서, 누르면 정확한 값을 말풍선으로 보여준다.
        // 달이 바뀌면(points가 바뀌면) 선택도 비운다.
        var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
        val textMeasurer = rememberTextMeasurer()
        val bubbleStyle = MaterialTheme.typography.labelSmall.tabular()
        val bubbleBg = MaterialTheme.colorScheme.inverseSurface
        val bubbleFg = MaterialTheme.colorScheme.inverseOnSurface

        Row(modifier = Modifier.fillMaxWidth()) {
            // 왼쪽 눈금 숫자. 위·아래 선에 실제 최고·최저 체중이 걸린다
            Box(
                modifier = Modifier
                    .width(AXIS_LABEL_WIDTH)
                    .height(CHART_HEIGHT)
            ) {
                AxisLabel(
                    text = String.format(Locale.getDefault(), "%.1f", axisTop),
                    y = CHART_OVERSHOOT,
                    color = axisTextColor
                )
                AxisLabel(
                    text = String.format(Locale.getDefault(), "%.1f", center),
                    y = CHART_HEIGHT / 2,
                    color = axisTextColor
                )
                AxisLabel(
                    text = String.format(Locale.getDefault(), "%.1f", axisBottom),
                    y = CHART_HEIGHT - CHART_OVERSHOOT,
                    color = axisTextColor
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(CHART_HEIGHT)
                    // 곡선 위 아무 곳을 누르면 가로로 가장 가까운 기록을 고른다. 점이 작아서 정확히
                    // 맞출 필요는 없게 했다. 같은 점을 다시 누르면 말풍선을 닫는다.
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            val w = size.width.toFloat()
                            val inset = 6.dp.toPx()
                            val nearest = points.indices.minByOrNull { i ->
                                abs(tap.x - dayX(points[i].date, firstDay, daySpan, w, inset))
                            } ?: return@detectTapGestures
                            selectedIdx = if (selectedIdx == nearest) null else nearest
                        }
                    }
            ) {
                val w = size.width
                val topY = CHART_OVERSHOOT.toPx()
                val bottomY = size.height - CHART_OVERSHOOT.toPx()
                // 양 끝 점이 잘리지 않게 좌우 6dp 안쪽에서 그린다
                val inset = 6.dp.toPx()

                fun px(day: Int) = dayX(day, firstDay, daySpan, w, inset)
                fun py(kg: Float) =
                    bottomY - (kg - axisBottom) / (axisTop - axisBottom) * (bottomY - topY)

                // 눈금선 세 줄 (왼쪽 숫자와 같은 높이)
                val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                listOf(topY, (topY + bottomY) / 2f, bottomY).forEach { y ->
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }

                val coords = points.map { p -> Offset(px(p.date.takeLast(2).toInt()), py(p.weight)) }

                // 선 아래 민트 그라데이션 영역
                val area = Path().apply {
                    moveTo(coords.first().x, bottomY)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, bottomY)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(
                        colors = listOf(net.mint.copy(alpha = 0.35f), net.mint.copy(alpha = 0f)),
                        startY = coords.minOf { it.y },
                        endY = bottomY
                    )
                )

                val line = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = line,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                )

                // 점은 최고·최저·마지막에만. 값은 왼쪽 눈금으로 읽고, 정확한 숫자는 눌러서 본다
                // (점마다 숫자를 찍으면 한 달치는 겹쳐서 못 읽는다)
                fun dot(c: Offset, filled: Boolean) {
                    drawCircle(color = if (filled) lineColor else dotFill, radius = 4.dp.toPx(), center = c)
                    drawCircle(color = lineColor, radius = 4.dp.toPx(), center = c, style = Stroke(width = 2.dp.toPx()))
                }
                val lastIdx = coords.lastIndex
                if (maxIdx >= 0) dot(coords[maxIdx], filled = false)
                if (minIdx >= 0 && minIdx != maxIdx) dot(coords[minIdx], filled = false)
                if (lastIdx != maxIdx && lastIdx != minIdx) dot(coords[lastIdx], filled = true)

                // 누른 점: 세로 안내선 + 진한 점 + "68.4 kg · 11/05" 말풍선
                selectedIdx?.let { idx ->
                    val c = coords[idx]
                    val p = points[idx]
                    drawLine(
                        color = lineColor.copy(alpha = 0.5f),
                        start = Offset(c.x, topY),
                        end = Offset(c.x, bottomY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    drawCircle(color = lineColor, radius = 5.5.dp.toPx(), center = c)
                    drawCircle(color = dotFill, radius = 2.dp.toPx(), center = c)

                    val label = String.format(Locale.getDefault(), "%.1f kg · %s", p.weight, shortMonthDay(p.date))
                    val layout = textMeasurer.measure(AnnotatedString(label), style = bubbleStyle.copy(color = bubbleFg))
                    val padX = 8.dp.toPx()
                    val padY = 4.dp.toPx()
                    val bw = layout.size.width + padX * 2
                    val bh = layout.size.height + padY * 2
                    val gap = 10.dp.toPx()
                    // 점 위에 두되 위가 모자라면 아래로. 좌우는 그래프 안에 들어오게 민다
                    val top = if (c.y - gap - bh >= 0f) c.y - gap - bh else c.y + gap
                    val left = (c.x - bw / 2f).coerceIn(0f, (w - bw).coerceAtLeast(0f))
                    drawRoundRect(
                        color = bubbleBg,
                        topLeft = Offset(left, top),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                    drawText(layout, topLeft = Offset(left + padX, top + padY))
                }
            }
        }

        // 양 끝 날짜. 눈금 숫자 자리만큼 밀어야 곡선과 맞는다
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AXIS_LABEL_WIDTH, top = 6.dp)
        ) {
            Text(
                text = shortMonthDay(points.first().date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = shortMonthDay(points.last().date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 월 체중 그래프에서 날짜의 x 좌표. 그리기와 터치 판정이 같은 식을 써야 눌린 점이 그린 점과 맞는다 */
private fun dayX(date: String, firstDay: Int, daySpan: Int, width: Float, inset: Float): Float =
    dayX(date.takeLast(2).toInt(), firstDay, daySpan, width, inset)

private fun dayX(day: Int, firstDay: Int, daySpan: Int, width: Float, inset: Float): Float =
    inset + (day - firstDay).toFloat() / daySpan * (width - inset * 2)

/** 이 달의 기록: 가장 적자가 큰 날 / 운동한 날 수 / 가장 흑자가 큰 날 — KPI 타일 세 개 */
@Composable
internal fun HighlightCard(
    records: List<DailyRecordModel>,
    summary: PeriodSummary,
    onOpenDay: (String) -> Unit
) {
    val best = remember(records) { records.minByOrNull { it.netCalories } }
    val worst = remember(records) { records.maxByOrNull { it.netCalories } }

    DnCard {
        SectionHeader(title = stringResource(R.string.month_report_highlight_title))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            best?.let {
                KpiTile(
                    label = stringResource(R.string.month_report_best),
                    value = formatKcal(abs(it.netCalories)),
                    sub = "${netSideText(it.netCalories)} ${shortMonthDay(it.date)}",
                    valueColor = DnTheme.net.of(it.netCalories),
                    onClick = { onOpenDay(it.date) },
                    modifier = Modifier.weight(1f)
                )
            }
            KpiTile(
                label = stringResource(R.string.month_report_exercise_days),
                value = stringResource(R.string.weight_stat_days_value, summary.exerciseDays),
                sub = stringResource(R.string.month_report_of_days, summary.recordDays),
                valueColor = MaterialTheme.colorScheme.onSurface,
                onClick = null,
                modifier = Modifier.weight(1f)
            )
            // 전부 적자인 달이면 최고와 최악이 같은 날이 된다. 같은 타일을 두 번 보여줄 이유가 없다.
            if (worst != null && worst.date != best?.date) {
                KpiTile(
                    label = stringResource(R.string.month_report_worst),
                    value = formatKcal(abs(worst.netCalories)),
                    sub = "${netSideText(worst.netCalories)} ${shortMonthDay(worst.date)}",
                    valueColor = DnTheme.net.of(worst.netCalories),
                    onClick = { onOpenDay(worst.date) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DnDimens.RadiusTile))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.number(),
            color = valueColor,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * 그릴 날짜 목록 ("yyyy-MM-01" ~ 말일).
 *
 * 이번 달이면 오늘까지만 돌려준다. 아직 오지 않은 날을 빈칸으로 두면
 * 기록을 빠뜨린 날과 구분이 안 된다.
 */
private fun daysToDraw(yearMonth: String): List<String> {
    val year = yearMonth.substring(0, 4).toIntOrNull() ?: return emptyList()
    val month = yearMonth.substring(5, 7).toIntOrNull() ?: return emptyList()

    val cal = Calendar.getInstance()
    val isThisMonth = cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) + 1 == month
    val today = cal.get(Calendar.DAY_OF_MONTH)

    cal.set(year, month - 1, 1)
    val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val until = if (isThisMonth) minOf(today, lastDay) else lastDay

    return (1..until).map { String.format(Locale.getDefault(), "%s-%02d", yearMonth, it) }
}
