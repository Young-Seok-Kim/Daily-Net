package com.youngs.dailynet.ui.view

import com.youngs.dailynet.ui.theme.number
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.content.Context
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.youngs.dailynet.R
import com.youngs.dailynet.util.FavoriteRank
import kotlinx.coroutines.launch
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.NetColors
import com.youngs.dailynet.ui.theme.tabular
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.youngs.dailynet.data.model.AiScreenTypes
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.Constants
import com.youngs.dailynet.util.HolidayProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun getWeekIdentifier(dateString: String): Int {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString) ?: return 0
    val calendar = Calendar.getInstance().apply {
        time = date
        firstDayOfWeek = Calendar.MONDAY // 월요일 시작
        minimalDaysInFirstWeek = 4
    }
    // 일요일이 한 주의 끝이 되도록 계산 (해당 날짜가 속한 연도 + 주차 조합)
    return calendar.get(Calendar.YEAR) * 100 + calendar.get(Calendar.WEEK_OF_YEAR)
}

// 1. 월별 주차를 계산하는 헬퍼 함수 추가
// 표기 형식이 언어마다 달라서(예: "05월 3주차" / "May, week 3") 문자열 리소스를 받아 채운다.
fun getWeekOfMonthText(context: Context, dateString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString)
            ?: return dateString
        val calendar = Calendar.getInstance().apply {
            time = date
            firstDayOfWeek = Calendar.MONDAY // 월요일 시작 기준
        }
        val month = calendar.get(Calendar.MONTH) + 1 // 0부터 시작하므로 +1
        val week = calendar.get(Calendar.WEEK_OF_MONTH)

        context.getString(R.string.week_of_month, month, week)
    } catch (e: Exception) {
        dateString // 에러 시 기본 날짜 반환
    }
}

fun getDayOfWeekText(dateString: String): String {
    return try {
        val date =
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString) ?: return ""
        // EEE 포맷은 기기 언어 설정에 따라 "월", "화" 혹은 "Mon", "Tue" 형태로 깔끔하게 반환됩니다.
        val dayOfWeek = SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        "($dayOfWeek)"
    } catch (e: Exception) {
        ""
    }
}

/**
 * 월 구분선에 쓰는 연·월 표기. "2026년 8월" / "August 2026".
 *
 * 표기 순서와 조사가 언어마다 달라서 문자열을 직접 조립하지 않는다.
 * getBestDateTimePattern이 기기 언어에 맞는 패턴을 골라준다.
 */
fun getMonthHeaderText(dateString: String): String {
    return try {
        val locale = Locale.getDefault()
        val date = SimpleDateFormat("yyyy-MM-dd", locale).parse(dateString) ?: return ""
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMM")
        SimpleDateFormat(pattern, locale).format(date)
    } catch (e: Exception) {
        ""
    }
}

/**
 * 월·일 표기. "8월 8일" / "Aug 8".
 *
 * [getMonthHeaderText]와 같은 이유로 문자열을 직접 붙이지 않는다.
 * "8일"처럼 조사를 하드코딩하면 다른 언어에서 그대로 새어 나온다.
 */
fun getDayLabelText(dateString: String): String {
    return try {
        val locale = Locale.getDefault()
        val date = SimpleDateFormat("yyyy-MM-dd", locale).parse(dateString) ?: return ""
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd")
        SimpleDateFormat(pattern, locale).format(date)
    } catch (e: Exception) {
        ""
    }
}

/**
 * 짧은 월 표기. MMM 포맷이라 기기 언어에 따라 "8월" 혹은 "Aug"로 나온다.
 * 여러 달이 이어진 차트에서 달이 바뀌는 지점을 알리는 데 쓴다.
 */
fun getMonthText(dateString: String): String {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString)
            ?: return ""
        SimpleDateFormat("MMM", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        ""
    }
}

/**
 * 날짜별 표시 색상: 일요일·공휴일=흑자색(붉은 계열), 토요일=파랑, 평일=null(기본색).
 * 공휴일은 기기 캘린더(구글 '대한민국의 휴일' 등)에서 읽어온 날짜 집합을 사용한다.
 * 색은 테마(NetColors)에서 받아 라이트·다크에 맞춘다.
 */
