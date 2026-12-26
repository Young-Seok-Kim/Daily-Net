package com.youngs.dailynet.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.youngs.dailynet.data.local.entity.UserProfileEntity
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.local.entity.dao.UserProfileDao
import com.youngs.dailynet.data.model.AiActivity
import com.youngs.dailynet.data.model.AiAskMessage
import com.youngs.dailynet.data.model.AiAskQuota
import com.youngs.dailynet.data.model.AiAskRequest
import com.youngs.dailynet.data.model.AiScreenTypes
import com.youngs.dailynet.data.model.AiAskTurn
import com.youngs.dailynet.data.model.AiContext
import com.youngs.dailynet.data.model.AiGoal
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.data.model.AnalysisUsage
import com.youngs.dailynet.data.model.InbodyData
import com.youngs.dailynet.data.model.PeriodEvaluation
import com.youngs.dailynet.data.network.EvaluationLimitException
import com.youngs.dailynet.data.repository.PeriodEvaluationRepository
import com.youngs.dailynet.data.repository.ExercisePassRepository
import com.youngs.dailynet.data.local.entity.ExercisePassEntity
import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.data.repository.GoalRepository
import com.youngs.dailynet.util.GoalReminder
import com.youngs.dailynet.util.AiNavigation
import com.youngs.dailynet.util.PassUsage
import com.youngs.dailynet.util.EXERCISE_SUGGEST_REQUEST_MAX
import com.youngs.dailynet.util.EXERCISE_SUGGEST_SPORT_MAX
import com.youngs.dailynet.util.hasFinishedExercise
import com.youngs.dailynet.util.initialSuggestSport
import com.youngs.dailynet.util.parseExerciseSuggestion
import com.youngs.dailynet.util.RecordDirtyCheck
import com.youngs.dailynet.util.computePassUsage
import com.youngs.dailynet.ui.view.AiAskContext
import com.youngs.dailynet.ui.view.PeriodKind
import com.youngs.dailynet.ui.view.buildPeriodEvalRequest
import com.youngs.dailynet.ui.view.periodKeyOf
import com.youngs.dailynet.ui.view.recordsFingerprint
import com.youngs.dailynet.util.Constants
import com.youngs.dailynet.data.network.AnalysisLimitException
import com.youngs.dailynet.data.network.AiAskLimitException
import com.youngs.dailynet.data.network.BillingManager.Companion.PRODUCT_ID_MONTHLY
import com.youngs.dailynet.data.network.GeminiManager
import com.youngs.dailynet.data.network.PhotoLimitException
import com.youngs.dailynet.data.repository.DailyRecordRepository
import com.youngs.dailynet.data.repository.FavoriteRepository
import com.youngs.dailynet.data.repository.InbodyRepository
import com.youngs.dailynet.data.local.entity.InbodyRecordEntity
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.util.FavoriteRank
import com.youngs.dailynet.util.AnalysisEdit
import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.PreviewFood
import com.youngs.dailynet.util.PreviewLookup
import com.youngs.dailynet.util.ReportSection
import com.youngs.dailynet.util.CrashReporter
import com.youngs.dailynet.util.DailyReminder
import com.youngs.dailynet.util.MealPhoto
import com.youngs.dailynet.util.WristDoctorLauncher
import com.youngs.dailynet.ui.view.getWeekIdentifier
import com.youngs.dailynet.ui.view.DAILY_GOAL_KCAL
import com.youngs.dailynet.util.MissionBoard
import com.youngs.dailynet.util.computeMissionBoard
import com.youngs.dailynet.widget.TodayWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import androidx.annotation.StringRes
import com.youngs.dailynet.R
import com.youngs.dailynet.data.calendar.GoogleCalendarSync
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * 입력 화면의 항목 한 줄.
 * 라벨과 힌트는 언어별로 달라지므로 문자열이 아니라 리소스 ID를 들고 있는다.
 */