fun weekdayColor(dateString: String, calendarHolidays: Set<String>, net: NetColors): Color? {
    return try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateString)
            ?: return null
        val cal = Calendar.getInstance().apply { time = date }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        when {
            dow == Calendar.SUNDAY || calendarHolidays.contains(dateString) -> net.sunday
            dow == Calendar.SATURDAY -> net.saturday
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

@Composable
fun SystemUiController(showLoading: Boolean) {
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window ?: return

    // 💡 WindowInsetsController를 통해 Immersive 모드 설정
    val controller = WindowCompat.getInsetsController(window, view)

    LaunchedEffect(showLoading) {
        if (showLoading) {
            // 시스템 바를 완전 숨김
            controller.hide(WindowInsetsCompat.Type.systemBars())
            // 스와이프해도 안 나오게 설정 (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE는 스와이프 시 나타남)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            // 원래대로 복구
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onNavigateToInput: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToSettings: () -> Unit,
    /** "yyyy-MM"을 받아 그 달 정산 화면을 연다 */
    onNavigateToMonth: (String) -> Unit,
    /** 주("202646")·연("2026") 정산 상세를 연다. AI 평가 전문은 거기서 본다 */
    onNavigateToPeriod: (PeriodKind, String) -> Unit = { _, _ -> },
    /** 운동 이용권 화면 */
    onNavigateToPasses: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    /** 새 목표 시트를 바로 연다 */
    onAddGoal: () -> Unit = {},
) {
    val passUsages by mainViewModel.passUsages.collectAsState()
    val goals by mainViewModel.goals.collectAsState()
    // 표시 기간 설정이 켜져 있으면 그 안의 기록만 온다 (MainViewModel.visibleRecords)
    val dailyRecords by mainViewModel.visibleRecords.collectAsState()
    val dateRange by mainViewModel.dateRange.collectAsState()
    val totalCalories by mainViewModel.totalNetCalories.collectAsState()
    val weeklyCaloriesMap by mainViewModel.weeklyCaloriesMap.collectAsState()
    var selectedDateToDelete by remember { mutableStateOf<String?>(null) }
    // 맨 위 저울에서 누른 블록. 있으면 그 항목의 내역 시트가 뜬다
    var openedItem by remember { mutableStateOf<ScaleKind?>(null) }
    val userProfile by mainViewModel.userProfile.collectAsState()
    val isPagingLoading by mainViewModel.isPagingLoading.collectAsState()


    val listState = mainViewModel.mainListState

    // 저울에 올릴 하루: 오늘. 아직 분석하지 않았으면 null이고 빈 저울이 보인다.
    // 표시 기간 설정으로 오늘이 목록에서 빠져도 여기는 오늘을 보여준다
    val today = rememberToday()
    val allRecords by mainViewModel.allDailyRecord.collectAsState()
    val todayRecord = remember(allRecords, today) {
        allRecords.firstOrNull { it.date == today && (it.hasNutritionData || it.netCalories != 0) }
    }
    val fieldColor = DnTheme.net.field(todayRecord?.netCalories ?: 0)
    // 목록 막대의 배율. 하루 이상치가 나머지를 눕히지 않게 90퍼센타일로 잡는다
    val barScale = remember(dailyRecords) { ledgerScale(dailyRecords) }

    // 예전에는 추이 차트를 과거로 밀 때 다음 기록을 받아왔다. 이제는 목록 끝에 가까워지면 받는다
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearEnd, dailyRecords.size) {
        if (nearEnd && dailyRecords.isNotEmpty() && !mainViewModel.isLastPageReached) {
            mainViewModel.loadMoreDailyRecords()
        }
    }

    // 펼쳐둔 주·달은 mainViewModel이 들고 있다. 상세·월 정산에 갔다 돌아와도 그대로 남도록
    // (여기서 remember로 들고 있으면 화면을 옮길 때 전부 접힌다).
    //
    // 구분선마다 매번 전체 목록을 훑지 않도록 요약은 기록이 바뀔 때 한 번만 계산해둔다.

    // 권장 단백질은 체중 기준이라 체중이 필요하다.
    // 그 기간에 기록된 체중이 없으면 가장 최근 체중(없으면 시작 체중)으로 대신한다.
    val latestWeight = remember(dailyRecords, userProfile) {
        dailyRecords.firstOrNull { it.weight > 0f }?.weight
            ?: userProfile?.initialWeight
            ?: 0f
    }
    val weekSummaries = remember(dailyRecords, latestWeight) {
        dailyRecords.groupBy { getWeekIdentifier(it.date) }
            .mapValues { (_, records) -> buildPeriodSummary(records, latestWeight) }
    }
    // 월 요약. 키는 "yyyy-MM" (date가 고정폭이라 앞 7글자가 곧 그 달이다)
    val monthSummaries = remember(dailyRecords, latestWeight) {
        dailyRecords.groupBy { it.date.take(7) }
            .mapValues { (_, records) -> buildPeriodSummary(records, latestWeight) }
    }
    // 연 요약. 키는 "yyyy". 연 구분선 패널과 AI 평가가 쓴다
    val yearRecords = remember(dailyRecords) { dailyRecords.groupBy { it.date.take(4) } }
    val yearSummaries = remember(yearRecords, latestWeight) {
        yearRecords.mapValues { (_, records) -> buildPeriodSummary(records, latestWeight) }
    }
    val weekRecords = remember(dailyRecords) { dailyRecords.groupBy { getWeekIdentifier(it.date) } }
    val monthRecords = remember(dailyRecords) { dailyRecords.groupBy { it.date.take(7) } }

    // 설정에서 끈 구분선은 그리지 않는다. 접힌 상태가 아니라 줄 자체가 없다
    val showWeek = mainViewModel.showWeekDivider
    val showMonth = mainViewModel.showMonthDivider
    val showYear = mainViewModel.showYearDivider

    // 페이징 제거: 첫 로그인 시 checkProfile에서 전체를 한 번에 로드하고 이후엔 캐시를 사용한다.
    // (스크롤 페이징이 먼저 돌아 전체 로드를 건너뛰던 경쟁 상태를 방지)

    openedItem?.let { kind ->
        if (todayRecord != null) {
            val field = kind.inputField()
            val favorites by (if (kind == ScaleKind.WORKOUT) mainViewModel.favorites.favoriteExercises else mainViewModel.favorites.favoriteMeals)
                .collectAsState()
            val sheetActivity = LocalContext.current as? android.app.Activity
            val sheetScope = rememberCoroutineScope()
            val analyzing = mainViewModel.uiState.collectAsState().value.analyzing
            // 누른 순간부터 분석 표시가 켜지기까지, 기록을 불러오는 짧은 사이
            var starting by remember { mutableStateOf(false) }
            // 다시 분석하느라 불러온 기록을 남겨 두면 다음에 입력 화면을 열 때 잠깐 비친다
            var touched by remember { mutableStateOf(false) }
            fun close() {
                openedItem = null
                if (touched) {
                    mainViewModel.onResultStreamed()
                    mainViewModel.clearTodayDraft()
                }
            }
            ScaleItemSheet(
                record = todayRecord,
                kind = kind,
                busy = starting || analyzing,
                favorites = remember(favorites, field) {
                    if (field == null) emptyList() else FavoriteRank.rankForField(favorites, field)
                },
                onReanalyze = { name, text ->
                    if (sheetActivity != null) {
                        starting = true
                        touched = true
                        val job = mainViewModel.reanalyzeWith(sheetActivity, todayRecord.date, name, text)
                        sheetScope.launch {
                            job.join()
                            starting = false
                        }
                    }
                },
                onOpenDay = {
                    close()
                    onNavigateToDetail(todayRecord.date)
                },
                onDismiss = ::close
            )
        }
    }

    selectedDateToDelete?.let { date ->
        // 되돌릴 수 없는 동작이라 날짜와 순칼로리를 대상 박스로 보여 눈으로 대조하게 한다
        val net = dailyRecords.firstOrNull { it.date == date }?.netCalories
        DnDialog(
            title = stringResource(R.string.delete_record_title),
            body = stringResource(R.string.delete_record_message),
            tone = DnDialogTone.Destructive,
            icon = Icons.Default.Delete,
            targetLabel = stringResource(R.string.delete_target),
            targetValue = listOfNotNull(
                "$date ${getDayOfWeekText(date)}".trim(),
                net?.let { String.format(Locale.getDefault(), "%+,d kcal", it) }
            ).joinToString(" · "),
            primaryLabel = stringResource(R.string.delete),
            onPrimary = {
                mainViewModel.deleteDailyRecord(date)
                selectedDateToDelete = null
            },
            onDismiss = { selectedDateToDelete = null }
        )
    }

    // 로그아웃 / 회원탈퇴 / 신체 정보 수정은 설정 화면(SettingsScreen)으로 옮겼다.

    val isInitialLoading by mainViewModel.isInitialLoading.collectAsState()
    LaunchedEffect(Unit) {
        mainViewModel.checkProfile()
    }

    // ✨ 프로필(키/체중)이 없을 경우 팝업 표시
    //
    // 가입은 두 단계다. 1단계(신체 정보)를 저장하면 뷰모델이 1단계를 닫고 2단계를 켠다
    // (saveInitialProfile → showAiContextSetupDialog). 둘을 when으로 이어 두면
    // 두 시트가 겹쳐 뜨지 않고, 2단계를 건너뛰면 아무것도 남지 않는다.
    when {
        mainViewModel.showProfileDialog -> ProfileSetupDialog(
            onConfirm = { googleName, height, weight, isMale, birthDate ->
                mainViewModel.saveInitialProfile(googleName, height, weight, isMale, birthDate)
            }
        )
        // 2단계 — AI 분석 참고 정보(선택). 건너뛰면 저장 없이 닫힌다
        mainViewModel.showAiContextSetupDialog -> AiContextOnboardingSheet(
            onSkip = { mainViewModel.skipAiContextSetup() },
            onSave = { goal, activity, note ->
                mainViewModel.saveInitialAiContext(goal, activity, note)
            }
        )
    }

    var showSheet by remember { mutableStateOf(false) }
    // 부분 확장으로 열리면 아래 칸이 잘린 채 멈춘다. 내용이 짧으니 바로 다 펼친다
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 프로필 시트의 로그아웃. 설정 화면과 같은 확인 창·같은 진행 표시를 쓴다.
    var showLogoutConfirm by remember { mutableStateOf(false) }
    // 미션 뱃지 시트. 프로필 시트의 "미션 뱃지" 줄에서 연다 (프로필을 닫고 바꿔 띄운다)
    var showBadgeSheet by remember { mutableStateOf(false) }
    val missionBoard by mainViewModel.missionBoard.collectAsState()
    val isLoggingOut by mainViewModel.isLoggingOut.collectAsState()
    val context = LocalContext.current

    // 기기 캘린더(구글 '대한민국의 휴일' 등)에서 공휴일 로드 → 트렌드 차트·기록 목록의 날짜 색에 반영.
    // 화면 위에서 한 번만 읽어 두 곳(차트·목록)이 같은 값을 쓴다.
    var calendarHolidays by remember { mutableStateOf<Set<String>>(emptySet()) }
    var calPermTry by remember { mutableIntStateOf(0) }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) calPermTry++ }
    LaunchedEffect(calPermTry) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
            return@LaunchedEffect
        }
        calendarHolidays = withContext(Dispatchers.IO) {
            val c = Calendar.getInstance()
            c.add(Calendar.YEAR, -1)
            val start = c.timeInMillis
            c.add(Calendar.YEAR, 2)
            val end = c.timeInMillis
            HolidayProvider(context).getHolidays(start, end)
        }
    }

    if (showLogoutConfirm) {
        LogoutConfirmDialog(
            onConfirm = {
                showLogoutConfirm = false
                mainViewModel.logout(context) { success ->
                    if (success) onNavigateToLogin()
                }
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }

    SystemUiController(false)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = fullDayText(today),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = fieldColor,
                        scrolledContainerColor = fieldColor,
                        titleContentColor = DnTheme.net.onField
                    ),
                    actions = {
                        // 1. 프로필 아이콘 (사용자 아바타)
                        RoundIconButton(onClick = { showSheet = true }) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = stringResource(R.string.cd_profile)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        // 2. 설정 (회원탈퇴 등 위험한 항목은 이 안쪽에 둔다)
                        RoundIconButton(onClick = onNavigateToSettings) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_gear),
                                contentDescription = stringResource(R.string.settings_title)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                )
            },
            // 떠 있는 버튼은 목록 숫자를 가렸다. 아래에 고정한다
            bottomBar = {
                HomeBottomBar(onRecord = onNavigateToInput) {
                    AiAskFab(
                        mainViewModel = mainViewModel,
                        screenType = AiScreenTypes.DAILY_LIST,
                        screenTitle = stringResource(R.string.ai_screen_daily_list),
                        contextData = remember(dailyRecords, passUsages) { AiAskContext.dailyList(dailyRecords, passUsages) },
                        inBar = true
                    )
                }
            }
        ) { padding ->

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                state = mainViewModel.mainListState,
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    TodayScaleField(todayRecord, onItemClick = { openedItem = it })
                    if (dailyRecords.isNotEmpty()) {
                        TotalSentence(totalCalories, dailyRecords.size, onAddGoal = onAddGoal)
                    }
                    // 쓸 수 있는 운동 이용권이 있으면 남은 양을 한 줄로. 없으면 아무것도 안 그린다
                    PassSummaryRow(
                        usages = passUsages,
                        onClick = onNavigateToPasses,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = DnDimens.SpaceSm)
                    )
                    GoalSummaryRow(
                        goals = goals,
                        onClick = onNavigateToGoals,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = DnDimens.SpaceSm)
                    )
                    Spacer(modifier = Modifier.height(DnDimens.SpaceMd))
                }

                item {
                    // 표시 기간이 켜져 있으면 어디부터 어디까지 보고 있는지 제목 밑에 적는다.
                    // 이게 없으면 기록이 사라진 줄 알고 당황한다.
                    if (dateRange.active) {
                        Text(
                            text = stringResource(
                                R.string.record_list_range,
                                dateRange.start.ifBlank { mainViewModel.defaultStartDate().ifBlank { "…" } },
                                dateRange.end.ifBlank { stringResource(R.string.range_today) }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }
                }

                itemsIndexed(
                    items = dailyRecords,
                    key = { _, item -> item.date }
                ) { index, item ->
                    val currentWeekId = getWeekIdentifier(item.date)
                    val weekDisplayText = getWeekOfMonthText(LocalContext.current, item.date)

                    val totalWeeklyNet = weeklyCaloriesMap[currentWeekId] ?: 0

                    // 해가 바뀌는 자리에 연 구분선을 맨 먼저 깐다. 월 구분선보다 한 단계 위 계층이라
                    // 같은 날 셋 다 나오면 연 → 월 → 주 순서로 쌓인다.
                    // 올해 첫 기록 위에도 나온다. 올해를 평가하는 자리가 거기뿐이기 때문이다.
                    // (설정의 "연 구분선"을 끄면 사라진다)
                    val currentYear = item.date.take(4)
                    val isYearHead = index == 0 || currentYear != dailyRecords[index - 1].date.take(4)
                    if (showYear && isYearHead) {
                        val yearSummary = yearSummaries[currentYear]
                        val yearTitle = getYearHeaderText(item.date)
                        YearDivider(
                            headerText = yearTitle,
                            yearlyCalories = yearSummary?.netTotal ?: 0,
                            summary = yearSummary,
                            expanded = currentYear in mainViewModel.expandedYears,
                            onToggle = {
                                val open = mainViewModel.expandedYears
                                mainViewModel.expandedYears =
                                    if (currentYear in open) open - currentYear else open + currentYear
                            },
                            evaluation = {
                                PeriodEvaluationRow(
                                    mainViewModel = mainViewModel,
                                    kind = PeriodKind.YEAR,
                                    label = currentYear,
                                    records = yearRecords[currentYear].orEmpty(),
                                    onOpen = { onNavigateToPeriod(PeriodKind.YEAR, currentYear) }
                                )
                            }
                        )
                    }

                    // 달이 바뀌는 자리에 월 구분선을 깐다. 주차 구분선보다 한 단계 위 계층이라
                    // 같은 날 둘 다 나오면 월 → 주 순서로 쌓인다.
                    val currentMonth = item.date.take(7)
                    val isMonthHead = index == 0 || currentMonth != dailyRecords[index - 1].date.take(7)
                    if (showMonth && isMonthHead) {
                        val monthSummary = monthSummaries[currentMonth]
                        val monthTitle = getMonthHeaderText(item.date)
                        MonthDivider(
                            headerText = monthTitle,
                            // 월 합계는 요약이 이미 들고 있어서 따로 집계하지 않는다
                            monthlyCalories = monthSummary?.netTotal ?: 0,
                            summary = monthSummary,
                            expanded = currentMonth in mainViewModel.expandedMonths,
                            onToggle = {
                                val open = mainViewModel.expandedMonths
                                mainViewModel.expandedMonths = if (currentMonth in open) {
                                    open - currentMonth
                                } else {
                                    // 주차와 마찬가지로 여러 달을 동시에 펼쳐 비교할 수 있게 둔다
                                    open + currentMonth
                                }
                            },
                            onOpenReport = { onNavigateToMonth(currentMonth) },
                            // 월의 전문은 월 정산 화면에 있다. 줄을 누르면 거기로 간다
                            evaluation = {
                                PeriodEvaluationRow(
                                    mainViewModel = mainViewModel,
                                    kind = PeriodKind.MONTH,
                                    label = currentMonth,
                                    records = monthRecords[currentMonth].orEmpty(),
                                    onOpen = { onNavigateToMonth(currentMonth) }
                                )
                            }
                        )
                    }

                    val isWeekHead = index == 0 || currentWeekId != getWeekIdentifier(dailyRecords[index - 1].date)
                    if (showWeek && isWeekHead) {
                        WeekDivider(
                            headerText = weekDisplayText,
                            weeklyCalories = totalWeeklyNet,
                            summary = weekSummaries[currentWeekId],
                            expanded = currentWeekId in mainViewModel.expandedWeeks,
                            onToggle = {
                                val open = mainViewModel.expandedWeeks
                                mainViewModel.expandedWeeks = if (currentWeekId in open) {
                                    open - currentWeekId
                                } else {
                                    // 여러 주를 동시에 펼칠 수 있게 둔다. 주끼리 비교하는 게 목적이라
                                    // 하나만 열리면 오히려 불편하다.
                                    open + currentWeekId
                                }
                            },
                            evaluation = {
                                PeriodEvaluationRow(
                                    mainViewModel = mainViewModel,
                                    kind = PeriodKind.WEEK,
                                    label = currentWeekId.toString(),
                                    records = weekRecords[currentWeekId].orEmpty(),
                                    onOpen = { onNavigateToPeriod(PeriodKind.WEEK, currentWeekId.toString()) }
                                )
                            }
                        )
                    }

                    DailyRecordHistoryItem(
                        item = item,
                        barScale = barScale,
                        // 날짜 글씨: 일요일·법정 공휴일 빨강 / 토요일 파랑 / 평일 기본색
                        // (막대 색은 더 썼는지 더 먹었는지를 뜻한다)
                        dayColor = weekdayColor(item.date, calendarHolidays, DnTheme.net),
                        onClick = { onNavigateToDetail(item.date) },
                        onLongClick = { selectedDateToDelete = item.date }
                    )
                }

                if (isPagingLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }

            if (showSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showSheet = false },
                    sheetState = sheetState,
                    shape = RoundedCornerShape(topStart = DnDimens.RadiusHero, topEnd = DnDimens.RadiusHero),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .navigationBarsPadding()
                    ) {
                        // 프로필 시트는 "내가 누구인지"만 보여준다.
                        // 로그아웃·회원탈퇴 같은 실제 동작은 설정 화면으로 옮겼다 (오클릭 방지)
                        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val photoUrl = firebaseUser?.photoUrl
                            if (photoUrl != null) {
                                // 구글 계정 프로필 사진
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = stringResource(R.string.cd_profile_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    // 로딩 중이거나 실패하면 기본 아이콘으로 대체
                                    placeholder = rememberVectorPainter(Icons.Default.AccountCircle),
                                    error = rememberVectorPainter(Icons.Default.AccountCircle)
                                )
                            } else {
                                Icon(
                                    Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = firebaseUser?.displayName
                                        ?: stringResource(R.string.default_user_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                firebaseUser?.email?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        userProfile?.let { p ->
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                StatCell(
                                    label = stringResource(R.string.profile_height),
                                    value = String.format(Locale.getDefault(), "%.1f cm", p.height),
                                    modifier = Modifier.weight(1f)
                                )
                                // 기준이 되는 시작 몸무게. 표시 기간이 켜져 있으면 가입 때 적은 값이 아니라
                                // 그 기간에 처음 적은 체중이다 — 사용자에게는 시작일부터 다시 시작한 것처럼 보여야 한다.
                                // (dailyRecords는 최신순이라 lastOrNull이 가장 이른 날이다)
                                val baselineWeight = if (dateRange.active) {
                                    dailyRecords.lastOrNull { it.weight > 0f }?.weight ?: p.initialWeight
                                } else {
                                    p.initialWeight
                                }
                                StatCell(
                                    label = stringResource(R.string.profile_start_weight),
                                    value = String.format(Locale.getDefault(), "%.1f kg", baselineWeight),
                                    modifier = Modifier.weight(1f)
                                )
                                // 시작 몸무게가 "기준점"이려면 지금 어디까지 왔는지가 옆에 있어야 한다.
                                // 정산에 적은 가장 최근 체중과 시작 대비 차이. 체중 기록이 없으면 자리를 비운다.
                                dailyRecords.firstOrNull { it.weight > 0f }?.weight?.let { current ->
                                    StatCell(
                                        label = stringResource(
                                            R.string.profile_current_weight,
                                            String.format(Locale.getDefault(), "%+.1f", current - baselineWeight)
                                        ),
                                        value = String.format(Locale.getDefault(), "%.1f kg", current),
                                        valueColor = DnTheme.net.of(current - baselineWeight),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        // 미션 뱃지는 "내가 어디까지 왔는지"라 프로필에 붙인다. 이름·사진과 함께 캡처되어
                        // 7일 챌린지 인증에도 바로 쓸 수 있다
                        MissionProfileRow(
                            board = missionBoard,
                            onClick = {
                                showSheet = false
                                showBadgeSheet = true
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        // 로그아웃은 설정 화면에도 있지만, 프로필을 열어 "내가 누구인지" 본 자리에서
                        // 바로 나갈 수 있어야 한다. 실수로 눌러도 확인 창이 한 번 더 막는다.
                        FilledTonalButton(
                            onClick = {
                                showSheet = false
                                showLogoutConfirm = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.logout))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        if (showBadgeSheet) {
            MissionBadgeSheet(
                board = missionBoard,
                userName = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName,
                onDismiss = { showBadgeSheet = false }
            )
        }

        // 로그아웃 진행 표시. 로컬 기록을 지우는 동안 뒤를 누르지 못하게 덮는다 (설정 화면과 같은 부품)
        if (isLoggingOut) {
            DnBlockingOverlay(stringResource(R.string.logout_in_progress))
        } else if (isInitialLoading) {
            // 첫 로그인·재로그인 뒤 전체 기록을 받는 동안. 빈 홈 화면이 멈춘 것처럼 보이지 않게 한다
            DnBlockingOverlay(stringResource(R.string.records_loading))
        }
    }
}

/**
 * 주차 구분선. 누르면 그 주 요약이 아래로 펼쳐진다.
 *
 * 새 화면을 만들지 않은 이유는, 사용자가 이미 기록을 훑으며 지나가는 자리이기 때문이다.
 * 다만 구분선은 눌린다는 느낌이 없어서 화살표를 함께 둔다. 이게 없으면 기능이 없는 것과 같다.
 */
@Composable
fun WeekDivider(
    headerText: String,
    weeklyCalories: Int,
    summary: PeriodSummary? = null,
    expanded: Boolean = false,
    onToggle: (() -> Unit)? = null,
    /** 패널 아래에 붙는 AI 평가 줄. 펼쳤을 때만 그린다 */
    evaluation: (@Composable () -> Unit)? = null
) {
    SectionDivider(
        headerText = headerText,
        calories = weeklyCalories,
        level = DividerLevel.WEEK,
        expanded = expanded,
        onToggle = onToggle
    ) {
        summary?.let { WeekSummaryPanel(it, modifier = Modifier.padding(top = 8.dp), extra = evaluation) }
    }
}

/**
 * 연 구분선. 월 구분선 위 계층이라 민트 바탕으로 한 단계 더 띄운다.
 *
 * 패널은 월 패널과 같은 구성(합계·체중 변화·일수·평균·탄단지)이다. 연 정산 화면은 따로 없어서
 * 열기 줄은 없고, 대신 AI 평가 카드가 이 패널 안에 들어간다.
 */
@Composable
fun YearDivider(
    headerText: String,
    yearlyCalories: Int,
    summary: PeriodSummary? = null,
    expanded: Boolean = false,
    onToggle: (() -> Unit)? = null,
    evaluation: (@Composable () -> Unit)? = null
) {
    SectionDivider(
        headerText = headerText,
        calories = yearlyCalories,
        level = DividerLevel.YEAR,
        expanded = expanded,
        onToggle = onToggle
    ) {
        summary?.let {
            MonthSummaryPanel(
                summary = it,
                modifier = Modifier.padding(top = 8.dp),
                onOpen = null,
                totalLabel = stringResource(R.string.year_summary_total),
                extra = evaluation
            )
        }
    }
}

/**
 * 월 구분선. 누르면 그 달 요약이 아래로 펼쳐진다.
 *
 * 주차 구분선 위 계층이라 같은 모양을 두껍고 진하게 쓴다.
 * 굵기·색만 다르고 동작은 같아서, 두 구분선이 따로 놀지 않도록 [SectionDivider]를 함께 쓴다.
 */
@Composable
fun MonthDivider(
    headerText: String,
    monthlyCalories: Int,
    summary: PeriodSummary? = null,
    expanded: Boolean = false,
    onToggle: (() -> Unit)? = null,
    onOpenReport: (() -> Unit)? = null,
    evaluation: (@Composable () -> Unit)? = null
) {
    SectionDivider(
        headerText = headerText,
        calories = monthlyCalories,
        level = DividerLevel.MONTH,
        expanded = expanded,
        onToggle = onToggle
    ) {
        summary?.let {
            MonthSummaryPanel(
                summary = it,
                modifier = Modifier.padding(top = 8.dp),
                onOpen = onOpenReport,
                extra = evaluation
            )
        }
    }
}

/** 구분선의 계층. 위로 갈수록 두껍고 진하다 */
private enum class DividerLevel { WEEK, MONTH, YEAR }

/**
 * 주·월·연 구분선의 공통 몸통.
 *
 * 월은 surfaceVariant 띠(좌측 제목 · 우측 합계 · 셰브론)로, 주는 띠 없이 작은 글자 한 줄로 그린다.
 * 연은 월과 같은 모양에 민트 바탕(primaryContainer)이라 한 눈에 위 계층으로 보인다.
 * 예전의 "선-글자-선" 모양은 카드 테두리·펼침 패널과 겹쳐 한 화면에 선이 네 겹으로 쌓였다.
 *
 * @param level 구분선 계층. 주 < 월 < 연 순으로 두껍고 진하다.
 * @param panel 펼쳤을 때 아래에 붙는 요약. 접혀 있으면 아예 호출하지 않는다.
 */
@Composable
private fun SectionDivider(
    headerText: String,
    calories: Int,
    level: DividerLevel,
    expanded: Boolean,
    onToggle: (() -> Unit)?,
    panel: @Composable () -> Unit
) {
    val emphasized = level != DividerLevel.WEEK
    val shape = RoundedCornerShape(DnDimens.RadiusTile)
    val band = when (level) {
        DividerLevel.YEAR -> MaterialTheme.colorScheme.primaryContainer
        DividerLevel.MONTH -> MaterialTheme.colorScheme.surfaceVariant
        // 주에 아무 바탕도 없으면 기록 줄과 구분이 안 됐다
        DividerLevel.WEEK -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val titleColor = when (level) {
        DividerLevel.YEAR -> MaterialTheme.colorScheme.onPrimaryContainer
        DividerLevel.MONTH -> MaterialTheme.colorScheme.onSurface
        DividerLevel.WEEK -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = if (emphasized) 10.dp else 6.dp, bottom = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(band)
                .let { if (onToggle != null) it.clickable(onClick = onToggle) else it }
                .padding(
                    horizontal = if (emphasized) 16.dp else 14.dp,
                    vertical = if (emphasized) 14.dp else 10.dp
                )
        ) {
            Text(
                text = headerText,
                style = if (emphasized) MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.labelLarge,
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
            NetValue(
                net = calories,
                size = if (emphasized) 19.sp else 16.sp
            )

            if (onToggle != null) {
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                    else Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (expanded) R.string.cd_collapse else R.string.cd_expand
                    ),
                    tint = if (level == DividerLevel.YEAR) titleColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(20.dp)
                )
            }
        }

        if (expanded) {
            Box(modifier = Modifier.padding(horizontal = if (emphasized) 8.dp else 0.dp)) { panel() }
        }
    }
}

/**
 * 신체 정보 입력 칸 묶음. 최초 입력([ProfileSetupDialog])과 수정([ProfileEditDialog])이 같은 칸을 쓴다.
 * 생년월일은 누르면 앱 날짜 선택([DnDatePickerDialog])이 뜬다. 비어 있으면 오늘부터 고르게 둔다
 * (예전엔 2000-01-01이 기본값이었다).
 */
@Composable
private fun BodyInfoFields(
    isMale: Boolean,
    onGender: (Boolean) -> Unit,
    birthDate: String,
    onBirthDate: (String) -> Unit,
    heightText: String,
    onHeight: (String) -> Unit,
    weightText: String,
    onWeight: (String) -> Unit
) {
    var pickingBirthDate by remember { mutableStateOf(false) }
    Text(stringResource(R.string.gender), style = MaterialTheme.typography.labelMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = isMale,
            onClick = { onGender(true) },
            label = { Text(stringResource(R.string.gender_male)) }
        )
        FilterChip(
            selected = !isMale,
            onClick = { onGender(false) },
            label = { Text(stringResource(R.string.gender_female)) }
        )
    }

    DateField(
        label = stringResource(R.string.birth_date),
        value = birthDate,
        hint = stringResource(R.string.birth_date_pick),
        onClick = { pickingBirthDate = true }
    )

    if (pickingBirthDate) {
        DnDatePickerDialog(
            initial = birthDate,
            onPick = {
                onBirthDate(it)
                pickingBirthDate = false
            },
            onDismiss = { pickingBirthDate = false }
        )
    }

    FormField(
        value = heightText,
        onValueChange = onHeight,
        label = stringResource(R.string.height_label),
        hint = stringResource(R.string.height_placeholder),
        modifier = Modifier.fillMaxWidth(),
        keyboard = KeyboardType.Decimal,
        singleLine = true
    )

    FormField(
        value = weightText,
        onValueChange = onWeight,
        label = stringResource(R.string.start_weight_label),
        hint = stringResource(R.string.start_weight_placeholder),
        modifier = Modifier.fillMaxWidth(),
        keyboard = KeyboardType.Decimal,
        singleLine = true
    )
    Text(
        stringResource(R.string.start_weight_note),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * 신체 정보(키, 시작 체중, 성별, 생년월일)를 최초 1회 입력받는 시트.
 * 필수 단계라 닫을 수 없다 (바깥 터치·스와이프·뒤로가기 모두 막힘, "닫기" 없음).
 *
 * 버튼은 '다음'이다 — 누르면 이 값을 저장하고 바로 2단계(AI 분석 참고 정보, 선택)로 넘어간다.
 */
@Composable
fun ProfileSetupDialog(
    onConfirm: (googleName: String,
                height: Float,
                weight: Float,
                isMale: Boolean,
                birthDate: String
            ) -> Unit
) {
    var birthDateText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var selectedIsMale by remember { mutableStateOf(true) }
    val context = LocalContext.current

    val h = heightText.toFloatOrNull() ?: 0f
    val w = weightText.toFloatOrNull() ?: 0f
    val valid = isProfileInputValid(heightText, weightText, birthDateText)

    DnFormSheet(
        title = stringResource(R.string.profile_input_title),
        subtitle = stringResource(R.string.profile_input_desc),
        dismissible = false,
        onDismiss = {},
        primaryLabel = stringResource(R.string.profile_setup_next),
        primaryEnabled = valid,
        onPrimary = {
            val googleName = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName
                ?: context.getString(R.string.default_user_name)
            onConfirm(googleName, h, w, selectedIsMale, birthDateText)
        }
    ) {
        BodyInfoFields(
            isMale = selectedIsMale, onGender = { selectedIsMale = it },
            birthDate = birthDateText, onBirthDate = { birthDateText = it },
            heightText = heightText, onHeight = { heightText = it },
            weightText = weightText, onWeight = { weightText = it }
        )
    }
}

/**
 * 가입 때 입력한 신체 정보(키 / 시작 몸무게 / 성별 / 생년월일)를 나중에 고치는 시트.
 * 초기 입력용 [ProfileSetupDialog]와 달리 기존 값이 채워진 상태로 열리고, 닫을 수 있다.
 */
@Composable
fun ProfileEditDialog(
    initialHeight: Float,
    initialWeight: Float,
    initialIsMale: Boolean,
    initialBirthDate: String,
    onDismiss: () -> Unit,
    onConfirm: (height: Float, weight: Float, isMale: Boolean, birthDate: String) -> Unit
) {
    var birthDateText by remember { mutableStateOf(initialBirthDate) }
    var heightText by remember { mutableStateOf(if (initialHeight > 0f) initialHeight.toString() else "") }
    var weightText by remember { mutableStateOf(if (initialWeight > 0f) initialWeight.toString() else "") }
    var selectedIsMale by remember { mutableStateOf(initialIsMale) }

    val h = heightText.toFloatOrNull() ?: 0f
    val w = weightText.toFloatOrNull() ?: 0f

    DnFormSheet(
        title = stringResource(R.string.settings_edit_body_info),
        onDismiss = onDismiss,
        primaryLabel = stringResource(R.string.save),
        primaryEnabled = isProfileInputValid(heightText, weightText, birthDateText),
        onPrimary = { onConfirm(h, w, selectedIsMale, birthDateText) }
    ) {
        BodyInfoFields(
            isMale = selectedIsMale, onGender = { selectedIsMale = it },
            birthDate = birthDateText, onBirthDate = { birthDateText = it },
            heightText = heightText, onHeight = { heightText = it },
            weightText = weightText, onWeight = { weightText = it }
        )
    }
}

/** "8월 3일 월요일" / "Monday, August 3". 순서와 조사는 기기 언어를 따른다 */
internal fun fullDayText(dateString: String): String {
    return try {
        val locale = Locale.getDefault()
        val date = SimpleDateFormat("yyyy-MM-dd", locale).parse(dateString) ?: return dateString
        SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMMdEEEE"), locale).format(date)
    } catch (e: Exception) {
        dateString
    }
}

/** 오늘 날짜(yyyy-MM-dd). 화면을 켜 둔 채 자정을 넘기거나 다음 날 다시 열어도 바뀐다 */
@Composable
private fun rememberToday(): String {
    var today by remember { mutableStateOf(java.time.LocalDate.now()) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        // 화면으로 돌아올 때마다 다시 보고, 보고 있는 동안은 자정까지 기다렸다 바꾼다
        owner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                today = java.time.LocalDate.now()
                val midnight = today.plusDays(1).atStartOfDay()
                kotlinx.coroutines.delay(
                    java.time.Duration.between(java.time.LocalDateTime.now(), midnight).toMillis().coerceAtLeast(0) + 500
                )
            }
        }
    }
    return today.toString()
}

/**
 * 화면 맨 위 결과 면. 오늘 정산을 "333 kcal 더 썼어요"와 블록 저울로 보여준다.
 * 바탕색이 결과를 말한다 — 더 쓴 날은 민트, 더 먹은 날은 코랄.
 */
@Composable
internal fun TodayScaleField(record: DailyRecordModel?, onItemClick: ((ScaleKind) -> Unit)? = null) {
    val net = DnTheme.net
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(net.field(record?.netCalories ?: 0)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (record == null) {
            Text(
                text = stringResource(R.string.home_empty),
                style = MaterialTheme.typography.headlineMedium,
                color = net.onField,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
            )
        } else {
            NetStatement(
                net = record.netCalories,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
        }
        val items = remember(record) { record?.let(::scaleItemsOf).orEmpty() }
        // 집계값이 없는 옛 기록(b24 이전)은 올릴 것이 없다. 빈 저울을 그리면 0kcal로 읽힌다
        if (record == null || items.isNotEmpty()) {
            val frame = remember(items) { NetScaleStory(items).end() }
            val label = stringResource(R.string.scale_in) + " ${frame.intake} kcal, " +
                stringResource(R.string.scale_out) + " ${frame.burned} kcal"
            if (record != null && onItemClick != null) {
                Text(
                    text = stringResource(R.string.home_scale_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = net.onField,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                )
            }
            NetScale(
                frame = { frame },
                onField = true,
                onItemClick = onItemClick,
                // 태블릿·가로 화면에서 저울이 화면을 다 차지하지 않게 폭을 막는다
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().semantics { contentDescription = label }
            )
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** 하단 고정 줄: 왼쪽 버튼([side], AI)과 "오늘의 정산" */
@Composable
internal fun HomeBottomBar(onRecord: () -> Unit, side: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        side()
        Button(
            onClick = onRecord,
            shape = RoundedCornerShape(DnDimens.RadiusTile),
            modifier = Modifier.weight(1f).height(56.dp)
        ) {
            Text(text = stringResource(R.string.today_record), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/**
 * 누적 결산 한 문장과 체중 환산 (7700kcal = 1kg)
 * @param onAddGoal 오른쪽의 작은 "목표 추가". null이면 두지 않는다
 */
@Composable
internal fun TotalSentence(total: Int, days: Int, onAddGoal: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.padding(start = 20.dp, end = if (onAddGoal == null) 20.dp else 8.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (total <= 0) R.string.home_total_burned else R.string.home_total_eaten,
                    days, formatKcal(kotlin.math.abs(total))
                ),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = DnTheme.net.of(total)
            )
            Text(
                text = stringResource(
                    R.string.home_total_weight,
                    String.format(Locale.getDefault(), "%.1f", kotlin.math.abs(total) / 7700f)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onAddGoal != null) {
            TextButton(
                onClick = onAddGoal,
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = DnTheme.net.deficit)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.goal_add), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** 상단바의 아이콘 버튼. 결과 면 위라 바탕을 깔지 않는다 */
@Composable
internal fun RoundIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = DnTheme.net.onField),
        content = content
    )
}

/** 하루 목표 순칼로리. AI 질문의 사용자 정보(AiAskContext.profile)가 쓴다 */
const val DAILY_GOAL_KCAL = 500

/** 목록 막대에서 가운데 선의 자리. 더 쓴 날이 대부분이라 오른쪽을 넓게 둔다 */
private const val LEDGER_AXIS = 0.24f
private val LEDGER_DATE_WIDTH = 104.dp
private val LEDGER_KCAL_WIDTH = 50.dp

/** 막대 하나가 꽉 차는 kcal. 90퍼센타일이되 하루 목표보다 작지 않다 */
internal fun ledgerScale(records: List<DailyRecordModel>): Int {
    val sorted = records.map { kotlin.math.abs(it.netCalories) }.sorted()
    if (sorted.isEmpty()) return DAILY_GOAL_KCAL
    return sorted[(sorted.size * 9 / 10).coerceAtMost(sorted.lastIndex)].coerceAtLeast(DAILY_GOAL_KCAL)
}

/**
 * 정산 기록 한 줄이자 막대 하나. 가운데 선 오른쪽은 더 쓴 날, 왼쪽은 더 먹은 날이다.
 * 추이 차트와 목록이 같은 기록을 두 번 보여주던 것을 합쳤다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyRecordHistoryItem(
    item: DailyRecordModel,
    /** 막대가 꽉 차는 kcal ([ledgerScale]) */
    barScale: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    /** 날짜 글씨 색. 일요일·법정 공휴일=빨강, 토요일=파랑, 평일=null(기본 글색) */
    dayColor: Color? = null
) {
    val net = DnTheme.net
    val axisColor = MaterialTheme.colorScheme.onSurface
    val barColor = net.area(item.netCalories)
    val spoken = netFullText(item.netCalories)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 20.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.width(LEDGER_DATE_WIDTH)) {
            Text(
                text = monthDayText(item.date),
                style = MaterialTheme.typography.titleLarge.number(),
                color = dayColor ?: Color.Unspecified,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 40.dp).alignByBaseline()
            )
            Text(
                text = getDayOfWeekText(item.date).trim('(', ')'),
                style = MaterialTheme.typography.bodyMedium,
                color = dayColor ?: Color.Unspecified,
                maxLines = 1,
                modifier = Modifier.alignByBaseline()
            )
            if (item.hasExercise) {
                Text(
                    text = stringResource(R.string.exercise_chip),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 5.dp).alignByBaseline()
                )
            }
        }
        Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val axis = size.width * LEDGER_AXIS
            val burned = item.netCalories <= 0
            val room = if (burned) size.width - axis - 8.dp.toPx() else axis
            // 양쪽이 같은 배율이어야 길이를 견줄 수 있다. 왼쪽이 좁아 넘치는 날은 끝에서 멈춘다
            val length = (kotlin.math.abs(item.netCalories).toFloat() / barScale * (size.width - axis - 8.dp.toPx()))
                .coerceAtMost(room)
            val inset = 11.dp.toPx()
            drawRect(
                color = barColor,
                topLeft = Offset(if (burned) axis else axis - length, inset),
                size = Size(length, size.height - inset * 2)
            )
            drawRect(axisColor, Offset(axis - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
        }
        Text(
            text = formatKcal(kotlin.math.abs(item.netCalories)),
            style = MaterialTheme.typography.titleLarge.number(),
            color = net.of(item.netCalories),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(LEDGER_KCAL_WIDTH).semantics { contentDescription = spoken }
        )
    }
}

/** "8.3" 식 월.일 표기. 목록에서 연도는 월 띠가 이미 말해주므로 뺀다 */
private fun monthDayText(dateString: String): String {
    val parts = dateString.split("-")
    if (parts.size != 3) return dateString
    val m = parts[1].toIntOrNull() ?: return dateString
    val d = parts[2].toIntOrNull() ?: return dateString
    return "$m.$d"
}