data class CategoryInfo(
    @StringRes val labelRes: Int,
    @StringRes val hintRes: Int,
    val fieldName: String
)

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context, // 토스트 문구를 언어에 맞게 꺼내기 위해 필요
    private val repository: DailyRecordRepository,
    private val notificationSettings: com.youngs.dailynet.data.repository.NotificationSettingsRepository,
    private val favoriteRepository: FavoriteRepository, // 입력 즐겨찾기 (분석 결과에서 자동 수집)
    private val inbodyRepository: InbodyRepository,     // 인바디 측정 이력
    private val periodEvaluationRepository: PeriodEvaluationRepository, // 주·월·연 AI 평가 저장소
    private val passRepository: ExercisePassRepository,   // 운동 이용권 (기간제·횟수권)
    private val goalRepository: GoalRepository,           // 날짜별 목표
    private val dailyRecordDao: DailyRecordDao,
    private val userProfileDao: UserProfileDao,
    val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    val billingManager: com.youngs.dailynet.data.network.BillingManager, // 👑 결제 매니저 주입
    private val adminManager: com.youngs.dailynet.util.AdminManager, // 무제한 사용자 판별
    private val geminiManager: GeminiManager, // 음식 사진 → 메뉴 텍스트 변환
    // 구독 여부는 앱이 정하지 않고 서버가 Play에 확인해서 정한다
    private val subscriptionVerifier: com.youngs.dailynet.data.network.SubscriptionVerifier,
    // 회원탈퇴는 서버가 한다. 앱이 문서만 지우면 서브컬렉션이 남아 탈퇴자 기록이 유령 문서 밑에 남는다
    private val accountWithdrawer: com.youngs.dailynet.data.network.AccountWithdrawer,
    private val calendarSync: GoogleCalendarSync // 운동 기록을 구글 캘린더에 넣는다 (설정에서 켠 경우만)
) : BaseViewModel() {

    private val UNINITIALIZED = -1 // 오늘 횟수 가져오는데 실패하면 _todayCount를 -1로 셋팅해서 다시 시도하도록 유도함

    /** 앱을 켤 때 서버와 다시 맞추는 최근 기록 범위(일). 읽기 비용이 이 숫자만큼이라 한 달 남짓으로 둔다 */
    private val RECENT_SYNC_DAYS = 45

    /** 이번 프로세스에서 최근 기록 동기화를 했는지. checkProfile이 홈 화면마다 불려서 가드가 필요하다 */
    private var recentRecordsSynced = false

    /** 저장된 기록이 없는 채로 들어와 서버에서 전체를 받는 중인지 (첫 로그인·재로그인). 홈이 로딩창을 띄운다 */
    private val _isInitialLoading = MutableStateFlow(false)
    val isInitialLoading = _isInitialLoading.asStateFlow()

    /** 로그인마다 한 번만 띄운다. 기록이 아직 없는 사용자는 홈에 올 때마다 캐시가 비어 있다 */
    private var initialLoadShown = false

    /** 연결이 느려도 로딩창으로 화면을 막아 두는 최대 시간. 넘기면 창만 닫고 받기는 계속한다 */
    private val INITIAL_LOADING_MAX_MS = 15_000L

    /** 무료 사용자의 하루 분석 횟수. 최종 판단은 서버(quota.js)가 하며 여기는 사전 확인용이다. */
    private val DAILY_FREE_ANALYSIS_LIMIT = 3

    /**
     * 서버 기준으로 오늘 무료 분석을 다 썼는지 확인하고, 로컬 값도 함께 맞춘다.
     *
     * 확인에 실패하면 **막지 않는다.** 진짜 초과라면 어차피 서버가 429로 거절하므로,
     * 통신이 안 될 때 사용자를 미리 막아버리는 쪽이 더 나쁜 실패다.
     */
    private suspend fun isOverDailyLimitOnServer(): Boolean {
        val uid = currentUserId ?: return false
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val count = (doc.getLong("todayAnalysisCount") ?: 0L).toInt()
            val date = doc.getString("lastAnalyzedDate").orEmpty()
            userProfileDao.updateAndGetLatest(count, date)
            date == today && count >= DAILY_FREE_ANALYSIS_LIMIT
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /** 기기 언어에 맞는 문구로 토스트를 띄운다. */
    private fun toast(@StringRes resId: Int, vararg args: Any) {
        showToast(context.getString(resId, *args))
    }

    /** 사진에서 메뉴를 읽는 중인 항목명. 해당 입력창에만 진행 표시를 띄우려고 둔다. */
    private val _photoProcessingField = MutableStateFlow<String?>(null)
    val photoProcessingField = _photoProcessingField.asStateFlow()

    /**
     * 찍은 음식 사진을 서버로 보내 메뉴명을 받아 입력창에 채운다.
     *
     * 결과를 확정으로 다루지 않고 **입력창 초안**으로만 넣는다. AI의 양 추정은 정확하지 않아
     * 사용자가 고칠 수 있어야 하고, 이미 적어둔 내용도 지우지 않고 뒤에 덧붙인다.
     *
     * 사진은 서버에도 기기에도 남기지 않는다. 텍스트로 바꾼 뒤 임시 파일을 지운다.
     */
    /**
     * 사진에서 메뉴를 읽어 [fieldName] 입력창에 채운다.
     *
     * 카메라는 한 장, 갤러리는 여러 장이 들어올 수 있다. 여러 장은 같은 끼니로 보고
     * 한 요청에 묶어 보낸다. 읽지 못한 사진은 빼고 나머지로 진행하되, 전부 못 읽었으면 알린다.
     */
    fun extractMealFromPhoto(uris: List<Uri>, fieldName: String) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _photoProcessingField.value = fieldName
            try {
                val encoded = withContext(Dispatchers.IO) {
                    uris.mapNotNull { MealPhoto.encodeToBase64(context, it) }
                }
                if (encoded.isEmpty()) {
                    toast(R.string.photo_read_failed)
                    return@launch
                }

                val extracted = try {
                    geminiManager.extractMealFromPhoto(encoded)
                } catch (e: PhotoLimitException) {
                    // 비용 사고 방지선(하루 수백 장)에 닿은 경우. 정상 사용에서는 닿을 일이 없지만
                    // 다시 찍어도 안 되는 상황이므로 "못 알아봤다"와 다르게 안내한다.
                    toast(R.string.photo_limit_reached)
                    return@launch
                }

                if (extracted.isNullOrBlank()) {
                    toast(R.string.photo_no_food)
                    return@launch
                }

                val current = currentFieldValue(fieldName)
                updateField(
                    fieldName,
                    if (current.isBlank()) extracted else "$current, $extracted"
                )
                toast(R.string.photo_filled)
            } finally {
                _photoProcessingField.value = null
                MealPhoto.deleteTemp(context)
            }
        }
    }

    // ── 인바디 ─────────────────────────────────────────────────

    /** 결과지 사진을 서버가 읽는 중인지. 설정의 인바디 다이얼로그가 버튼을 잠그는 데 쓴다 */
    private val _inbodyPhotoProcessing = MutableStateFlow(false)
    val inbodyPhotoProcessing = _inbodyPhotoProcessing.asStateFlow()

    /** 인바디 측정 이력. 최근 것이 앞 */
    val inbodyRecords: StateFlow<List<InbodyRecordEntity>> =
        inbodyRepository.observe()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 서버가 해석 글을 쓰는 중인 측정일. null이면 없음 */
    private val _inbodyAnalyzingFor = MutableStateFlow<String?>(null)
    val inbodyAnalyzingFor = _inbodyAnalyzingFor.asStateFlow()

    /** 계정 쪽 이력을 로컬에 맞춘다. 목록 화면에 들어올 때 부른다 */
    fun syncInbody() {
        viewModelScope.launch { inbodyRepository.sync() }
    }

    /**
     * 측정 한 건을 저장한다. 측정일이 키라 같은 날짜면 덮어쓴다.
     * 값이 바뀌면 예전 해석은 비워지고, 저장이 끝나면 해석을 새로 받는다.
     * 가장 최근 측정이면 다음 식단 분석부터 그 기초대사량이 쓰인다.
     */
    fun saveInbody(data: InbodyData, onDone: (Boolean) -> Unit) {
        if (currentUserId == null || !data.hasData || data.measuredAt.isBlank()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            try {
                inbodyRepository.save(data)
                toast(R.string.toast_inbody_saved)
                onDone(true)
                if (inbodyRepository.get(data.measuredAt)?.analysis.isNullOrBlank()) {
                    analyzeInbody(data.measuredAt)
                }
            } catch (e: Exception) {
                CrashReporter.report("saveInbody", e)
                toast(R.string.toast_inbody_save_failed, e.message.orEmpty())
                onDone(false)
            }
        }
    }

    /** 디버그 전용: 추이 화면 확인용 더미 측정을 기기에만 넣는다 */
    fun insertInbodyDummy() {
        viewModelScope.launch { inbodyRepository.insertDummy() }
    }

    fun clearInbodyDummy() {
        viewModelScope.launch { inbodyRepository.clearDummy() }
    }

    fun deleteInbody(measuredAt: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                inbodyRepository.delete(measuredAt)
                toast(R.string.toast_inbody_cleared)
                onDone(true)
            } catch (e: Exception) {
                CrashReporter.report("deleteInbody", e)
                toast(R.string.toast_inbody_save_failed, e.message.orEmpty())
                onDone(false)
            }
        }
    }

    /**
     * 측정 한 건을 서버가 해석한 글을 받아 그 측정에 둔다.
     * 저장 직후 자동으로 돌고, 화면의 "다시 해석 받기"로도 부른다. 분석 횟수는 소모하지 않는다.
     */
    fun analyzeInbody(measuredAt: String) {
        if (currentUserId == null || measuredAt.isBlank()) return
        if (_inbodyAnalyzingFor.value != null) return
        viewModelScope.launch {
            _inbodyAnalyzingFor.value = measuredAt
            try {
                val profile = userProfileDao.getProfile() ?: return@launch
                val data = inbodyRepository.get(measuredAt) ?: return@launch
                if (!data.hasData) return@launch

                val result = geminiManager.analyzeInbody(profile, data, dailyRecordDao.getLatestWeight() ?: 0f)
                if (result == null) {
                    toast(R.string.toast_inbody_analysis_failed)
                    return@launch
                }
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                // 구조가 비어 있으면(모델이 전부 비움) 글만 두고 구조는 null — 화면이 글로 그린다
                inbodyRepository.setAnalysis(measuredAt, result.text, today, result.detail?.takeIf { it.isRenderable })
            } catch (e: Exception) {
                CrashReporter.report("analyzeInbody", e)
                toast(R.string.toast_inbody_analysis_failed)
            } finally {
                _inbodyAnalyzingFor.value = null
            }
        }
    }

    /**
     * 결과지 사진에서 숫자를 읽어 [onResult]로 돌려준다. 바로 저장하지 않는다 —
     * 다이얼로그 칸에 채워 사용자가 확인한 뒤 저장한다. 못 읽었으면 null.
     */
    fun extractInbodyFromPhoto(uri: Uri, onResult: (InbodyData?) -> Unit) {
        viewModelScope.launch {
            _inbodyPhotoProcessing.value = true
            try {
                val encoded = withContext(Dispatchers.IO) { MealPhoto.encodeToBase64(context, uri) }
                if (encoded == null) {
                    toast(R.string.photo_read_failed)
                    onResult(null)
                    return@launch
                }
                val result = try {
                    geminiManager.extractInbodyFromPhoto(encoded)
                } catch (e: PhotoLimitException) {
                    toast(R.string.photo_limit_reached)
                    onResult(null)
                    return@launch
                }
                toast(if (result == null) R.string.inbody_photo_not_found else R.string.inbody_photo_filled)
                onResult(result)
            } finally {
                _inbodyPhotoProcessing.value = false
                MealPhoto.deleteTemp(context)
            }
        }
    }

    private fun currentFieldValue(fieldName: String): String = with(_uiState.value) {
        when (fieldName) {
            "breakfast" -> breakfast
            "lunch" -> lunch
            "dinner" -> dinner
            "snack" -> snack
            else -> ""
        }
    }

    init {
        billingManager.onPurchaseSuccess = { purchase ->
            // 구매 토큰을 서버에 넘겨 검증받는다. 앱이 구독 여부를 직접 기록하지 않는다.
            updateSubscriptionStatus(purchase.purchaseToken)
        }
        observeTodayRecordForWidget()
        // 이 기능이 생기기 전에 쌓인 분석 결과로 즐겨찾기를 한 번 채운다 (이미 채웠으면 바로 끝난다)
        viewModelScope.launch { favoriteRepository.backfillIfNeeded() }
    }

    /**
     * 오늘 순칼로리가 바뀌면 홈 화면 위젯을 다시 그린다.
     *
     * 갱신 지점을 손으로 골라 심는 방식(분석 완료 / 삭제 / 동기화 …)을 쓰지 않는 이유는,
     * 한 군데만 빠져도 위젯이 자체 갱신 주기인 30분 동안 옛 값을 보여주기 때문이다.
     * 실제로 위젯을 붙인 직후 로그인 동기화가 뒤늦게 끝나면서, 정산을 마친 날인데도
     * "정산 전"이 그대로 남는 문제가 있었다.
     *
     * 그래서 지점을 세지 않고 Room을 구독한다. 기록이 어떤 경로로 바뀌든
     * (분석 · 삭제 · 서버 동기화 · 전체 삭제) 여기로 들어온다.
     * 값이 실제로 달라졌을 때만 갱신하므로 목록이 갱신될 때마다 위젯을 건드리지는 않는다.
     */
    private fun observeTodayRecordForWidget() = viewModelScope.launch {
        dailyRecordDao.getAllDailyRecordRoomFlow()
            .map { records ->
                // 날짜가 바뀐 뒤에도 맞게 여기서 다시 구한다.
                // 앱을 켜둔 채 자정을 넘겨도 위젯은 그날 값을 따라가야 한다.
                val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                records.firstOrNull { it.date == currentDate }
                    ?.takeIf { it.finalized }
                    ?.netCalories
            }
            .distinctUntilChanged()
            .collect { TodayWidget.refresh(context) }
    }

    val mainListState = LazyListState()

    // 몸무게 추이 차트의 가로 스크롤 위치 (상세 화면에 갔다 돌아와도 보던 구간이 유지되도록).
    // 그래프 → 정산 상세 → 뒤로가기로 돌아와도 보던 구간이 그대로 남는다.
    val weightChartState = LazyListState()

    // 위 스크롤을 어느 기준 날짜에 맞춰뒀는지. 기준일이 바뀔 때만 다시 맞춘다.
    // (돌아올 때마다 다시 맞추면 사용자가 옮겨둔 위치가 날아간다)
    var weightChartFocusedDate: String? = null

    // 월 정산 화면의 달별 세로 스크롤 위치. 거기서 어떤 날을 눌러 상세로 갔다 돌아와도,
    // 옆 달로 넘겼다 돌아와도 보던 자리가 그대로 남도록 화면 밖(ViewModel)에 둔다.
    // 목록에서 다른 달을 새로 열면 비운다.
    val monthReportScrollStates = mutableMapOf<String, ScrollState>()

    // 월 정산 화면을 목록에서 어느 달로 열었는지. 같은 달로 다시 그려지면 "상세에서 돌아옴"으로 본다.
    var monthReportEntryMonth: String? = null

    // 좌우로 넘겨 지금 보고 있는 달. 상세에서 돌아올 때 이 달로 돌아간다.
    var monthReportShownMonth: String? = null

    // 목록에서 펼쳐둔 주차·달.
    //
    // 화면을 옮기면 MainScreen이 구성에서 빠져 remember로 들고 있던 값이 사라진다.
    // 그러면 상세에 갔다 돌아왔을 때 펼쳐둔 패널이 전부 접혀서, 스크롤 위치가 남아 있어도
    // 화면은 아까와 다른 모습이 된다. 스크롤 위치와 같은 이유로 여기에 둔다.
    var expandedWeeks by mutableStateOf(setOf<Int>())
    var expandedMonths by mutableStateOf(setOf<String>())
    var expandedYears by mutableStateOf(setOf<String>())

    // ── 정산 목록 구분선 표시 설정 ─────────────────────────────────
    // 주·월·연 구분선을 목록에 보일지. 설정 화면의 스위치가 바꾸고, 목록이 바로 따라간다.
    private val prefs
        get() = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    var showWeekDivider by mutableStateOf(prefs.getBoolean(Constants.KEY_SHOW_WEEK_DIVIDER, true))
        private set
    var showMonthDivider by mutableStateOf(prefs.getBoolean(Constants.KEY_SHOW_MONTH_DIVIDER, true))
        private set
    var showYearDivider by mutableStateOf(prefs.getBoolean(Constants.KEY_SHOW_YEAR_DIVIDER, true))
        private set

    fun setDividerShown(kind: PeriodKind, shown: Boolean) {
        val key = when (kind) {
            PeriodKind.WEEK -> Constants.KEY_SHOW_WEEK_DIVIDER
            PeriodKind.MONTH -> Constants.KEY_SHOW_MONTH_DIVIDER
            PeriodKind.YEAR -> Constants.KEY_SHOW_YEAR_DIVIDER
        }
        prefs.edit().putBoolean(key, shown).apply()
        when (kind) {
            PeriodKind.WEEK -> showWeekDivider = shown
            PeriodKind.MONTH -> showMonthDivider = shown
            PeriodKind.YEAR -> showYearDivider = shown
        }
    }

    // ── 표시 기간 ─────────────────────────────────────────────────
    // 설정에서 켜면 목록·그래프·주/월/연 요약·정산 화면이 이 기간의 기록만 본다.
    // 종료일을 비우면 오늘까지다. 다이어트를 다시 시작한 날부터만 보고 싶을 때 쓴다.
    // Room의 기록 자체는 그대로고(allDailyRecord), 화면이 보는 쪽(visibleRecords)만 거른다.
    data class DateRange(
        val enabled: Boolean = false,
        /** yyyy-MM-dd. 비어 있으면 가입일부터 ([defaultStartDate]) */
        val start: String = "",
        /** yyyy-MM-dd. 비어 있으면 오늘까지 */
        val end: String = ""
    ) {
        val active: Boolean get() = enabled
    }

    /** 시작일을 고르지 않았을 때 쓰는 날 = 가입일. 프로필이 아직 없으면 빈 문자열(하한 없음) */
    fun defaultStartDate(): String {
        val createdAt = userProfile.value?.createdAt ?: return ""
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(createdAt))
    }

    private val _dateRange = MutableStateFlow(
        DateRange(
            enabled = prefs.getBoolean(Constants.KEY_RANGE_ENABLED, false),
            start = prefs.getString(Constants.KEY_RANGE_START, "").orEmpty(),
            end = prefs.getString(Constants.KEY_RANGE_END, "").orEmpty()
        )
    )
    val dateRange = _dateRange.asStateFlow()

    fun setDateRange(range: DateRange) {
        prefs.edit()
            .putBoolean(Constants.KEY_RANGE_ENABLED, range.enabled)
            .putString(Constants.KEY_RANGE_START, range.start)
            .putString(Constants.KEY_RANGE_END, range.end)
            .apply()
        _dateRange.value = range
    }

    /** 기간 설정이 꺼져 있거나 비어 있으면 그대로, 아니면 날짜가 [start, end(없으면 오늘)] 안인 것만 */
    private fun filterByDateRange(list: List<DailyRecordModel>, range: DateRange): List<DailyRecordModel> {
        if (!range.active) return list
        val start = range.start.ifBlank { defaultStartDate() }
        val end = range.end.ifBlank { today }
        return list.filter { (start.isBlank() || it.date >= start) && it.date <= end }
    }

    // ── 주·월·연 AI 평가 ──────────────────────────────────────────
    // 키는 periodKeyOf ("week-202646" 등). 패널이 처음 보일 때 Firestore에서 한 번 읽어 채우고,
    // "AI 평가 받기"를 누르면 서버에 받아 저장한 뒤 여기도 갱신한다.
    private val _periodEvaluations = MutableStateFlow<Map<String, PeriodEvaluation>>(emptyMap())
    val periodEvaluations = _periodEvaluations.asStateFlow()

    /** 지금 서버에 평가를 받고 있는 키. 같은 기간을 두 번 누르지 못하게 하고 카드에 진행 표시를 띄운다 */
    private val _evaluatingPeriods = MutableStateFlow<Set<String>>(emptySet())
    val evaluatingPeriods = _evaluatingPeriods.asStateFlow()

    /** Firestore에서 읽기를 시도한 키. 패널을 접었다 펴도 다시 읽지 않는다 */
    private val loadedEvaluationKeys = mutableSetOf<String>()

    fun loadPeriodEvaluation(key: String) {
        if (currentUserId == null) return
        if (!loadedEvaluationKeys.add(key)) return
        viewModelScope.launch {
            val saved = periodEvaluationRepository.get(key) ?: return@launch
            _periodEvaluations.update { it + (key to saved) }
        }
    }

    /**
     * 그 기간의 기록을 서버에 보내 AI 평가를 받고 저장한다.
     *
     * 저장할 때 기록의 지문([recordsFingerprint])을 같이 둔다. 나중에 기록이 바뀌면 카드가
     * "그 뒤로 기록이 바뀌었습니다"를 띄우고, 다시 받는 건 사용자가 누를 때만이다.
     */
    fun evaluatePeriod(kind: PeriodKind, label: String, title: String, records: List<DailyRecordModel>) {
        if (currentUserId == null || records.isEmpty()) return
        val key = periodKeyOf(kind, label)
        if (key in _evaluatingPeriods.value) return

        viewModelScope.launch {
            _evaluatingPeriods.update { it + key }
            try {
                val profile = userProfileDao.getProfile()
                if (profile == null) {
                    toast(R.string.toast_period_eval_failed)
                    return@launch
                }
                val inbody = inbodyRepository.latest()?.takeIf { it.hasData }
                val fallbackWeight = allDailyRecord.value.firstOrNull { it.weight > 0f }?.weight
                    ?: profile.initialWeight
                val request = buildPeriodEvalRequest(
                    kind = kind,
                    label = label,
                    title = title,
                    records = records,
                    profile = profile,
                    inbody = inbody,
                    today = today,
                    fallbackWeight = fallbackWeight
                )

                val result = geminiManager.evaluatePeriod(request)
                if (result == null) {
                    toast(R.string.toast_period_eval_failed)
                    return@launch
                }
                val saved = result.copy(
                    evaluatedAt = today,
                    fingerprint = recordsFingerprint(records),
                    recordDays = records.size
                )
                _periodEvaluations.update { it + (key to saved) }
                loadedEvaluationKeys.add(key)
                runCatching { periodEvaluationRepository.save(key, saved) }
                    .onFailure { CrashReporter.report("evaluatePeriod:save", it) }
            } catch (e: EvaluationLimitException) {
                toast(R.string.toast_period_eval_limit)
            } catch (e: Exception) {
                CrashReporter.report("evaluatePeriod", e)
                toast(R.string.toast_period_eval_failed)
            } finally {
                _evaluatingPeriods.update { it - key }
            }
        }
    }

    private val _isPagingLoading = MutableStateFlow(false)
    val isPagingLoading = _isPagingLoading.asStateFlow()

    // ── 전역 AI 질문 (조회 화면 우하단 AI 버튼) ──────────────────────────
    //
    // 대화는 **세션 안에서만** 남긴다. 서버·DB에 저장하지 않고 앱을 끄면 사라진다.
    // 화면을 옮겨도 말풍선이 유지되도록 ViewModel에 두었다(화면은 다시 그려지지만 ViewModel은 남는다).
    private val _aiMessages = MutableStateFlow<List<AiAskMessage>>(emptyList())
    val aiMessages = _aiMessages.asStateFlow()

    /** 답을 기다리는 중. 입력창·전송·추천 질문을 잠그고 말풍선에 진행 표시를 띄운다 */
    private val _aiAsking = MutableStateFlow(false)
    val aiAsking = _aiAsking.asStateFlow()

    /** 오늘 남은 무료 질문. 서버가 숫자를 준 경우에만 생긴다(무료/구독 구분이 있을 때) */
    private val _aiQuota = MutableStateFlow<AiAskQuota?>(null)
    val aiQuota = _aiQuota.asStateFlow()

    /**
     * AI 말풍선의 이동 버튼이 눌렸다. 화면 전환은 MainActivity만 할 수 있어서(ScreenEntry가 거기 있다)
     * 여기 올려 두면 MainActivity가 받아 이동하고 [consumeAiNavigation]으로 비운다.
     * 시트는 어느 화면에나 떠 있을 수 있으므로 콜백을 화면마다 내려보내는 대신 한 통로로 모았다.
     */
    private val _aiNavigation = MutableStateFlow<AiNavigation.Target?>(null)
    val aiNavigation = _aiNavigation.asStateFlow()

    fun requestAiNavigation(screen: String, arg: String?) {
        _aiNavigation.value = AiNavigation.Target(screen, arg)
    }

    fun consumeAiNavigation() {
        _aiNavigation.value = null
    }

    /** 마지막 질문 한 번. 실패한 뒤 "다시 시도"가 같은 화면·같은 질문을 그대로 다시 보낸다 */
    private data class AiAskCall(
        val screenType: String,
        val screenTitle: String,
        val contextData: String,
        val question: String
    )

    private var lastAiAsk: AiAskCall? = null

    /**
     * 지금 보고 있는 화면에 대해 묻는다.
     *
     * @param contextData 화면이 보여주는 값의 요약 (ui/view/AiAskContext)
     */
    fun askAiQuestion(screenType: String, screenTitle: String, contextData: String, question: String) {
        val text = question.trim()
        if (text.isEmpty() || _aiAsking.value) return
        val call = AiAskCall(screenType, screenTitle, contextData, text)
        lastAiAsk = call
        sendAiAsk(call, appendUser = true)
    }

    /** 마지막 질문을 다시 보낸다. 실패 안내 말풍선은 지우고 질문은 그대로 둔다 */
    fun retryAiAsk() {
        val call = lastAiAsk ?: return
        if (_aiAsking.value) return
        _aiMessages.update { list -> list.filterNot { it.error } }
        sendAiAsk(call, appendUser = false)
    }

    /**
     * 지난 대화를 서버 형식으로. 오류 말풍선은 대화가 아니므로 뺐다.
     * 서버도 6개까지만 쓰지만, 토큰을 아끼려고 여기서 먼저 자른다.
     */
    private fun aiHistory(): List<AiAskTurn> = _aiMessages.value
        .filterNot { it.error }
        .takeLast(AiScreenTypes.HISTORY_MESSAGES)
        .map { AiAskTurn(role = if (it.fromUser) "user" else "assistant", text = it.text) }

    private suspend fun buildAiAskRequest(call: AiAskCall, history: List<AiAskTurn>): AiAskRequest {
        // 최근 30일(하루 줄)과 그 이전 전부(압축 줄)를 화면과 무관하게 항상 같이 보낸다. Room에 다 있어
        // 서버가 저장소를 읽을 필요가 없다. allDailyRecord는 구독 화면이 없으면 비어 있을 수 있어 Flow에서
        // 직접 한 번 읽는다. 실패해도 질문은 보낸다
        val profile = userProfileDao.getProfile()
        val blocks = runCatching {
            val records = repository.getAllDailyRecordRoom().first()
            val today = java.time.LocalDate.now().toString()
            val latestInbody = inbodyRepository.observe().first().filterNot { it.isDummy }.maxByOrNull { it.measuredAt }
            val passes = passRepository.observe().first().map { computePassUsage(it, records, today) }
            Triple(
                AiAskContext.recentDays(records, today, call.contextData),
                AiAskContext.olderDays(records, today),
                AiAskContext.profile(profile, latestInbody, passes, today, goalRepository.observe().first())
            )
        }.getOrNull()
        return AiAskRequest(
            language = Locale.getDefault().toLanguageTag(),
            timeZone = java.util.TimeZone.getDefault().id,
            screenType = call.screenType,
            screenTitle = call.screenTitle,
            contextData = call.contextData,
            recentData = blocks?.first,
            olderData = blocks?.second,
            profileData = blocks?.third,
            // 설정의 목표·활동량·메모. 다른 AI 호출과 같은 기준을 쓴다
            aiContext = AiContext.of(profile),
            question = call.question,
            history = history
        )
    }

    // ── 운동 추천 (운동 칸 아래 "뭐 하지?") ───────────────────────────────
    // 새 서버 함수 없이 AI 질문(askAiCoach)에 정해진 꼴로 물어 줄 단위로 가른다 (util/ExerciseSuggest.kt).
    // 대화가 아니므로 AI 시트의 말풍선에는 남기지 않는다.
    //
    // 적은 종목·요구사항과 고른 항목은 시트를 닫았다 다시 열어도 남도록 여기 둔다.
    // 시트 안의 remember에 두면 실수로 닫히는 순간 받아 둔 추천과 적던 내용이 사라졌다.
    data class ExerciseSuggestState(
        val loading: Boolean = false,
        val reason: String = "",
        val items: List<String> = emptyList(),
        val error: String? = null,
        val sport: String = "",
        val extra: Boolean = false,
        val request: String = "",
        val picked: Set<String> = emptySet(),
        /** 입력값을 어느 날에 맞춰 시작했는지. 날이 바뀌면 지난 입력을 비운다 */
        val date: String = "",
        /** 이미 한 번 열어 적던 내용이 있으면 운동 칸 내용으로 덮지 않는다 */
        val opened: Boolean = false
    )

    private val _exerciseSuggest = MutableStateFlow(ExerciseSuggestState())
    val exerciseSuggest = _exerciseSuggest.asStateFlow()

    /**
     * 운동 추천 시트를 연다. 같은 날 이미 열어 적던 내용이 있으면 그대로 이어서 쓰고,
     * 처음 열거나 날이 바뀐 뒤면 운동 칸 내용으로 종목·모드를 채운다. 받는 중이면 건드리지 않는다.
     */
    fun openExerciseSuggest(date: String, exercise: String) {
        val cur = _exerciseSuggest.value
        if (cur.loading || (cur.opened && cur.date == date)) return
        _exerciseSuggest.value = ExerciseSuggestState(
            date = date,
            opened = true,
            sport = initialSuggestSport(exercise),
            extra = hasFinishedExercise(exercise)
        )
    }

    fun updateExerciseSuggestSport(text: String) {
        _exerciseSuggest.update { it.copy(sport = text.take(EXERCISE_SUGGEST_SPORT_MAX)) }
    }

    fun updateExerciseSuggestRequest(text: String) {
        _exerciseSuggest.update { it.copy(request = text.take(EXERCISE_SUGGEST_REQUEST_MAX)) }
    }

    fun setExerciseSuggestExtra(extra: Boolean) {
        _exerciseSuggest.update { it.copy(extra = extra) }
    }

    fun setExerciseSuggestPicked(item: String, picked: Boolean) {
        _exerciseSuggest.update {
            it.copy(picked = if (picked) it.picked + item else it.picked - item)
        }
    }

    /**
     * @param sport 하려는 종목. 비면 AI가 고른다
     * @param done 이미 한 운동. 있으면 그것을 보완할 추가 운동을 묻는다
     * @param request 사용자가 적은 요구사항(시간·장소·아픈 곳 등). 비어도 된다
     */
    fun suggestExercise(sport: String, done: String, request: String, contextData: String) {
        if (_exerciseSuggest.value.loading) return
        // 적어 둔 종목·요구사항은 남기고 지난 결과만 비운다
        _exerciseSuggest.update {
            it.copy(loading = true, reason = "", items = emptyList(), picked = emptySet(), error = null)
        }
        viewModelScope.launch {
            try {
                val sportText = sport.ifBlank { context.getString(R.string.suggest_q_any_sport) }
                val goal = if (done.isBlank()) context.getString(R.string.suggest_q_main, sportText)
                else context.getString(R.string.suggest_q_extra, done.take(80), sportText)
                val call = AiAskCall(
                    screenType = AiScreenTypes.DAILY_RECORD,
                    screenTitle = context.getString(R.string.suggest_title),
                    contextData = contextData,
                    question = listOf(
                        goal,
                        if (request.isBlank()) "" else context.getString(R.string.suggest_q_request, request),
                        context.getString(R.string.suggest_q_format)
                    ).filter { it.isNotEmpty() }.joinToString(" ").take(AiScreenTypes.MAX_QUESTION)
                )
                val reply = geminiManager.askAiCoach(buildAiAskRequest(call, emptyList()))
                val parsed = reply?.let { parseExerciseSuggestion(it.answer) }
                if (reply != null) {
                    _aiQuota.value = reply.remainingFreeCount?.let { AiAskQuota(remaining = it, limit = reply.limit ?: 0) }
                }
                _exerciseSuggest.update { cur ->
                    if (parsed == null || (parsed.items.isEmpty() && parsed.reason.isBlank())) {
                        cur.copy(loading = false, error = context.getString(R.string.ai_ask_error))
                    } else {
                        // 추천이 새로 오면 전부 고른 상태에서 시작한다
                        cur.copy(
                            loading = false,
                            error = null,
                            reason = parsed.reason,
                            items = parsed.items,
                            picked = parsed.items.toSet()
                        )
                    }
                }
            } catch (e: AiAskLimitException) {
                _exerciseSuggest.update {
                    it.copy(loading = false, error = context.getString(R.string.ai_ask_limit))
                }
            } catch (e: Exception) {
                CrashReporter.report("suggestExercise", e)
                _exerciseSuggest.update {
                    it.copy(loading = false, error = context.getString(R.string.ai_ask_error))
                }
            }
        }
    }

    // ── 미리보기에 직접 적은 운동·음식 ─────────────────────────────
    // 한 번 물어본 값은 시트를 닫았다 열어도 남긴다. 같은 걸 또 물어 질문 횟수를 쓰지 않게 한다.
    data class PreviewLookupState(
        val sports: List<NetPreview.Sport> = emptyList(),
        val foods: List<PreviewFood> = emptyList(),
        val loadingSport: Boolean = false,
        val loadingFood: Boolean = false,
        val sportError: String? = null,
        val foodError: String? = null
    ) {
        val loading: Boolean get() = loadingSport || loadingFood
    }

    private val _previewLookup = MutableStateFlow(PreviewLookupState())
    val previewLookup = _previewLookup.asStateFlow()

    /** 처음 보는 운동의 강도를 AI에 묻는다. AI 질문 1회를 쓰므로 단추를 눌렀을 때만 부른다 */
    fun lookupPreviewSport(name: String, onDone: (NetPreview.Sport) -> Unit) {
        if (_previewLookup.value.loading) return
        _previewLookup.update { it.copy(loadingSport = true, sportError = null) }
        viewModelScope.launch {
            val (mets, error) = askPreview(PreviewLookup.sportQuestion(name), PreviewLookup::parseMets)
            val sport = mets?.let { NetPreview.Sport(name, it) }
            _previewLookup.update {
                it.copy(loadingSport = false, sportError = error, sports = listOfNotNull(sport) + it.sports)
            }
            sport?.let(onDone)
        }
    }

    /** 처음 보는 음식의 열량을 AI에 묻는다. AI 질문 1회를 쓴다 */
    fun lookupPreviewFood(name: String, onDone: (PreviewFood) -> Unit) {
        if (_previewLookup.value.loading) return
        _previewLookup.update { it.copy(loadingFood = true, foodError = null) }
        viewModelScope.launch {
            val (kcal, error) = askPreview(PreviewLookup.foodQuestion(name), PreviewLookup::parseKcal)
            val food = kcal?.let { PreviewFood(name, it) }
            _previewLookup.update {
                it.copy(loadingFood = false, foodError = error, foods = listOfNotNull(food) + it.foods)
            }
            food?.let(onDone)
        }
    }

    /** 값 또는 사용자에게 보일 오류 문구. 답이 왔는데 못 읽은 것과 통신 실패는 안내가 다르다 */
    private suspend fun <T : Any> askPreview(question: String, parse: (String) -> T?): Pair<T?, String?> = try {
        val call = AiAskCall(
            screenType = AiScreenTypes.DAILY_RECORD,
            screenTitle = context.getString(R.string.preview_title),
            contextData = "",
            question = question.take(AiScreenTypes.MAX_QUESTION)
        )
        val reply = geminiManager.askAiCoach(buildAiAskRequest(call, emptyList()))
        if (reply == null) {
            null to context.getString(R.string.ai_ask_error)
        } else {
            _aiQuota.value = reply.remainingFreeCount?.let { AiAskQuota(remaining = it, limit = reply.limit ?: 0) }
            val value = parse(reply.answer)
            value to if (value == null) context.getString(R.string.preview_ask_unknown) else null
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: AiAskLimitException) {
        null to context.getString(R.string.ai_ask_limit)
    } catch (e: Exception) {
        CrashReporter.report("previewLookup", e)
        null to context.getString(R.string.ai_ask_error)
    }

    /** 고른 추천을 그 날짜의 운동 목표 하나로 저장한다 */
    fun saveExerciseGoal(date: String, items: List<String>) {
        if (items.isEmpty()) return
        saveGoal(
            GoalEntity(
                id = java.util.UUID.randomUUID().toString(),
                kind = GoalEntity.KIND_EXERCISE,
                text = items.joinToString(", ").take(GoalEntity.MAX_TEXT),
                date = date
            )
        )
        toast(R.string.suggest_goal_saved, date)
    }

    private fun sendAiAsk(call: AiAskCall, appendUser: Boolean) {
        // 방금 넣은 질문을 history에 또 넣지 않도록 보내기 전 목록으로 만든다
        val history = aiHistory().let { turns ->
            // 다시 보내는 경우에는 같은 질문이 목록 끝에 이미 있다. 그걸 history와 [질문]에 두 번 넣으면
            // 모델이 같은 말을 두 번 받는다
            if (!appendUser && turns.lastOrNull()?.role == "user") turns.dropLast(1) else turns
        }
        if (appendUser) {
            _aiMessages.update { it + AiAskMessage(text = call.question, fromUser = true) }
        }
        viewModelScope.launch {
            _aiAsking.value = true
            try {
                val reply = geminiManager.askAiCoach(buildAiAskRequest(call, history))
                if (reply == null) {
                    _aiMessages.update { it + aiError() }
                } else {
                    _aiMessages.update {
                        it + AiAskMessage(
                            text = reply.answer,
                            fromUser = false,
                            navigateTo = reply.navigateTo?.takeIf { s -> s.isNotBlank() },
                            navigateArg = reply.navigateArg?.takeIf { s -> s.isNotBlank() }
                        )
                    }
                    // 서버가 남은 횟수를 안 주면(무료 개방·구독자) 이전 값도 지운다
                    _aiQuota.value = reply.remainingFreeCount?.let { remaining ->
                        AiAskQuota(remaining = remaining, limit = reply.limit ?: 0)
                    }
                }
            } catch (e: AiAskLimitException) {
                // 남은 횟수 줄은 건드리지 않는다. 무료 개방 중에는 그 줄이 없는 것이 맞고,
                // 유료 정책에서는 바로 앞 응답의 숫자를 그대로 두는 편이 "0/0"보다 낫다
                _aiMessages.update { it + AiAskMessage(text = context.getString(R.string.ai_ask_limit), fromUser = false, error = true) }
            } catch (e: Exception) {
                CrashReporter.report("askAiCoach", e)
                _aiMessages.update { it + aiError() }
            } finally {
                _aiAsking.value = false
            }
        }
    }

    private fun aiError(): AiAskMessage =
        AiAskMessage(text = context.getString(R.string.ai_ask_error), fromUser = false, error = true)


    val isLastPageReached: Boolean
        get() = repository.isLastPageReached

    private val _isMale = MutableStateFlow(true)
    val isMale = _isMale.asStateFlow()

    private val _isLoggingOut = MutableStateFlow(false)
    val isLoggingOut = _isLoggingOut.asStateFlow() // 외부에서는 읽기만 가능

    /** 체중 칸이 비었을 때 회색으로 보여줄 체중. 안 적으면 이 값으로 계산하고, 기록에는 남기지 않는다. 0이면 없음 */
    private val _weightHint = MutableStateFlow(0f)
    val weightHint = _weightHint.asStateFlow()

    fun setGender(isMale: Boolean) {
        _isMale.value = isMale
    }

    var showProfileDialog by mutableStateOf(false)
        private set

    /**
     * 가입(온보딩) 2단계 — AI 분석 참고 정보 시트를 띄울지.
     *
     * 1단계 신체 정보가 **서버와 로컬에 다 쓰인 뒤에만** 켜진다([saveInitialProfile]).
     * 그래서 2단계에서 앱을 끄거나 건너뛰어도 필수 정보는 남고, 다시 켰을 때 1단계가 또 뜨지 않는다.
     */
    var showAiContextSetupDialog by mutableStateOf(false)
        private set

    private val currentUserId: String?
        get() = auth.currentUser?.uid


    /** 부를 때마다 구한다. 만들 때 굳혀 두면 앱을 켠 채 자정을 넘겼을 때 어제가 오늘로 남는다 */
    private val today: String get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /** 화면에서 "오늘 날짜인지" 판별할 수 있도록 노출 */
    val todayDate: String get() = today

    // 방금 분석을 마친 결과인지 (화면에서 완료 연출 트리거로 사용)
    private val _shouldStreamResult = MutableStateFlow(false)
    val shouldStreamResult = _shouldStreamResult.asStateFlow()
    fun onResultStreamed() { _shouldStreamResult.value = false }

    /**
     * Health Connect에서 읽어온 날짜별 걸음 수 캐시 (yyyy-MM-dd → 걸음 수).
     * prepareDailyRecordData()가 uiState를 통째로 갈아끼우면서 자동 기입된 값을 지워버리는 문제가 있어,
     * 읽어둔 값을 여기에 들고 있다가 데이터 로드가 끝난 뒤 다시 반영한다.
     */
    private val autoStepsByDate = mutableMapOf<String, Int>()

    /**
     * 정산 데이터 로드가 끝날 때마다 증가한다.
     * 화면(DailyRecordScreen)은 이 값을 key로 걸음수를 다시 읽어 반영한다.
     */
    private val _recordLoadToken = MutableStateFlow(0)
    val recordLoadToken = _recordLoadToken.asStateFlow()

    /**
     * Health Connect에서 읽은 걸음 수를 화면에 반영한다.
     *
     * 날짜별로 규칙이 다르다.
     * - 오늘: 하루 종일 값이 늘어나므로 열 때마다 최신 걸음으로 갱신
     * - 과거: 이미 끝난 날이라 저장된 값이 정답. **비어 있을 때만** 채운다
     * - 공통: 사용자가 직접 입력한 값(stepsManual=true)은 건드리지 않는다
     *
     * @param force 새로고침 버튼으로 명시적으로 요청한 경우. 위 조건을 모두 무시하고 덮어쓴다.
     */
    fun applyAutoSteps(date: String, steps: Int, force: Boolean = false) {
        autoStepsByDate[date] = steps

        val current = _uiState.value
        // 화면이 이미 다른 날짜로 넘어갔거나 분석 중이면 반영하지 않는다
        if (current.date != date || current.analyzing) return

        when {
            // 새로고침 버튼: 손으로 넣은 값도 실제 걸음 수로 되돌린다
            force -> _uiState.update { it.copy(steps = steps, stepsManual = false) }
            current.stepsManual -> return
            date == today -> _uiState.update { it.copy(steps = steps) }
            // 과거 날짜는 비어 있을 때만 채운다 (저장된 값을 덮어쓰지 않도록)
            current.steps == 0 -> _uiState.update { it.copy(steps = steps) }
        }
    }

    fun saveInitialProfile(
        googleName: String,
        height: Float,
        weight: Float,
        isMale: Boolean,
        birthDate: String
    ) {
        val uid = currentUserId ?: return

        viewModelScope.launch {
            try {
                val timestamp = System.currentTimeMillis()

                val serverProfile = mapOf(
                    "googleName" to googleName,
                    "email" to auth.currentUser?.email.orEmpty(),
                    "height" to height,
                    "initialWeight" to weight,
                    "isMale" to isMale,
                    "birthDate" to birthDate,
                    // 분석 횟수와 구독 여부는 서버가 관리한다.
                    // 여기서 초기값을 쓰면 앱이 그 필드를 쓸 수 있어야 하고, 그러면
                    // 결제 없이 isSubscribed를 true로 바꾸는 우회가 열린다.
                    // 값이 없어도 서버는 0으로, 앱은 false로 읽으므로 문제 없다.
                    "profileCompleted" to true
                )
                // createdAt은 markSignedUp이 최초 로그인 시각으로 이미 넣어뒀다.
                // 여기서 다시 쓰면 "가입일시"가 "입력 완료 시각"으로 밀리므로 merge로 보존한다.
                firestore.collection("users").document(uid)
                    .set(serverProfile, SetOptions.merge())
                    .await()

                userProfileDao.insertProfile(
                    UserProfileEntity(
                        email = auth.currentUser?.email.orEmpty(),
                        height = height,
                        initialWeight = weight,
                        isMale = isMale,
                        birthDate = birthDate,
                        createdAt = timestamp,
                        isSubscribed = false
                    )
                )

                _isMale.value = isMale
                showProfileDialog = false
                _uiState.update { it.copy(weight = weight) }
                // 1단계를 저장했으니 바로 2단계(AI 분석 참고 정보)로 넘어간다.
                // 저장에 실패하면 여기까지 오지 않으므로 1단계가 그대로 열려 있다
                showAiContextSetupDialog = true
            } catch (e: Exception) {
                e.printStackTrace()
                toast(R.string.toast_profile_save_failed, e.message.orEmpty())

            }
        }
    }

    /** 프로필 수정 화면에서 현재 값을 보여주기 위한 관찰용 스트림 */
    val userProfile = userProfileDao.getProfileFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /**
     * 가입 때 입력한 신체 정보(키 / 시작 몸무게 / 성별 / 생년월일)를 수정한다.
     *
     * 서버에는 set() 대신 update()를 쓴다. set()으로 덮으면 구독 여부(isSubscribed)나
     * 오늘 분석 횟수(todayAnalysisCount) 같은 다른 필드가 함께 날아가기 때문.
     */
    fun updateProfile(
        height: Float,
        initialWeight: Float,
        isMale: Boolean,
        birthDate: String,
        onDone: (Boolean) -> Unit
    ) {
        val uid = currentUserId
        if (uid == null) {
            onDone(false)
            return
        }

        viewModelScope.launch {
            try {
                firestore.collection("users").document(uid).update(
                    mapOf(
                        "height" to height,
                        "initialWeight" to initialWeight,
                        "isMale" to isMale,
                        "birthDate" to birthDate
                    )
                ).await()

                // 로컬은 나머지 필드(구독 상태 등)를 유지한 채 갈아끼운다.
                // 로컬 행이 없으면(동기화가 한 번도 성공하지 못한 기기) 새로 만든다.
                // 방금 서버에 쓴 값이 그대로 있으니 지금 만들어도 서버와 어긋나지 않는다.
                val current = userProfileDao.getProfile()
                userProfileDao.insertProfile(
                    current?.copy(
                        height = height,
                        initialWeight = initialWeight,
                        isMale = isMale,
                        birthDate = birthDate
                    ) ?: UserProfileEntity(
                        email = auth.currentUser?.email.orEmpty(),
                        height = height,
                        initialWeight = initialWeight,
                        isMale = isMale,
                        birthDate = birthDate
                    )
                )

                _isMale.value = isMale
                toast(R.string.toast_profile_updated)
                onDone(true)
            } catch (e: Exception) {
                e.printStackTrace()
                toast(R.string.toast_profile_update_failed, e.message.orEmpty())
                onDone(false)
            }
        }
    }

    /**
     * 설정 > AI 분석 참고 정보(목표·활동량·메모)를 저장한다.
     *
     * 신체 정보와 같은 규칙이다 — 서버에는 update()로 쓴다(set()이면 구독·횟수 같은 다른 필드가 날아간다).
     * 셋 다 비어 있어도 **빈 값으로 써서 지운다.** 필드를 빼고 쓰면 다른 기기에서 예전 값이 되살아난다.
     * 로컬 행이 없으면(동기화가 한 번도 성공하지 못한 기기) 만들지 않고 넘어간다 —
     * 다음 checkProfile이 서버 값으로 채운다.
     */
    fun updateAiContext(
        goal: AiGoal?,
        activity: AiActivity?,
        note: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val uid = currentUserId
        if (uid == null) {
            onDone(false)
            return
        }
        val context = AiContext(goal = goal, activity = activity, note = AiContext.normalizeNote(note))

        viewModelScope.launch {
            try {
                firestore.collection("users").document(uid)
                    .update(context.toProfileFields())
                    .await()

                userProfileDao.getProfile()?.let { current ->
                    userProfileDao.insertProfile(
                        current.copy(
                            aiGoal = goal?.code.orEmpty(),
                            aiActivity = activity?.code.orEmpty(),
                            aiNote = context.note
                        )
                    )
                }
                toast(R.string.toast_ai_context_saved)
                onDone(true)
            } catch (e: Exception) {
                e.printStackTrace()
                toast(R.string.toast_ai_context_save_failed)
                onDone(false)
            }
        }
    }

    /**
     * 가입 2단계(AI 분석 참고 정보)의 '저장하고 시작'.
     *
     * 저장은 설정 화면과 같은 [updateAiContext]를 그대로 쓴다. 성공했을 때만 시트를 닫고,
     * 실패하면 열어 둔다 — 여기서 닫아 버리면 방금 고른 목표·메모가 토스트 한 줄만 남기고
     * 사라진다. 시트가 열려 있으면 '다시 저장'과 '건너뛰기' 중에 고를 수 있다.
     */
    fun saveInitialAiContext(goal: AiGoal?, activity: AiActivity?, note: String) {
        updateAiContext(goal, activity, note) { success ->
            if (success) showAiContextSetupDialog = false
        }
    }

    /** 가입 2단계의 '건너뛰기'. 아무것도 저장하지 않고 닫는다(빈 값으로 덮어쓰지 않는다) */
    fun skipAiContextSetup() {
        showAiContextSetupDialog = false
    }

    /**
     * 로그인은 했지만 아직 신체 정보를 입력하지 않은 사용자를 기록해 둔다.
     *
     * 목적은 온보딩 이탈을 콘솔에서 볼 수 있게 하는 것뿐이라, 실패해도 로그인 흐름을 막지 않는다.
     * [profileCompleted]가 false인 문서 = 가입은 했는데 입력 화면에서 나간 사람.
     *
     * @param alreadyExists 문서가 이미 있으면 가입일시를 덮어쓰지 않는다.
     *                      앱을 켤 때마다 갱신되면 "언제 가입했는지"의 의미가 사라진다.
     */
    private suspend fun markSignedUp(uid: String, alreadyExists: Boolean) {
        try {
            val stub = mutableMapOf<String, Any>(
                "email" to auth.currentUser?.email.orEmpty(),
                "googleName" to auth.currentUser?.displayName.orEmpty(),
                "profileCompleted" to false
            )
            if (!alreadyExists) {
                stub["createdAt"] = Timestamp.now()
            }
            firestore.collection("users").document(uid)
                .set(stub, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun checkProfile() {
        val uid = currentUserId ?: return

        viewModelScope.launch {
            var loadingLimit: Job? = null
            try {
                if (!initialLoadShown && repository.getCachedRecordCount() == 0) {
                    initialLoadShown = true
                    _isInitialLoading.value = true
                    loadingLimit = viewModelScope.launch {
                        delay(INITIAL_LOADING_MAX_MS)
                        _isInitialLoading.value = false
                    }
                }

                // 1. Firestore에서 최신 정보 먼저 땡겨오기 (로그인 후 최초 기기 연동이나 데이터 동기화를 위해)
                val document = firestore.collection("users").document(uid).get().await()

                if (document.exists() && document.getDouble("height") != null) {
                    val serverHeight = document.getDouble("height")!!.toFloat()
                    val initialWeight = (document.getDouble("initialWeight") ?: 0.0).toFloat()
                    val isMale = document.getBoolean("isMale") ?: true
                    val birthDate = document.getString("birthDate") ?: ""
                    val todayAnalysisCount = (document.getLong("todayAnalysisCount") ?: 0L).toInt()
                    // 콘솔에서 날짜로 보이도록 Timestamp로 저장한다.
                    // 예전 문서는 밀리초 숫자로 들어 있어서 둘 다 받아준다.
                    val createdAtRaw = document.get("createdAt")
                    val createdAt = when (createdAtRaw) {
                        is Timestamp -> createdAtRaw.toDate().time
                        is Number -> createdAtRaw.toLong()
                        else -> System.currentTimeMillis()
                    }
                    // 💡 서버에 저장되어 있던 마지막 분석일 획득
                    val lastAnalyzedDate = document.getString("lastAnalyzedDate") ?: ""
                    val isSubscribed = document.getBoolean("isSubscribed") == true
                    // 설정 > AI 분석 참고 정보. 다른 기기에서 정한 값도 여기서 따라온다
                    val aiGoal = document.getString(AiContext.FIELD_GOAL).orEmpty()
                    val aiActivity = document.getString(AiContext.FIELD_ACTIVITY).orEmpty()
                    val aiNote = document.getString(AiContext.FIELD_NOTE).orEmpty()
                    // 서버 값이 아직 없으면(기존 사용자) 로그인 계정 이메일을 쓴다
                    val profileEmail = document.getString("email")
                        ?: auth.currentUser?.email.orEmpty()

                    // 2. 서버 데이터로 로컬 DB 갱신 (마지막 분석일 포함)
                    userProfileDao.insertProfile(
                        UserProfileEntity(
                            email = profileEmail,
                            height = serverHeight,
                            initialWeight = initialWeight,
                            isMale = isMale,
                            birthDate = birthDate,
                            todayAnalysisCount = todayAnalysisCount,
                            createdAt = createdAt,
                            lastAnalyzedDate = lastAnalyzedDate,
                            isSubscribed = isSubscribed,
                            aiGoal = aiGoal,
                            aiActivity = aiActivity,
                            aiNote = aiNote
                        )
                    )
                    // 인바디 이력도 계정 기준으로 맞춘다 (다른 기기에서 넣은 것, 재설치 뒤 복원)
                    inbodyRepository.sync()
                    // 운동 이용권도 같은 이유로
                    passRepository.sync()
                    goalRepository.sync()
                    // 알림 스위치는 설치 후 처음 한 번만 계정에서 받아온다. 권한은 화면이 다시 물어야 한다
                    notificationSettings.restoreOnce()?.let {
                        if (notificationSettings.wantsNotifications(it)) _askNotificationPermission.value = true
                    }
                    // 구글에 다녀와야 해서 몇 초 걸릴 수 있다. 기록 동기화를 붙잡지 않게 따로 돌린다
                    viewModelScope.launch { calendarSync.restoreSettingsOnce() }

                    // 💡 기존 사용자 문서를 조용히 보정한다. (앱을 켜기만 하면 적용되고 재로그인 불필요)
                    //    쓰기는 한 번으로 묶고, 실패해도 로그인 흐름을 막지 않는다.
                    val patch = mutableMapOf<String, Any>()

                    // 예전 문서에는 email 필드가 없다
                    val authEmail = auth.currentUser?.email.orEmpty()
                    if (authEmail.isNotEmpty() && document.getString("email") != authEmail) {
                        patch["email"] = authEmail
                    }
                    // 예전 문서의 createdAt은 밀리초 숫자라 콘솔에서 읽을 수 없다 → Timestamp로 변환
                    if (createdAtRaw is Number) {
                        patch["createdAt"] = Timestamp(Date(createdAt))
                    }
                    // 가입 기록만 남기고 이탈한 문서(markSignedUp)와 구분되도록 완료 표시를 채운다.
                    // b24 이전에 가입한 사용자의 문서에는 이 필드 자체가 없다.
                    if (document.getBoolean("profileCompleted") != true) {
                        patch["profileCompleted"] = true
                    }
                    // 스텁 쓰기가 실패했던 문서는 가입일시가 비어 있을 수 있다
                    if (createdAtRaw == null) {
                        patch["createdAt"] = Timestamp(Date(createdAt))
                    }

                    if (patch.isNotEmpty()) {
                        try {
                            firestore.collection("users").document(uid)
                                .set(patch, SetOptions.merge())
                                .await()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    _isMale.value = isMale
                    showProfileDialog = false

                    // 캐시가 비었을 때(첫 로그인/최초)만 전체를 가져오고, 이후엔 캐시 사용
                    if (repository.getCachedRecordCount() == 0) {
                        repository.fetchAllFromFirebase()
                        // 새로 설치한 직후에는 ViewModel이 만들어질 때 Room이 비어 있어 백필이 건너뛰었다.
                        // 기록을 다 받아온 지금 다시 돌려야 과거 기록이 즐겨찾기에 들어간다.
                        favoriteRepository.backfillIfNeeded()
                    } else if (!recentRecordsSynced) {
                        // 캐시가 있어도 최근 며칠은 서버와 맞춘다. 백업 복원이나 다른 기기의 정산으로
                        // 캐시가 낡아 있을 수 있다 (2026-11-17 복원된 캐시 때문에 이틀이 사라졌다).
                        // 앱을 켠 뒤 한 번만. 이 함수는 홈 화면이 그려질 때마다 불린다.
                        recentRecordsSynced = true
                        repository.fetchRecentFromFirebase(RECENT_SYNC_DAYS)
                    }
                } else {
                    // 신체 정보가 아직 없는 사용자.
                    //
                    // 예전에는 [저장 및 시작]을 눌러야만 문서가 생겨서, 로그인만 하고
                    // 입력 화면에서 이탈한 사람은 Firestore에 아무 흔적도 남지 않았다.
                    // (Authentication에는 계정이 있는데 users 문서가 없는 상태)
                    // 그래서 가입자 수도, 어디서 이탈했는지도 알 수 없었다.
                    // 최소 정보만이라도 먼저 남겨 온보딩 이탈이 보이게 한다.
                    markSignedUp(uid, alreadyExists = document.exists())
                    showProfileDialog = true
                }
            } catch (e: Exception) {
                // 여기서 실패하면 사용자는 아무 안내 없이 프로필 입력 팝업을 다시 보게 된다.
                // 진짜 신규 사용자와 구분이 안 되는 자리라 반드시 기록해둬야 한다.
                CrashReporter.report("checkProfile", e)
                // 네트워크 에러 등으로 실패 시, 차선책으로 로컬에 있는 기존 프로필이라도 로드
                val localProfile = userProfileDao.getProfile()
                if (localProfile != null) {
                    showProfileDialog = false
                    _isMale.value = localProfile.isMale
                    // 캐시가 비었을 때(첫 로그인/최초)만 전체를 가져오고, 이후엔 캐시 사용
                    if (repository.getCachedRecordCount() == 0) {
                        repository.fetchAllFromFirebase()
                        // 새로 설치한 직후에는 ViewModel이 만들어질 때 Room이 비어 있어 백필이 건너뛰었다.
                        // 기록을 다 받아온 지금 다시 돌려야 과거 기록이 즐겨찾기에 들어간다.
                        favoriteRepository.backfillIfNeeded()
                    }
                } else {
                    showProfileDialog = true
                }
            } finally {
                // 로딩창을 띄운 호출만 닫는다. 홈에 다시 들어와 겹쳐 돈 호출이 먼저 끝나도 창은 남아야 한다
                loadingLimit?.let {
                    it.cancel()
                    _isInitialLoading.value = false
                }
            }
        }
    }

    fun loadMoreDailyRecords() {
        // 💡 1. 진입하자마자 '동기적'으로 즉시 상태를 검사하고 리턴합니다.
        if (repository.isLastPageReached || _isPagingLoading.value) return

        // 💡 2. 코루틴을 열기 전에 '즉시' 로딩 상태를 true로 잠가서 중복 연타를 원천 차단합니다.
        _isPagingLoading.value = true

        viewModelScope.launch {
            try {
                repository.fetchAndSyncFromFirebase()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // 💡 3. 성공하든 에러가 나든 마지막엔 확실하게 락을 해제합니다.
                _isPagingLoading.value = false
            }
        }
    }

    val allDailyRecord: StateFlow<List<DailyRecordModel>> = repository.getAllDailyRecordRoom()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * 화면이 보는 기록. 표시 기간([dateRange])이 켜져 있으면 그 안의 것만이다.
     * 목록·추이 차트·누적 결산·주/월/연 요약·월 정산·체중 추이가 전부 이걸 본다.
     * 분석 요청의 대체 체중처럼 "기록 전체"가 필요한 곳만 [allDailyRecord]를 쓴다.
     */
    val visibleRecords: StateFlow<List<DailyRecordModel>> = combine(allDailyRecord, _dateRange, userProfile) { list, range, _ ->
        // 프로필(가입일)도 같이 본다. 시작일을 비워 두면 가입일부터라 프로필이 늦게 오면 다시 걸러야 한다
        filterByDateRange(list, range)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // ── 운동 이용권 ───────────────────────────────────────────────
    // 저장된 건 이용권 자체뿐이고 "얼마나 남았나"는 기록에서 매번 센다 (util/PassUsage.kt).
    // 표시 기간 설정과 무관하게 기록 전체(allDailyRecord)를 본다 — 필터를 켰다고 PT 횟수가 줄면 안 된다.
    val passUsages: StateFlow<List<PassUsage>> = combine(passRepository.observe(), allDailyRecord) { passes, records ->
        passes.map { computePassUsage(it, records, today) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // ── 미션 뱃지 ───────────────────────────────────────────────
    // 뱃지도 저장하지 않고 기록에서 매번 센다 (util/Missions.kt). 기록을 지우면 뱃지도 같이 사라져야 맞다.
    // 이용권과 같은 이유로 표시 기간 필터와 무관하게 기록 전체를 본다.
    val missionBoard: StateFlow<MissionBoard> = allDailyRecord
        .map { computeMissionBoard(it, today, DAILY_GOAL_KCAL) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MissionBoard.EMPTY
        )

    fun syncPasses() {
        if (currentUserId == null) return
        viewModelScope.launch { passRepository.sync() }
    }

    fun savePass(pass: ExercisePassEntity) {
        viewModelScope.launch {
            try {
                passRepository.save(pass)
                // 캘린더 연동이 켜져 있으면 기간을 띠 일정으로. 실패해도 저장은 끝난 뒤다
                calendarSync.mirrorPass(pass)
            } catch (e: Exception) {
                CrashReporter.report("savePass", e)
                toast(R.string.toast_pass_save_failed)
            }
        }
    }

    fun deletePass(id: String) {
        viewModelScope.launch {
            try {
                passRepository.delete(id)
                calendarSync.removePass(id)
            } catch (e: Exception) {
                CrashReporter.report("deletePass", e)
                toast(R.string.toast_pass_save_failed)
            }
        }
    }

    // ── 날짜별 목표 ─────────────────────────────────────────────
    val goals: StateFlow<List<GoalEntity>> = goalRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // 목표가 추가·수정·달성·동기화될 때마다 다음 알림을 다시 건다. 앱을 켤 때도 한 번 돈다
        viewModelScope.launch {
            goalRepository.observe().collect { GoalReminder.reschedule(context, it) }
        }
        DailyReminder.ensureScheduled(context)
    }

    /** 복원한 알림 설정이 켜져 있어 알림 권한을 물어야 하는지. 화면(MainActivity)이 받아서 처리한다 */
    private val _askNotificationPermission = MutableStateFlow(false)
    val askNotificationPermission: StateFlow<Boolean> = _askNotificationPermission.asStateFlow()

    fun onNotificationPermissionAsked() {
        _askNotificationPermission.value = false
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationSettings.setDailyReminder(enabled) }
    }

    fun syncGoals() {
        viewModelScope.launch { goalRepository.sync() }
    }

    fun saveGoal(goal: GoalEntity) {
        viewModelScope.launch {
            try {
                goalRepository.save(goal)
            } catch (e: Exception) {
                CrashReporter.report("saveGoal", e)
                toast(R.string.toast_goal_save_failed)
            }
        }
    }

    /** 정산 화면에서 달성을 눌렀다. 목표 글을 그 입력칸에 넣고, 풀면 넣은 것만 뺀다 */
    fun setGoalDone(goal: GoalEntity, date: String, done: Boolean) {
        saveGoal(goal.withDone(date, done))
        fillFromGoal(goal, date, done)
    }

    /** 정산 화면에서 실패를 눌렀다. 달성으로 넣어 둔 글이 있으면 뺀다 */
    fun setGoalFailed(goal: GoalEntity, date: String, failed: Boolean) {
        saveGoal(goal.withFailed(date, failed))
        if (failed && goal.isDone(date)) fillFromGoal(goal, date, false)
    }

    private fun fillFromGoal(goal: GoalEntity, date: String, add: Boolean) {
        val field = goal.inputField ?: return
        if (_uiState.value.date != date || _uiState.value.analyzing) return
        val items = FavoriteRank.splitItems(goal.text)
        val current = fieldText(field)
        updateField(
            field,
            if (add) FavoriteRank.appendAll(current, items) else FavoriteRank.removeAll(current, items)
        )
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            try {
                goalRepository.delete(id)
            } catch (e: Exception) {
                CrashReporter.report("deleteGoal", e)
                toast(R.string.toast_goal_save_failed)
            }
        }
    }

    fun setGoalReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { notificationSettings.setGoalReminder(enabled) }
    }

    val totalNetCalories: StateFlow<Int> = visibleRecords
        .map { list -> list.sumOf { it.netCalories } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val categoryList = listOf(
        CategoryInfo(R.string.category_breakfast, R.string.category_breakfast_hint, "breakfast"),
        CategoryInfo(R.string.category_lunch, R.string.category_lunch_hint, "lunch"),
        CategoryInfo(R.string.category_dinner, R.string.category_dinner_hint, "dinner"),
        CategoryInfo(R.string.category_snack, R.string.category_snack_hint, "snack"),
        CategoryInfo(R.string.category_exercise, R.string.category_exercise_hint, "exercise"),
        CategoryInfo(R.string.category_remark, R.string.category_remark_hint, "remark")
    )

    private val _uiState = MutableStateFlow(DailyRecordModel(date = today))
    val uiState = _uiState.asStateFlow()

    /**
     * 정산 화면이 마지막으로 불러오거나 분석·저장을 마친 기록. [recordDirty]의 기준점이다.
     * 기록을 불러올 때([prepareDailyRecordData]), 분석이 끝날 때([analyzeAndFinalize]),
     * 항목 kcal을 고쳐 저장할 때([updateItemKcal]), 오늘 입력을 비울 때([clearTodayDraft]) 갱신한다.
     */
    private val _recordBaseline = MutableStateFlow<DailyRecordModel?>(null)

    /**
     * 정산 화면의 입력값이 [_recordBaseline]과 달라졌는지. 수정하고 아직 분석/저장을 안 누른 상태.
     * AI 질문 버튼이 이 값을 보고 바텀시트 대신 "먼저 분석/저장" 안내를 띄운다.
     * 비교 규칙은 [RecordDirtyCheck] 참고.
     */
    val recordDirty: StateFlow<Boolean> = combine(_uiState, _recordBaseline) { current, baseline ->
        RecordDirtyCheck.isDirty(baseline, current)
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val weeklyCaloriesMap: StateFlow<Map<Int, Int>> = visibleRecords
        .map { list ->
            list.groupBy { getWeekIdentifier(it.date) }
                .mapValues { entry ->
                    // 해당 주차에 속한 모든 정산의 netCalories 합계
                    entry.value.sumOf { it.netCalories }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )


    fun prepareDailyRecordData(targetDate: String) = viewModelScope.launch {
        try {
            if (_uiState.value.analyzing) return@launch
            // 저장된 기록을 불러올 때는 스트리밍하지 않고 즉시 표시
            _shouldStreamResult.value = false

            val savedDraft = repository.getDailyRecordByDate(targetDate)
            val initialWeight = userProfileDao.getProfile()?.initialWeight?.takeIf { it > 0f } ?: 0f

            // 이전 체중은 칸에 채우지 않고 힌트로만 보여준다. 채워 두면 안 잰 날도 잰 기록으로 저장돼
            // 체중 변화가 0으로 나오고, 잘못 적은 값이 다음 날들로 계속 복사된다.
            _weightHint.value = repository.fallbackWeightFor(targetDate, inbodyRepository.latest())
                .takeIf { it > 0f } ?: initialWeight

            if (savedDraft != null) {
                _uiState.value = savedDraft
            } else {
                // 가입 직후 첫 정산에만 시작 몸무게를 채운다. 그래야 추이 그래프에 시작점이 남는다
                val firstWeight = if (dailyRecordDao.getLatestWeight() != null) 0f else initialWeight

                _uiState.value = DailyRecordModel(
                    date = targetDate,
                    weight = firstWeight,
                    breakfast = "",
                    lunch = "",
                    dinner = "",
                    snack = "",
                    exercise = "",
                    remark = "",
                    analysisResult = "",
                    netCalories = 0,
                    hasExercise = false,
                    finalized = false,
                    analyzing = false
                )
                // 달성은 바로 저장되지만 적은 글은 분석해야 저장된다. 분석 전에 나갔다 오면
                // 달성만 남고 칸은 비므로, 이미 달성한 목표의 글을 다시 채운다
                goalRepository.observe().first()
                    .filter { it.isDone(targetDate) }
                    .forEach { fillFromGoal(it, targetDate, true) }
            }

            // 방금 불러온 기록이 "수정됨" 판정의 기준점이다 (RecordDirtyCheck)
            _recordBaseline.value = _uiState.value

            // 💡 uiState를 통째로 교체한 뒤이므로, 이미 읽어둔 그날 걸음 수를 다시 반영한다.
            //    (기존에는 Health Connect 조회가 이 로드보다 먼저 끝나면 걸음수가 0으로 덮여버렸다)
            autoStepsByDate[targetDate]?.let { applyAutoSteps(targetDate, it) }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            // 로드가 끝났음을 화면에 알려 걸음수를 (재)조회하게 한다
            _recordLoadToken.update { it + 1 }
        }
    }

    // ── 입력 즐겨찾기 ─────────────────────────────────────────────
    // 칸 아래 칩 줄과 "더보기" 시트가 쓴다. 목록 자체는 Room을 구독해서 고정·숨김이 바로 반영된다.

    val favoriteMeals: StateFlow<List<FavoriteItemEntity>> =
        favoriteRepository.observe(FavoriteItemEntity.KIND_MEAL)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteExercises: StateFlow<List<FavoriteItemEntity>> =
        favoriteRepository.observe(FavoriteItemEntity.KIND_EXERCISE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun fieldText(fieldName: String): String = when (fieldName) {
        "breakfast" -> _uiState.value.breakfast
        "lunch" -> _uiState.value.lunch
        "dinner" -> _uiState.value.dinner
        "snack" -> _uiState.value.snack
        "exercise" -> _uiState.value.exercise
        else -> ""
    }

    /** 칩이나 시트에서 고른 항목을 [fieldName] 칸 끝에 ", "로 이어 붙인다. 이미 있는 항목은 건너뛴다 */
    fun insertFavorites(fieldName: String, items: List<String>) {
        if (items.isEmpty()) return
        updateField(fieldName, FavoriteRank.appendAll(fieldText(fieldName), items))
    }

    /** [field] 칸에서만 고정/해제. 점심에서 고정해도 아침 칸에는 영향이 없다 */
    fun pinFavorite(item: FavoriteItemEntity, field: String, pinned: Boolean) {
        viewModelScope.launch { favoriteRepository.setPinned(item, field, pinned) }
    }

    fun hideFavorite(item: FavoriteItemEntity) {
        viewModelScope.launch { favoriteRepository.hide(item) }
    }

    /** 시트 검색창에 친 글자를 새 항목으로 저장한다 */
    fun addFavorite(kind: String, text: String) {
        viewModelScope.launch { favoriteRepository.add(kind, text) }
    }

    fun updateField(fieldName: String, text: String) {
        _uiState.update { current ->
            when (fieldName) {
                "breakfast" -> current.copy(breakfast = text)
                "lunch" -> current.copy(lunch = text)
                "dinner" -> current.copy(dinner = text)
                "snack" -> current.copy(snack = text)
                "remark" -> current.copy(remark = text)
                "weight" -> {
                    // 💡 [백스페이스 버그 해결] 사용자가 다 지웠을 때(" ")는 0f로 변환하되,
                    // UI 단에서 좀비처럼 살아나지 않도록 상태 필드 분리 바인딩의 기반을 마련합니다.
                    val weightVal = text.toFloatOrNull() ?: 0f
                    current.copy(weight = weightVal)
                }

                "exercise" -> {
                    current.copy(
                        exercise = text,
                        hasExercise = text.isNotBlank()
                    )
                }

                // 사용자가 직접 입력하면 stepsManual = true → 이후 자동 갱신이 덮어쓰지 않음
                "steps" -> current.copy(
                    steps = text.filter { it.isDigit() }.toIntOrNull() ?: 0,
                    stepsManual = true
                )

                else -> current
            }
        }
    }

    fun deleteDailyRecord(date: String) = viewModelScope.launch {
        try {
            // 1. Room 삭제
            dailyRecordDao.deleteByDate(date)

            // 2. Firebase 삭제 (Firestore 경로에 맞게 작성)
            val userId = auth.currentUser?.uid ?: return@launch
            firestore.collection("users").document(userId)
                .collection("settlements").document(date)
                .delete()
                .await()
            toast(R.string.toast_record_deleted)
        } catch (e: Exception) {
            toast(R.string.toast_delete_failed, e.message.orEmpty())
        }
    }


    /**
     * 회원탈퇴.
     *
     * 원격 삭제는 서버([AccountWithdrawer])가 한다. 예전처럼 앱이 users/{uid} 문서와 Auth 계정을
     * 직접 지우면 서브컬렉션(settlements, settings 등)이 남아서, 탈퇴 화면이 약속한
     * "모든 기록 영구 삭제"가 지켜지지 않았다. 클라이언트 SDK는 서브컬렉션 목록을 읽을 수 없다.
     *
     * 서버가 성공하면 Auth 계정은 이미 없으므로 여기서는 로컬 세션만 정리한다.
     * 로컬 정리는 [logout]과 같은 이유로 같은 항목을 지운다.
     */
    fun withdrawAccount(context: android.content.Context, onResult: (Boolean) -> Unit) =
        viewModelScope.launch {
            if (auth.currentUser == null) {
                toast(R.string.toast_auth_expired)
                onResult(false)
                return@launch
            }

            when (val result = accountWithdrawer.withdraw()) {
                is com.youngs.dailynet.data.network.AccountWithdrawer.Result.Unauthenticated -> {
                    toast(R.string.toast_reauth_required)
                    onResult(false)
                    return@launch
                }
                is com.youngs.dailynet.data.network.AccountWithdrawer.Result.Failed -> {
                    toast(R.string.toast_withdraw_failed, result.message)
                    onResult(false)
                    return@launch
                }
                com.youngs.dailynet.data.network.AccountWithdrawer.Result.Success -> Unit
            }

            try {
                // 서버가 Auth 계정을 지웠으니 로컬에 남은 로그인 상태를 비운다.
                // 안 비우면 다음 토큰 갱신 때 "사용자 없음"으로 터지면서 앱이 이상한 화면에 멈춘다.
                auth.signOut()
                try {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    // 다음 로그인 때 계정 선택창이 안 뜰 수 있을 뿐이라 무시한다
                    e.printStackTrace()
                }

                dailyRecordDao.clearAllDailyRecord()
                userProfileDao.clearProfile()
                inbodyRepository.clearLocal()
                goalRepository.clearLocal()
                GoalReminder.cancel(context)
                calendarSync.clear()
                _periodEvaluations.value = emptyMap()
                loadedEvaluationKeys.clear()
                recentRecordsSynced = false
                initialLoadShown = false
                // 로그아웃과 같은 이유로 직접 부른다.
                // 탈퇴한 계정의 기록이 홈 화면에 남는 것은 관찰에 맡길 문제가 아니다.
                TodayWidget.refresh(context)
            } catch (e: Exception) {
                // 원격은 이미 지워졌다. 로컬 정리가 일부 실패해도 탈퇴 자체는 끝난 것이므로 성공으로 보고한다.
                CrashReporter.report("withdrawLocalCleanup", e)
            }

            toast(R.string.toast_withdraw_success)
            onResult(true)
        }


    /**
     * 홈 저울의 시트에서 [fieldName] 칸 하나만 고쳐 그날을 다시 분석한다.
     * 저장된 기록을 그대로 불러와 그 칸만 바꾸므로 다른 칸의 글은 달라지지 않는다. 분석은 하루 전체로 나간다.
     *
     * 돌려준 Job이 끝나면 분석이 시작됐거나(uiState.analyzing) 시작하지 못한 것이다.
     */
    fun reanalyzeWith(activity: android.app.Activity, date: String, fieldName: String, text: String) =
        viewModelScope.launch {
            if (_uiState.value.analyzing) return@launch
            prepareDailyRecordData(date).join()
            // 불러오지 못했으면 다른 날의 기록을 덮어쓰지 않게 그만둔다
            if (_uiState.value.date != date || !_uiState.value.finalized) {
                toast(R.string.toast_error, context.getString(R.string.error_unknown))
                return@launch
            }
            updateField(fieldName, text)
            _uiState.update { it.copy(analyzing = true) }
            checkAndAnalyze(activity)
        }

    fun checkAndAnalyze(activity: android.app.Activity) {
        viewModelScope.launch {
            // 누른 즉시 진행 표시를 켠다.
            //
            // 예전에는 [analyzeAndFinalize] 안에서 켰는데, 거기까지 오는 길에
            // 무제한 여부(Firestore 읽기)와 구독 상태(Play Billing 조회)가 있다.
            // 회선이 느리거나 Billing이 콜드 스타트면 그동안 화면이 **아무 반응도 없어서**
            // 눌린 건지 알 수 없었다. 실제로 5~6초씩 비는 경우가 있었다.
            //
            // 켜는 자리를 앞으로 당긴 대신, **중간에 빠져나가는 길에서 반드시 꺼야 한다.**
            // 빠뜨리면 버튼이 "분석 중"에 갇혀 다시 누를 수 없다.
            _uiState.update { it.copy(analyzing = true) }

            try {
                val profile = userProfileDao.getProfile()

                // 0. Firestore에 등록된 무제한 사용자면 횟수 제한 없이 바로 분석
                if (adminManager.isUnlimited(auth.currentUser?.email)) {
                    analyzeAndFinalize(
                        onSuccess = {
                            toast(R.string.toast_analysis_saved)
                            // 무제한 사용자만: 오늘 8천보 이상이면 손목닥터9988을 대신 열어준다.
                            // onSuccess 시점에는 uiState가 방금 분석한 기록으로 바뀌어 있다.
                            val saved = _uiState.value
                            WristDoctorLauncher.launchIfEligible(context, saved.date, saved.steps)
                        },
                        onFailure = {}
                    )
                    return@launch
                }

                // 1. 구독 상태 확인
                billingManager.checkSubscriptionStatus { isSubscribed ->
                    viewModelScope.launch {

                        if (isSubscribed) {
                            analyzeAndFinalize(onSuccess = {
                                toast(R.string.toast_analysis_saved)
                            }, onFailure = {})
                        } else {

                            // 로컬 값이 실제보다 클 수 있다. (실패한 분석을 서버가 환불했거나,
                            // 다른 기기에서 쓴 값이 아직 반영되기 전이거나)
                            // 그 상태로 막으면 남은 횟수가 있는데도 구독 창을 보게 되므로,
                            // 막기 직전에 서버 값을 한 번 확인한다.
                            // 로컬 프로필이 없으면(동기화 실패 등) 막지 않는다.
                            // 진짜 초과라면 어차피 서버가 429로 거절한다.
                            if (profile != null &&
                                profile.lastAnalyzedDate == today &&
                                profile.todayAnalysisCount >= DAILY_FREE_ANALYSIS_LIMIT &&
                                isOverDailyLimitOnServer()
                            ) {
                                // 분석하지 않고 구독 창으로 빠지는 길. 표시를 꺼야 한다.
                                _uiState.update { it.copy(analyzing = false) }
                                toast(R.string.toast_analysis_limit, DAILY_FREE_ANALYSIS_LIMIT)
                                startSubscription(activity)
                                return@launch
                            }

                            analyzeAndFinalize(
                                onSuccess = { usage ->
                                    // 한도가 없는 기간에는 "3회 중 몇 회"가 말이 되지 않는다.
                                    // 서버가 한도를 다시 켜면 이 문구도 저절로 돌아온다.
                                    if (usage.unlimited) {
                                        toast(R.string.toast_analysis_saved)
                                    } else {
                                        toast(R.string.toast_analysis_done, usage.count, usage.limit)
                                    }
                                },
                                onFailure = { toast(R.string.toast_analysis_failed, it) }
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(analyzing = false) }
                toast(R.string.toast_data_check_failed, e.message.orEmpty())
            }
        }
    }

    /**
     * 분석하고 저장까지 끝낸다.
     *
     * [onSuccess]에 횟수 하나가 아니라 사용량을 통째로 넘기는 이유는, 안내 문구가
     * 서버 정책을 따라가야 하기 때문이다. 무료 개방 기간에는 하루 한도가 없어서
     * "3회 중 몇 회"라고 말할 수가 없다. 앱에 3을 박아두면 서버만 바꿔서는
     * 문구를 되돌릴 수 없고, 그때마다 스토어 배포가 필요해진다.
     */
    fun analyzeAndFinalize(
        onSuccess: (usage: AnalysisUsage) -> Unit,
        onFailure: (String) -> Unit
    ) {
        viewModelScope.launch {
            // 로그인 상태에서만 진행한다 (분석 결과를 저장할 대상이 있어야 한다)
            if (currentUserId == null) {
                // [checkAndAnalyze]가 눌린 즉시 켜둔 표시를 여기서 반드시 끈다.
                _uiState.update { it.copy(analyzing = false) }
                return@launch
            }
            val currentState = _uiState.value
            _uiState.update { it.copy(analyzing = true) }

            try {
                // 신체 정보 없이는 분석을 보낼 수가 없다. 키·체중이 0으로 나가면
                // 기초대사량이 엉뚱하게 잡혀 그럴듯한 거짓 리포트가 저장된다.
                // 그래서 그냥 멈추고 입력 화면을 다시 띄운다.
                val latestProfile = userProfileDao.getProfile()
                if (latestProfile == null) {
                    _uiState.update { it.copy(analyzing = false) }
                    toast(R.string.error_profile_missing)
                    showProfileDialog = true
                    return@launch
                }

                val outcome = repository.analyzeAndSave(
                    currentState.copy(isMale = _isMale.value),
                    latestProfile,
                    inbody = inbodyRepository.latest()
                )
                val analyzedData = outcome.record

                // 횟수는 서버가 트랜잭션으로 센 값을 그대로 따른다.
                // 서버가 세지 못한 경우(구버전 경로)에만 예전처럼 앱이 직접 계산한다.
                val usage = outcome.usage ?: AnalysisUsage(
                    count = if (latestProfile.lastAnalyzedDate == today) {
                        latestProfile.todayAnalysisCount + 1
                    } else {
                        1
                    },
                    limit = DAILY_FREE_ANALYSIS_LIMIT,
                    unlimited = false
                )
                val newCount = usage.count

                // 1. 로컬 DB 갱신 (마지막 분석일 + 횟수)
                val refreshedProfile = userProfileDao.updateAndGetLatest(newCount, today)
                Log.d("DB_DEBUG", "방금 DB에 저장된 최신 값: ${refreshedProfile?.todayAnalysisCount}")

                // 💡 [성공 시 2] Firestore 유저 문서는 건드리지 않는다.
                //    횟수는 서버가 트랜잭션 안에서 이미 기록했다.
                //    예전에는 서버가 못 센 경우(구버전 경로)에 앱이 대신 썼는데,
                //    그 쓰기가 열려 있으면 횟수를 0으로 되돌리는 우회가 가능해 없앴다.
                //    서버가 못 센 경우는 로컬 값만 올라가고 다음 분석 때 서버 값으로 맞춰진다.

                // 방금 분석한 결과이므로 한 줄씩 스트리밍하도록 표시
                _shouldStreamResult.value = true
                _uiState.update { analyzedData.copy(analyzing = false) }
                // 분석·저장이 끝났으니 지금 값이 새 기준점이다. 이제 AI 질문이 다시 열린다
                _recordBaseline.value = _uiState.value

                val checkProfile = userProfileDao.getProfile()
                Log.d("DB_DEBUG", "수정 직후 강제 재조회 값: ${checkProfile?.todayAnalysisCount}")

                // 오늘 정산을 끝냈으니 저녁 리마인더는 울리지 않아야 한다
                DailyReminder.markRecorded(context, analyzedData.date)
                // 이번 결과에 나온 메뉴·운동을 즐겨찾기 횟수에 더한다
                favoriteRepository.recordAnalysis(analyzedData.analysisDetail)
                // 운동을 적었으면 구글 캘린더에도 넣는다 (설정에서 켠 경우만, 실패해도 정산은 끝난 것)
                mirrorToCalendar(analyzedData)
                // 홈 화면 위젯은 observeTodayRecordForWidget()이 Room 변경을 보고 알아서 갱신한다

                onSuccess(usage)
            } catch (e: AnalysisLimitException) {
                // 서버가 한도 초과로 거절한 경우. 일반 실패와 안내가 달라야 한다.
                _uiState.update { it.copy(analyzing = false) }
                // 서버가 알려준 실제 횟수로 로컬을 맞춰, 다음 사전 확인이 틀리지 않게 한다
                e.usage?.let { userProfileDao.updateAndGetLatest(it.count, today) }
                val limit = e.usage?.limit ?: DAILY_FREE_ANALYSIS_LIMIT
                toast(R.string.toast_analysis_limit, limit)
                onFailure(context.getString(R.string.toast_analysis_limit, limit))
            } catch (e: Exception) {
                _uiState.update { it.copy(analyzing = false) }

                toast(R.string.toast_error, e.message.orEmpty())
                // 💡 실패 시 화면 이동 없이 현재 데이터 유지(onFailure 호출)
                onFailure(e.message ?: context.getString(R.string.error_unknown))
            }
        }
    }


    /**
     * 리포트에서 사용자가 항목 하나의 kcal을 고쳤다.
     *
     * 서버에 다시 묻지 않는다. 항목 값을 바꾸고 끼니 합계·탄단지·결산을 기기에서 다시 센 뒤
     * (AnalysisEdit 참고) 기록을 통째로 저장한다. 차트·위젯·목록이 읽는 집계 컬럼도 같이 바뀐다.
     * 리포트 텍스트(analysisResult)는 손대지 않는다. 항목별 결과가 있는 기록은 화면이
     * 텍스트 대신 그 구조를 그리므로, 텍스트는 구버전 앱이 볼 때만 쓰인다.
     */
    fun updateItemKcal(section: ReportSection, index: Int, kcal: Int) = viewModelScope.launch {
        val current = _uiState.value
        val detail = current.analysisDetail ?: return@launch
        val updated = AnalysisEdit.applyToRecord(
            current,
            AnalysisEdit.withItemKcal(detail, section, index, kcal)
        )
        try {
            // 화면은 기기에 저장되는 즉시 바꾼다. 오프라인에서 서버 응답을 기다리면 고친 값이 안 보인다
            repository.saveRecord(updated) {
                _uiState.value = updated
                _recordBaseline.value = updated
            }
            // 알림은 화면(DailyRecordScreen)이 스낵바로 "AI 추정 ○○ → ○○ kcal" 을 띄운다. 여기서 토스트까지 내면 두 번 뜬다
            // 소모 열량이 바뀌었으면 캘린더 메모의 열량도 맞춘다
            mirrorToCalendar(updated)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // 서버가 거절했다. 그 사이 다른 걸 고치거나 다른 날짜로 옮기지 않았으면 화면도 되돌린다
            if (_uiState.value == updated) {
                _uiState.value = current
                _recordBaseline.value = current
            }
            toast(R.string.toast_result_edit_failed, e.message.orEmpty())
        }
    }

    fun clearTodayDraft() {
        // 오늘의 정산을 새로 입력할때
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        _uiState.value = DailyRecordModel(
            date = today,
            steps = autoStepsByDate[today] ?: 0, // 이미 읽어둔 오늘 걸음 수는 유지
            breakfast = "",
            lunch = "",
            dinner = "",
            snack = "",
            exercise = "",
            remark = "",
            analysisResult = "",
            netCalories = 0,
            hasExercise = false,
            finalized = false,
            analyzing = false
        )
        _recordBaseline.value = _uiState.value
    }

    // ── 구글 캘린더 연동 ──────────────────────────────────────────

    fun isCalendarSyncEnabled(): Boolean = calendarSync.isEnabled()
    fun calendarTitleMode(): String = calendarSync.titleMode()
    fun calendarFixedTitle(): String = calendarSync.fixedTitle()
    fun setCalendarTitleMode(mode: String) = calendarSync.setTitleMode(mode)
    fun setCalendarFixedTitle(title: String) = calendarSync.setFixedTitle(title)
    fun calendarPassMode(): String = calendarSync.passMode()

    /** 이용권 표시 방식을 바꾸고, 이미 승인된 계정이면 캘린더의 이용권 일정을 바로 새 방식으로 다시 만든다 */
    fun setCalendarPassMode(mode: String) {
        calendarSync.setPassMode(mode)
        if (!calendarSync.isEnabled()) return
        viewModelScope.launch {
            try {
                val access = calendarSync.requestAccess()
                if (access is GoogleCalendarSync.Access.Granted) {
                    calendarSync.syncAllPasses(access.token, passRepository.getAll())
                }
                // 동의가 필요한 상태면 다음 "지금 동기화" 때 따라온다
            } catch (e: Exception) {
                CrashReporter.report("setCalendarPassMode", e)
            }
        }
    }
    fun disableCalendarSync() = calendarSync.setEnabled(false)

    /** 정산 저장 뒤 캘린더에 반영. 실패는 [GoogleCalendarSync.mirror] 안에서 삼키므로 정산 흐름을 막지 않는다. */
    private fun mirrorToCalendar(record: DailyRecordModel) {
        if (!calendarSync.isEnabled()) return
        viewModelScope.launch { calendarSync.mirror(record) }
    }

    /**
     * 설정에서 토글을 켤 때. 이미 승인된 계정이면 바로 켜고 보조 캘린더를 만든다.
     * 동의 화면이 필요하면 [onNeedsConsent]로 PendingIntent를 넘기고, 화면이 닫힌 뒤
     * [finishCalendarConsent]가 이어받는다.
     */
    fun connectCalendar(
        onNeedsConsent: (android.app.PendingIntent) -> Unit,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            when (val access = calendarSync.requestAccess()) {
                is GoogleCalendarSync.Access.Granted -> onDone(enableCalendar(access.token, onNeedsConsent))
                is GoogleCalendarSync.Access.NeedsConsent -> onNeedsConsent(access.pendingIntent)
                is GoogleCalendarSync.Access.Failed -> {
                    toast(R.string.calendar_connect_failed, access.error.message.orEmpty())
                    onDone(false)
                }
            }
        }
    }

    /** 동의 화면이 닫힌 뒤. 취소했으면 조용히 꺼진 채로 둔다. */
    fun finishCalendarConsent(data: android.content.Intent?, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (val access = calendarSync.accessFromConsent(data)) {
                // 방금 동의했으니 또 동의가 필요할 일은 없다. 그래도 요구하면 그냥 꺼진 채로 둔다.
                is GoogleCalendarSync.Access.Granted -> onDone(enableCalendar(access.token, onNeedsConsent = {}))
                else -> onDone(false)
            }
        }
    }

    /**
     * 캘린더를 준비하고 실제로 읽어 본 뒤에야 켠다.
     * 캐시된 토큰이 죽어 있으면 [onNeedsConsent]로 동의 화면을 띄우고, 이번엔 켜지 않는다.
     */
    private suspend fun enableCalendar(
        token: String,
        onNeedsConsent: (android.app.PendingIntent) -> Unit
    ): Boolean {
        return try {
            calendarSync.verifyCalendar(token)
            calendarSync.setEnabled(true)
            toast(R.string.calendar_connected)
            true
        } catch (e: GoogleCalendarSync.ConsentRequiredException) {
            onNeedsConsent(e.pendingIntent)
            false
        } catch (e: Exception) {
            val body = (e as? retrofit2.HttpException)?.response()?.errorBody()?.string()
            Log.w("GoogleCalendarSync", "enableCalendar failed: ${e.message} ${body.orEmpty()}", e)
            toast(R.string.calendar_connect_failed, e.message.orEmpty())
            false
        }
    }

    /**
     * 지금까지 기록한 운동 중 캘린더에 없는 날짜를 전부 넣는다. 결과는 토스트로 알린다.
     * 로컬에 없는 과거 기록도 포함하려고 먼저 Firestore 전체를 받아 둔다.
     */
    fun syncCalendarNow(
        onNeedsConsent: (android.app.PendingIntent) -> Unit,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                when (val access = calendarSync.requestAccess()) {
                    is GoogleCalendarSync.Access.Granted -> {
                        repository.fetchAllFromFirebase()
                        val result = calendarSync.syncAll(access.token, dailyRecordDao.getAllWithExercise())
                        // 이용권 일정도 같이 맞춘다 (연동을 켜기 전에 등록한 것이 여기서 들어간다).
                        // 여기서 실패해도 앞의 운동 일정은 이미 들어갔으니 전체를 실패로 보고하지 않는다.
                        val passesChanged = try {
                            calendarSync.syncAllPasses(access.token, passRepository.getAll())
                        } catch (e: Exception) {
                            Log.w("GoogleCalendarSync", "pass sync failed: ${e.message}", e)
                            null
                        }
                        when {
                            passesChanged == null ->
                                toast(R.string.calendar_sync_partial, result.added, result.updated)
                            result.added == 0 && result.updated == 0 && passesChanged == 0 ->
                                toast(R.string.calendar_sync_nothing)
                            else -> toast(R.string.calendar_sync_done, result.added, result.updated + passesChanged)
                        }
                    }
                    is GoogleCalendarSync.Access.NeedsConsent -> onNeedsConsent(access.pendingIntent)
                    is GoogleCalendarSync.Access.Failed ->
                        toast(R.string.calendar_sync_failed, access.error.message.orEmpty())
                }
            } catch (e: GoogleCalendarSync.ConsentRequiredException) {
                // 캐시된 토큰이 죽어 있던 경우. 동의가 끝나면 화면이 동기화를 다시 부른다.
                onNeedsConsent(e.pendingIntent)
            } catch (e: Exception) {
                val body = (e as? retrofit2.HttpException)?.response()?.errorBody()?.string()
                Log.w("GoogleCalendarSync", "sync failed: ${e.message} ${body.orEmpty()}", e)
                // "Unable to resolve host" 같은 영어 원문 대신, 네트워크 오류면 그렇다고 말한다
                if (e is java.io.IOException) toast(R.string.calendar_sync_failed_network)
                else toast(R.string.calendar_sync_failed, e.message.orEmpty())
            }
            onDone()
        }
    }

    fun logout(context: Context, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                _isLoggingOut.value = true
                // 1. Firebase 로그아웃 (이건 기본적으로 비동기지만 안전하게 처리)
                auth.signOut()

                val credentialManager = CredentialManager.create(context)
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    // Credential 삭제 실패는 무시해도 괜찮습니다.
                    e.printStackTrace()
                }


                // 2. Room DB 삭제 작업을 백그라운드 스레드(IO)에서 실행
                withContext(Dispatchers.IO) {
                    repository.clearAllLocalData()
                }
                GoalReminder.cancel(context)
                // 다음 계정이 이 계정의 캘린더에 쓰지 않도록 연동 설정도 지운다
                calendarSync.clear()
                // 메모리에 든 AI 평가도 비운다. 남의 평가가 다음 계정 패널에 보이면 안 된다
                _periodEvaluations.value = emptyMap()
                // 가입 도중(2단계)에 로그아웃한 상태가 다음 계정에 남지 않게 한다
                showAiContextSetupDialog = false
                loadedEvaluationKeys.clear()
                recentRecordsSynced = false
                initialLoadShown = false
                expandedWeeks = emptySet()
                expandedMonths = emptySet()
                expandedYears = emptySet()
                // 여기만 observeTodayRecordForWidget()에 맡기지 않고 직접 부른다.
                // 로그아웃 직후에는 화면이 넘어가면서 ViewModel이 정리될 수 있어,
                // Room 변경 통지가 도착하기 전에 관찰이 끊기면 이전 사용자의 순칼로리가
                // 홈 화면에 그대로 남는다. 남의 기록이 보이는 쪽은 감수할 수 없다.
                TodayWidget.refresh(context)
                _isLoggingOut.value = false // 로딩 종료
                onResult(true)

            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false)
            } finally {
                _isLoggingOut.value = false
            }
        }
    }

    // 👑 유저가 화면에서 구독하기 버튼을 누를 때 호출할 함수
    fun startSubscription(activity: android.app.Activity) {
        billingManager.launchBillingFlow(activity, PRODUCT_ID_MONTHLY)
    }

    /**
     * 👑 결제 성공 직후 서버에 구매를 검증받고 로컬 DB를 맞춘다.
     *
     * Firestore의 isSubscribed는 더 이상 앱이 쓰지 않는다.
     * 구매 토큰을 서버에 넘기면 서버가 Play에 직접 확인해서 기록한다.
     */
    private fun updateSubscriptionStatus(purchaseToken: String) = viewModelScope.launch {
        val verified = subscriptionVerifier.verify(purchaseToken)

        if (verified == null) {
            // 서버가 판단하지 못했다. 결제 자체는 끝났으므로 실패라고 말하지 않는다.
            // 다음 실행 때 syncSubscriptionStatus가 다시 확인해서 반영한다.
            toast(R.string.toast_subscription_verify_pending)
            return@launch
        }

        applySubscriptionLocally(verified)
        if (verified) toast(R.string.toast_premium_activated)
    }

    /**
     * 앱을 켤 때 구독 상태를 서버 기준으로 다시 맞춘다.
     *
     * 구매 토큰만 앱이 찾아서 넘기고, 유효한지는 서버가 판단한다.
     */
    fun syncSubscriptionStatus() = viewModelScope.launch {
        val user = auth.currentUser ?: return@launch

        // 무제한 사용자는 결제와 무관하게 구독자로 보이게 한다 (화면 표시용).
        // 서버는 unlimited_users 컬렉션을 따로 보므로 Firestore에 쓸 필요가 없다.
        if (adminManager.isUnlimited(user.email)) {
            applySubscriptionLocally(true)
            return@launch
        }

        billingManager.queryActivePurchaseToken { result ->
            // 조회 자체가 실패했으면 아무것도 하지 않는다.
            // 여기서 "구매 없음"으로 처리하면 정상 구독자의 구독이 서버에서 풀린다.
            val purchaseToken = result.getOrElse { return@queryActivePurchaseToken }

            viewModelScope.launch {
                val verified = subscriptionVerifier.verify(purchaseToken) ?: return@launch
                applySubscriptionLocally(verified)
            }
        }
    }

    /** 서버가 판단한 구독 여부를 로컬 Room에 반영한다. 화면은 이 값을 본다. */
    private suspend fun applySubscriptionLocally(isSubscribed: Boolean) {
        userProfileDao.getProfile()?.let {
            userProfileDao.insertProfile(it.copy(isSubscribed = isSubscribed))
        }
    }
}