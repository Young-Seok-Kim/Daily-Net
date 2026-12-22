package com.youngs.dailynet.ui.view

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.youngs.dailynet.R
import com.youngs.dailynet.data.model.AiScreenTypes
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.util.FavoriteRank
import com.youngs.dailynet.util.MealPhoto
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.HealthStepReader
import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.ReceiptShare
import com.youngs.dailynet.util.ScaleVideo
import com.youngs.dailynet.util.ScaleVideoLabels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * "yyyy-MM-dd" 날짜를 [days]일만큼 옮긴다. 형식이 깨져 있으면 null.
 * 상세 화면에서 좌우 스와이프로 전날·다음날을 열 때 쓴다.
 */
private fun shiftDate(date: String, days: Int): String? {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val parsed = runCatching { fmt.parse(date) }.getOrNull() ?: return null
    val cal = Calendar.getInstance().apply {
        time = parsed
        add(Calendar.DAY_OF_MONTH, days)
    }
    return fmt.format(cal.time)
}

/** 사진으로 메뉴를 채울 수 있는 항목. 운동·비고는 사진으로 알아낼 수 없어 제외한다. */
private val MEAL_PHOTO_FIELDS = setOf("breakfast", "lunch", "dinner", "snack")

/**
 * 갤러리에서 한 번에 고를 수 있는 사진 장수. 서버 `extractMeal.js`의 MAX_IMAGES와 같아야 한다.
 * 한 끼를 그 이상 찍는 일은 없고, 장수가 늘수록 요청 본문과 응답 시간만 는다.
 */
private const val MAX_GALLERY_PHOTOS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyRecordScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToWeightTrend: (String) -> Unit = {},
    isReadOnly: Boolean = false,
    /**
     * 우하단 AI 질문 버튼을 둘지. 입력 화면과 상세 화면 모두 둔다.
     * 고치고 아직 분석/저장을 안 한 상태는 버튼을 숨기지 않고 눌렀을 때 안내한다
     * ([MainViewModel.recordDirty] 참고). 버튼 자체를 빼야 하는 화면만 false로 넘긴다.
     */
    showAiFab: Boolean = true,
    /**
     * 걸음수 칸 아래 운동 이용권 남은 양 한 줄을 둘지. 오늘 입력 화면에서만 의미가 있다 —
     * 지난 날짜를 여는 상세 화면에서는 "며칠 남음"이 그 날과 무관한 지금 값이라 헷갈린다.
     */
    showPassHint: Boolean = true,
    /**
     * 좌우로 스와이프했을 때 열 날짜를 넘겨준다. 왼쪽으로 밀면 다음날, 오른쪽으로 밀면 전날.
     * null이면 스와이프를 받지 않는다 (오늘의 정산 입력 화면처럼 날짜가 고정된 경우).
     * 오늘보다 뒤의 날짜로는 넘어가지 않는다.
     */
    onSwipeDate: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by mainViewModel.uiState.collectAsState()
    val passUsages by mainViewModel.passUsages.collectAsState()
    val goals by mainViewModel.goals.collectAsState()
    val justFinishedAnalysis by mainViewModel.shouldStreamResult.collectAsState()
    val recordLoadToken by mainViewModel.recordLoadToken.collectAsState()
    // 수정했는데 아직 분석/저장을 안 눌렀는지. AI 질문 버튼이 이걸 보고 시트 대신 안내를 띄운다
    val recordDirty by mainViewModel.recordDirty.collectAsState()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val healthReader = remember { HealthStepReader(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // 권한 결과 후 재실행 트리거
    var stepRetryKey by remember { mutableStateOf(0) }
    // 권한 팝업은 화면당 한 번만 (토큰 변화로 이펙트가 재실행돼도 중복으로 뜨지 않게)
    var permissionRequested by remember { mutableStateOf(false) }
    // 과거 데이터 읽기 권한도 화면당 한 번만 요청 (거부하면 그냥 읽어보고 넘어간다)
    var historyRequested by remember { mutableStateOf(false) }

    // ── 음식 사진으로 메뉴 채우기 ─────────────────────────────────────
    // 어느 항목에서 카메라를 열었는지 기억해 두고, 촬영이 끝나면 그 항목에 결과를 넣는다.
    val photoProcessingField by mainViewModel.photoProcessingField.collectAsState()
    var pendingPhotoField by remember { mutableStateOf<String?>(null) }

    // 앱 내 카메라를 열어 둘 항목. null이면 닫힌 상태.
    // 시스템 카메라 앱을 인텐트로 띄우면 셔터음을 끌 수 없어서 CameraX로 직접 찍는다.
    var cameraField by remember { mutableStateOf<String?>(null) }
    val cameraDeniedMessage = stringResource(R.string.camera_permission_denied)
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val field = pendingPhotoField
        if (granted && field != null) {
            cameraField = field
        } else {
            // 거부하면 갤러리 경로는 그대로 열려 있다고 알려준다
            Toast.makeText(context, cameraDeniedMessage, Toast.LENGTH_LONG).show()
            pendingPhotoField = null
        }
    }

    cameraField?.let { field ->
        MealCameraScreen(
            onCaptured = {
                cameraField = null
                pendingPhotoField = null
                mainViewModel.extractMealFromPhoto(listOf(MealPhoto.createTempImageUri(context)), field)
            },
            onDismiss = {
                cameraField = null
                pendingPhotoField = null
            }
        )
    }

    // 갤러리 선택. 사진 선택 도구는 권한이 필요 없고, 고른 사진만 앱에 넘어온다.
    // 한 끼를 접시별로 여러 장 찍어두는 경우가 많아 여러 장을 한 번에 고를 수 있게 한다.
    // 고른 사진은 한 요청에 묶여 가므로 서버 호출은 한 번이다 (상한은 서버 MAX_IMAGES와 같다).
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_GALLERY_PHOTOS)
    ) { uris ->
        val field = pendingPhotoField
        if (uris.isNotEmpty() && field != null) {
            mainViewModel.extractMealFromPhoto(uris, field)
        }
        pendingPhotoField = null
    }

    // 📷을 누르면 카메라/갤러리 중 무엇으로 가져올지 먼저 묻는다
    var photoSourceField by remember { mutableStateOf<String?>(null) }

    // ── 입력 즐겨찾기 ─────────────────────────────────────────────
    // 칸 아래 칩 줄이 진입점이고, "더보기"를 누른 칸 이름을 기억해 그 칸의 시트를 띄운다.
    val favoriteMeals by mainViewModel.favoriteMeals.collectAsState()
    val favoriteExercises by mainViewModel.favoriteExercises.collectAsState()
    var favoriteSheetField by remember { mutableStateOf<String?>(null) }

    // 운동 추천 시트 (운동 칸 아래 "뭐 하지?")
    var showExerciseSuggest by rememberSaveable { mutableStateOf(false) }
    if (showExerciseSuggest) {
        ExerciseSuggestSheet(
            mainViewModel = mainViewModel,
            exercise = uiState.exercise,
            contextData = remember(uiState, passUsages) { AiAskContext.dailyRecord(uiState, passUsages) },
            onDismiss = { showExerciseSuggest = false }
        )
    }

    favoriteSheetField?.let { field ->
        val category = mainViewModel.categoryList.firstOrNull { it.fieldName == field }
        val isMeal = FavoriteItemEntity.kindOf(field) == FavoriteItemEntity.KIND_MEAL
        FavoriteSheet(
            field = field,
            fieldLabel = category?.let { stringResource(it.labelRes) } ?: field,
            items = if (isMeal) favoriteMeals else favoriteExercises,
            onDismiss = { favoriteSheetField = null },
            onInsert = { mainViewModel.insertFavorites(field, it) },
            onPin = { item, pinned -> mainViewModel.pinFavorite(item, field, pinned) },
            onHide = { mainViewModel.hideFavorite(it) },
            onAdd = { text ->
                val kind = FavoriteItemEntity.kindOf(field) ?: return@FavoriteSheet
                mainViewModel.addFavorite(kind, text)
            }
        )
    }

    photoSourceField?.let { field ->
        PhotoSourceSheet(
            title = stringResource(R.string.photo_source_title),
            subtitle = stringResource(R.string.photo_source_desc),
            gallerySubtitle = stringResource(R.string.photo_source_gallery_desc_meal),
            onCamera = {
                photoSourceField = null
                pendingPhotoField = field
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    cameraField = field
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onGallery = {
                photoSourceField = null
                pendingPhotoField = field
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { photoSourceField = null }
        )
    }

    // Health Connect 권한 런처
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { _ -> stepRetryKey++ }

    // 화면에 열려 있는 날짜의 걸음 수를 Health Connect에서 읽어 반영한다.
    // 오늘이면 최신값으로 갱신, 과거 날짜면 비어 있을 때만 채운다 (판단은 ViewModel이 함)
    //
    // 💡 recordLoadToken을 key에 넣는 이유:
    //    prepareDailyRecordData()가 uiState를 통째로 갈아끼우기 때문에, 그보다 먼저 걸음수를
    //    읽어 넣으면 0으로 덮여버린다. 로드가 끝난 뒤 한 번 더 읽어서 반영한다.
    //    (이전에는 "오늘 저장된 기록이 있을 때만" 걸음수가 보이던 원인)
    LaunchedEffect(uiState.date, stepRetryKey, recordLoadToken) {
        if (isReadOnly) return@LaunchedEffect
        if (uiState.date.isEmpty()) return@LaunchedEffect
        if (!healthReader.sdkAvailable()) return@LaunchedEffect

        val targetDate = uiState.date

        if (!healthReader.hasPermission()) {
            if (!permissionRequested) {
                permissionRequested = true
                // 기기가 지원하면 과거 데이터 읽기 권한까지 한 번에 요청한다
                healthPermissionLauncher.launch(healthReader.permissionsToRequest())
            }
            return@LaunchedEffect
        }

        // 30일보다 오래된 날짜는 과거 데이터 읽기 권한이 있어야 조회된다.
        // 아직 안 물어봤다면 요청하고, 결과가 오면 stepRetryKey가 바뀌어 이 이펙트가 다시 돈다.
        // (거부당한 경우엔 historyRequested가 true라 그냥 읽어보고 넘어간다)
        if (!historyRequested &&
            healthReader.isBeyondDefaultWindow(targetDate) &&
            healthReader.historySupported() &&
            !healthReader.hasHistoryPermission()
        ) {
            historyRequested = true
            healthPermissionLauncher.launch(setOf(healthReader.historyPermission))
            return@LaunchedEffect
        }

        healthReader.getStepsForDate(targetDate)?.let {
            mainViewModel.applyAutoSteps(targetDate, it.toInt())
        }
    }

    /** 걸음수 새로고침 버튼: 권한이 없으면 요청하고, 있으면 그날 값으로 강제 갱신 */
    fun refreshSteps() {
        val targetDate = uiState.date
        scope.launch {
            if (!healthReader.sdkAvailable()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.steps_health_connect_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            if (!healthReader.hasPermission()) {
                healthPermissionLauncher.launch(healthReader.permissionsToRequest())
                return@launch
            }
            // 오래된 날짜인데 과거 데이터 권한이 없으면 먼저 요청한다 (버튼을 눌렀으니 다시 물어봐도 된다)
            if (healthReader.isBeyondDefaultWindow(targetDate) &&
                healthReader.historySupported() &&
                !healthReader.hasHistoryPermission()
            ) {
                healthPermissionLauncher.launch(setOf(healthReader.historyPermission))
                return@launch
            }
            val steps = healthReader.getStepsForDate(targetDate)
            if (steps == null) {
                Toast.makeText(
                    context,
                    context.getString(R.string.steps_load_failed),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                mainViewModel.applyAutoSteps(targetDate, steps.toInt(), force = true)
                Toast.makeText(
                    context,
                    context.getString(R.string.steps_reloaded, steps),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    BackHandler(enabled = true) {
        if (uiState.analyzing) {
            // 분석 중 이탈하면 결과를 못 보므로 붙잡아 둔다
            Toast.makeText(
                                    context,
                                    context.getString(R.string.analyzing_wait),
                                    Toast.LENGTH_SHORT
                                ).show()
        } else {
            mainViewModel.clearTodayDraft()
            onBack()
        }
    }

    var weightInput by remember { mutableStateOf("") }
    val weightHint by mainViewModel.weightHint.collectAsState()
    val weightHintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val weightHintTransformation = remember(weightHint, weightHintColor) {
        EmptyHintTransformation(if (weightHint > 0f) formatWeight(weightHint) else "", weightHintColor)
    }

    // 걸음수 입력창 표시값 (0이면 빈칸)
    val stepsText = if (uiState.steps > 0) uiState.steps.toString() else ""

    LaunchedEffect(uiState.weight) {
        // 칸의 글자가 이미 같은 값이면 사용자가 치는 중인 것이니 건드리지 않는다.
        // 덮어쓰면 "92."의 점이 사라져, 빠르게 친 92.2가 922가 된다.
        if ((weightInput.toFloatOrNull() ?: 0f) == uiState.weight) return@LaunchedEffect
        if (uiState.weight > 0f) {
            weightInput = formatWeight(uiState.weight)
        } else if (uiState.weight == 0f) {
            weightInput = ""
        }
    }

    // ── 그날의 칼로리 요약 ──
    // 순칼로리는 지금까지 AI 레포트 '본문 글' 안에만 있어서 한눈에 안 들어왔다.
    // 숫자만 따로 뽑아 상단바와 결과 카드 맨 위에 크게 보여준다.
    val hasCalorieResult = uiState.finalized || uiState.analysisResult.isNotEmpty()
    val calorieColor = DnTheme.net.of(uiState.netCalories)

    // ── 결산 영수증 공유 ──
    // 문구는 언어마다 달라서 화면에서 채워 넣는다. 숫자 매기기(DailyReceiptBuilder)와
    // 그리기(DailyReceiptImage)는 화면 밖에 두어 테스트로 못박는다.
    val receiptLabels = ReceiptLabels(
        title = stringResource(R.string.receipt_title),
        badge = stringResource(R.string.receipt_badge),
        serialPrefix = stringResource(R.string.receipt_serial_prefix),
        columnItem = stringResource(R.string.receipt_column_item),
        columnKcal = stringResource(R.string.receipt_column_kcal),
        breakfast = stringResource(R.string.report_breakfast),
        lunch = stringResource(R.string.report_lunch),
        dinner = stringResource(R.string.report_dinner),
        snack = stringResource(R.string.report_snack),
        exercise = stringResource(R.string.receipt_exercise),
        bmr = stringResource(R.string.receipt_bmr),
        netLabel = stringResource(R.string.receipt_net_label),
        badgeDeficit = stringResource(R.string.receipt_badge_deficit),
        badgeSurplus = stringResource(R.string.receipt_badge_surplus),
        macroTitle = stringResource(R.string.receipt_macro_title),
        intakeTotalFormat = stringResource(R.string.receipt_intake_total),
        aiTitle = stringResource(R.string.receipt_ai_title),
        footer = stringResource(R.string.receipt_footer),
        macroCarb = stringResource(R.string.macro_carb_full),
        macroProtein = stringResource(R.string.macro_protein_full),
        macroFat = stringResource(R.string.macro_fat_full),
        hourUnit = stringResource(R.string.unit_hour),
        minuteUnit = stringResource(R.string.unit_minute)
    )
    val shareChooserTitle = stringResource(R.string.receipt_share)
    val shareFailedText = stringResource(R.string.receipt_share_failed)
    val shareEmptyText = stringResource(R.string.receipt_share_empty)

    fun shareReceipt() {
        val snapshot = uiState
        val labels = receiptLabels
        // 결과가 없는 날은 영수증에 찍을 숫자가 없다. 상단바 버튼도 이 조건으로 숨긴다
        if (!hasCalorieResult) {
            Toast.makeText(context, shareEmptyText, Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
                val receipt = DailyReceiptBuilder.build(snapshot, labels, Locale.getDefault())
                // 그리기는 8MB짜리 Bitmap을 만든다 — 화면 스레드에서 하지 않는다
                val bitmap = withContext(Dispatchers.Default) {
                    DailyReceiptImage.render(receipt, labels)
                }
                val file = withContext(Dispatchers.IO) {
                    ReceiptShare.save(context, bitmap, snapshot.date)
                }
                bitmap.recycle()
                val chooser = ReceiptShare.chooser(context, file, shareChooserTitle)
                if (activity != null) {
                    activity.startActivity(chooser)
                } else {
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, shareFailedText, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── 저울 영상 공유 · 미리보기 ──
    // 항목별 결과(b33~)가 있어야 저울을 그릴 수 있다. 그 전 기록은 영수증만 공유한다
    val scaleDetail = uiState.analysisDetail?.takeIf { it.isRenderable }
    var showShareSheet by remember { mutableStateOf(false) }
    var makingVideo by remember { mutableStateOf(false) }
    var showNetPreview by rememberSaveable { mutableStateOf(false) }
    val videoLabels = ScaleVideoLabels(
        title = stringResource(R.string.scale_video_title),
        date = DailyReceiptBuilder.receiptDateText(uiState.date, Locale.getDefault()),
        intake = stringResource(R.string.scale_in),
        burned = stringResource(R.string.scale_out),
        deficit = stringResource(R.string.receipt_badge_deficit),
        surplus = stringResource(R.string.receipt_badge_surplus),
        footer = stringResource(R.string.receipt_footer)
    )
    val videoShareTitle = stringResource(R.string.share_video)
    val videoFailedText = stringResource(R.string.share_video_failed)

    fun shareVideo() {
        val detail = scaleDetail ?: return
        val date = uiState.date
        val labels = videoLabels
        if (makingVideo) return
        makingVideo = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.Default) {
                    ReceiptShare.videoFile(context, date).also {
                        ScaleVideo.encode(it, NetScaleStory(scaleItemsOf(detail)), labels)
                    }
                }
                val chooser = ReceiptShare.chooser(context, file, videoShareTitle, ReceiptShare.MIME_VIDEO)
                if (activity == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                (activity ?: context).startActivity(chooser)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, videoFailedText, Toast.LENGTH_SHORT).show()
            } finally {
                makingVideo = false
            }
        }
    }

    if (showShareSheet) {
        DnActionSheet(
            title = stringResource(R.string.share_title),
            onDismiss = { showShareSheet = false },
            actions = listOf(
                DnSheetAction(
                    title = stringResource(R.string.receipt_share),
                    subtitle = stringResource(R.string.share_receipt_desc),
                    leading = { Text("🧾", style = MaterialTheme.typography.titleMedium) },
                    onClick = {
                        showShareSheet = false
                        shareReceipt()
                    }
                ),
                DnSheetAction(
                    title = videoShareTitle,
                    subtitle = stringResource(R.string.share_video_desc),
                    leading = { Text("⚖️", style = MaterialTheme.typography.titleMedium) },
                    onClick = {
                        showShareSheet = false
                        shareVideo()
                    }
                )
            )
        )
    }

    if (showNetPreview && scaleDetail != null) {
        val allRecords by mainViewModel.allDailyRecord.collectAsState()
        val lookup by mainViewModel.previewLookup.collectAsState()
        NetPreviewSheet(
            detail = scaleDetail,
            // 체중을 안 잰 날은 분석이 쓴 것과 같은 이전 체중으로 센다
            weight = if (uiState.weight > 0f) uiState.weight else weightHint,
            pastSports = remember(allRecords) { NetPreview.pastSports(allRecords) },
            foods = favoriteMeals,
            lookup = lookup,
            onLookupSport = mainViewModel::lookupPreviewSport,
            onLookupFood = mainViewModel::lookupPreviewFood,
            onDismiss = { showNetPreview = false }
        )
    }

    // 리포트에서 누른 항목. 있으면 kcal 수정 창이 뜬다
    var editTarget by remember { mutableStateOf<ReportEditTarget?>(null) }

    // ── 분석 완료 연출 ──
    val scrollState = rememberScrollState()
    var resultCardY by remember { mutableStateOf(0) }
    var showJustDoneBadge by remember { mutableStateOf(false) }

    LaunchedEffect(justFinishedAnalysis) {
        if (!justFinishedAnalysis) return@LaunchedEffect
        // 1) 진동으로 "끝났다"를 몸으로 알림
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        // 2) 결과 카드에 "방금 완료" 배지 표시
        showJustDoneBadge = true
        // 3) 카드 등장 애니메이션(500ms)이 끝나야 위치와 스크롤 범위가 확정된다.
        //    그 전에 스크롤하면 maxValue가 아직 작아서 도중에 멈춘다.
        delay(600)
        // 위치를 못 쟀으면 맨 아래로 (결과 카드가 화면 마지막 요소라 어차피 보인다)
        scrollState.animateScrollTo(if (resultCardY > 0) resultCardY else scrollState.maxValue)
        delay(6000)
        showJustDoneBadge = false
        mainViewModel.onResultStreamed()
    }

    // ── 좌우 스와이프로 전날·다음날 이동 ──
    // 손가락을 따라 본문이 옆으로 밀리고, 폭의 1/4 넘게 밀면 그 방향의 날짜로 넘어간다.
    // 넘어갈 때는 본문이 화면 밖으로 빠졌다가 반대쪽에서 새 날짜가 들어오는 것처럼 보이게 한다.
    val swipeOffset = remember { Animatable(0f) }
    var contentWidth by remember { mutableStateOf(0) }
    val swipeEnabled = onSwipeDate != null && !uiState.analyzing && uiState.date.isNotEmpty()

    fun finishSwipe() {
        val width = contentWidth.toFloat()
        val offset = swipeOffset.value
        val threshold = width / 4f
        // 왼쪽으로 밀면(offset < 0) 다음날, 오른쪽으로 밀면 전날
        val step = when {
            offset < -threshold -> 1
            offset > threshold -> -1
            else -> 0
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val target = if (step == 0) null else shiftDate(uiState.date, step)
        // 오늘 이후로는 기록이 없으므로 넘어가지 않고 제자리로 돌려놓는다
        if (target == null || target > today || onSwipeDate == null) {
            scope.launch { swipeOffset.animateTo(0f, tween(250)) }
            return
        }
        scope.launch {
            // 현재 본문을 민 방향으로 마저 내보낸다
            swipeOffset.animateTo(-step * width, tween(180))
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSwipeDate(target)
            // 새 날짜 본문은 반대쪽에서 들어온다
            swipeOffset.snapTo(step * width)
            swipeOffset.animateTo(0f, tween(250))
        }
    }

    // 즐겨찾기 칩 줄(가로 스크롤)은 자기 위에서 시작된 가로 드래그를 전부 가져가 버려서,
    // 그 위에서 밀면 위 pointerInput까지 오지 않아 날짜가 안 넘어갔다 (칩 줄이 칸마다 있어 오늘 입력 화면은 거의 다 막혔다).
    // 칩 줄이 끝까지 스크롤돼 더 못 먹은 만큼은 여기로 올라오니, 그걸 본문 스와이프로 넘긴다.
    // 한 번 본문이 밀리기 시작하면 그 뒤로는 칩 줄 대신 본문이 가로 드래그를 전부 가져가고, 손을 떼면 같은 finishSwipe()로 마무리한다.
    val swipeNestedScroll = remember(swipeEnabled) {
        object : NestedScrollConnection {
            private fun horizontalDrag(available: Offset, source: NestedScrollSource): Boolean =
                swipeEnabled && source == NestedScrollSource.UserInput && available.x != 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!horizontalDrag(available, source) || swipeOffset.value == 0f) return Offset.Zero
                scope.launch { swipeOffset.snapTo(swipeOffset.value + available.x) }
                return Offset(available.x, 0f)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!horizontalDrag(available, source)) return Offset.Zero
                scope.launch { swipeOffset.snapTo(swipeOffset.value + available.x) }
                return Offset(available.x, 0f)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (swipeOffset.value == 0f) return Velocity.Zero
                finishSwipe()
                // 본문이 넘어가는 중이니 칩 줄은 튕기지 않게 속도를 다 먹는다
                return available
            }
        }
    }

    // ViewModel 토스트는 MainActivity가 한 곳에서 받는다 (화면마다 받으면 안 받는 화면에서 묵힌다).
    // 분석이 끝나도 자동으로 뒤로가지 않는다. 기록은 이미 저장됐고, 결과를 읽은 뒤 직접 뒤로간다.
    Box(modifier = Modifier.fillMaxSize()) {

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            // 이 날 정산에 대해 바로 묻는 AI 버튼.
            // 글을 고치고 아직 분석/저장을 안 했으면 새 글과 예전 칼로리·리포트가 어긋난 채 넘어가므로
            // 시트를 열지 않고 "먼저 분석/저장" 스낵바를 띄운다. 분석이 끝나면 다시 열린다.
            floatingActionButton = {
                if (showAiFab) {
                    val askBlockedText = stringResource(R.string.ai_ask_blocked_unsaved)
                    AiAskFab(
                        mainViewModel = mainViewModel,
                        screenType = AiScreenTypes.DAILY_RECORD,
                        screenTitle = stringResource(
                            R.string.ai_screen_daily_record,
                            "${uiState.date} ${getDayOfWeekText(uiState.date)}".trim()
                        ),
                        contextData = remember(uiState, passUsages) { AiAskContext.dailyRecord(uiState, passUsages) },
                        onBlockedClick = if (recordDirty) {
                            {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(askBlockedText)
                                }
                            }
                        } else {
                            null
                        }
                    )
                }
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Column {
                            Text(
                                text = "${uiState.date} ${getDayOfWeekText(uiState.date)}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            // 💡 스크롤 위치와 상관없이 그날의 순칼로리가 항상 보이도록 상단바에 함께 표시
                            if (hasCalorieResult) {
                                Text(
                                    text = stringResource(
                                        R.string.net_calories_value,
                                        uiState.netCalories
                                    ),
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = calorieColor
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (uiState.analyzing) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.analyzing_wait),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                mainViewModel.clearTodayDraft()
                                onBack()
                            }
                        }) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    },
                    actions = {
                        // 이 날짜의 결산을 영수증 이미지로 공유한다. 결과가 없으면 숨긴다
                        if (hasCalorieResult) {
                            IconButton(
                                onClick = { if (scaleDetail != null) showShareSheet = true else shareReceipt() },
                                enabled = !uiState.analyzing && !makingVideo
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = stringResource(R.string.receipt_share)
                                )
                            }
                        }
                        // 이 날짜를 기준으로 몸무게 추이 그래프를 연다
                        IconButton(onClick = { onNavigateToWeightTrend(uiState.date) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_weight_chart),
                                contentDescription = stringResource(R.string.weight_trend_title)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .onSizeChanged { contentWidth = it.width }
                    // 칩 줄 등 자식 가로 스크롤이 남긴 드래그를 받는다 (위 swipeNestedScroll 참고)
                    .nestedScroll(swipeNestedScroll)
                    // 가로 드래그만 받는다. 세로 스크롤은 아래 verticalScroll이 그대로 가져간다.
                    .pointerInput(swipeEnabled) {
                        if (!swipeEnabled) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = { finishSwipe() },
                            onDragCancel = { scope.launch { swipeOffset.animateTo(0f, tween(250)) } }
                        ) { change, dragAmount ->
                            change.consume()
                            scope.launch { swipeOffset.snapTo(swipeOffset.value + dragAmount) }
                        }
                    }
                    .graphicsLayer {
                        translationX = swipeOffset.value
                        // 멀리 밀수록 옅어져서 "넘어간다"는 느낌을 준다
                        val w = contentWidth.toFloat().coerceAtLeast(1f)
                        alpha = 1f - (abs(swipeOffset.value) / w) * 0.6f
                    }
                    .verticalScroll(scrollState)
                    // 아래 AI 버튼(60dp)이 마지막 카드를 가리지 않게 바닥을 띄운다
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp)
            ) {
                GoalCheckList(
                    goals = goals,
                    date = uiState.date,
                    onToggle = { goal, done -> mainViewModel.saveGoal(goal.withDone(uiState.date, done)) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { text ->
                        if (text.isEmpty() || text.matches(Regex("""^\d*\.?\d*$"""))) {
                            weightInput = text
                            mainViewModel.updateField("weight", text)
                        }
                    },
                    label = { Text(stringResource(R.string.weight_label)) },
                    // 이전 체중이 있으면 그 숫자가 힌트로 보이므로 예시 문구는 없을 때만
                    placeholder = if (weightHint > 0f) null else {
                        { Text(stringResource(R.string.weight_placeholder)) }
                    },
                    trailingIcon = { Text("kg", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    visualTransformation = weightHintTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !isReadOnly
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                mainViewModel.categoryList.forEach { category ->
                    OutlinedTextField(
                        value = when (category.fieldName) {
                            "breakfast" -> uiState.breakfast
                            "lunch" -> uiState.lunch
                            "dinner" -> uiState.dinner
                            "snack" -> uiState.snack
                            "exercise" -> uiState.exercise
                            "remark" -> uiState.remark
                            else -> ""
                        },
                        onValueChange = { mainViewModel.updateField(category.fieldName, it) },
                        label = { Text(stringResource(category.labelRes)) },
                        placeholder = { Text(stringResource(category.hintRes)) },
                        // 식사 항목에만 카메라를 붙인다. 운동·비고는 사진으로 알아낼 수 없다.
                        trailingIcon = {
                            if (!isReadOnly && category.fieldName in MEAL_PHOTO_FIELDS) {
                                if (photoProcessingField == category.fieldName) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    IconButton(onClick = {
                                        photoSourceField = category.fieldName
                                    }) {
                                        Text("📷")
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        minLines = if (category.fieldName == "remark") 3 else 1,
                        enabled = !isReadOnly
                    )

                    // 즐겨찾기 칩 줄. 식사·운동 칸에만 있고, 정산이 끝난 날에는 넣을 수 없으니 숨긴다
                    val favoriteKind = FavoriteItemEntity.kindOf(category.fieldName)
                    if (!isReadOnly && favoriteKind != null) {
                        val source = if (favoriteKind == FavoriteItemEntity.KIND_MEAL) favoriteMeals else favoriteExercises
                        val ranked = remember(source, category.fieldName) {
                            FavoriteRank.rankForField(source, category.fieldName)
                        }
                        FavoriteChipRow(
                            field = category.fieldName,
                            items = ranked,
                            onChip = { mainViewModel.insertFavorites(category.fieldName, listOf(it.text)) },
                            onMore = { favoriteSheetField = category.fieldName },
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // 👣 걸음수 필드는 '운동' 바로 아래에 배치 (오늘이면 자동 기입, 직접 수정도 가능)
                    if (category.fieldName == "exercise") {
                        val isToday = uiState.date == mainViewModel.todayDate
                        // 지난 날짜에는 두지 않는다. 이제 무엇을 할지 묻는 기능이다
                        if (isToday && !isReadOnly) {
                            AssistChip(
                                onClick = {
                                    mainViewModel.openExerciseSuggest(uiState.date, uiState.exercise)
                                    showExerciseSuggest = true
                                },
                                enabled = !uiState.analyzing,
                                label = { Text(stringResource(R.string.suggest_open)) }
                            )
                        }
                        OutlinedTextField(
                            value = stepsText,
                            onValueChange = { text ->
                                if (text.isEmpty() || text.all { it.isDigit() }) {
                                    mainViewModel.updateField("steps", text)
                                }
                            },
                            label = { Text(stringResource(R.string.steps_label)) },
                            placeholder = { Text(stringResource(R.string.steps_placeholder)) },
                            supportingText = {
                                Text(
                                    stringResource(
                                        if (isToday) R.string.steps_support_today
                                        else R.string.steps_support_past
                                    )
                                )
                            },
                            trailingIcon = {
                                if (!isReadOnly) {
                                    IconButton(onClick = { refreshSteps() }) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = stringResource(R.string.cd_refresh_steps)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !isReadOnly
                        )
                        // 운동 이용권의 남은 양. 지금 적은 운동에 키워드가 있으면 "오늘 차감"이 붙는다
                        if (showPassHint) {
                            PassHintRow(
                                usages = passUsages,
                                exerciseText = uiState.exercise,
                                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 6.dp)
                            )
                        }
                    }
                }

                // 💡 읽기 전용 모드에서는 분석 버튼 숨기기
                if (!isReadOnly) {
                    // 사진을 읽는 동안은 정산을 막는다. 사진 결과가 입력창에 들어오기 전에 분석이
                    // 나가면 그 끼니가 빠진 채 정산되고, 뒤늦게 온 사진 텍스트는 결과와 어긋난다.
                    val photoBusy = photoProcessingField != null
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            activity?.let { mainViewModel.checkAndAnalyze(it) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !uiState.analyzing && !photoBusy
                    ) {
                        if (uiState.analyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            AnimatedAnalyzingText()
                        } else if (photoBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                stringResource(R.string.analyze_wait_photo),
                                style = MaterialTheme.typography.titleMedium
                            )
                        } else {
                            Text(
                                stringResource(
                                    if (uiState.analysisResult.isNotEmpty()) R.string.analyze_again
                                    else R.string.analyze_today
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                // AI 분석 결과 카드 (상세 보기에서도 표시)
                AnimatedVisibility(
                    visible = uiState.analysisResult.isNotEmpty(),
                    enter = fadeIn(animationSpec = tween(500)) +
                            expandVertically(animationSpec = tween(500)),
                    // 💡 스크롤 대상 위치는 여기서 재야 한다.
                    //    AnimatedVisibility 안쪽에 붙이면 positionInParent()가
                    //    스크롤 Column이 아니라 AnimatedVisibility 내부 기준(≈0)이 되어
                    //    자동 스크롤이 맨 위로 가버린다.
                    modifier = Modifier.onGloballyPositioned {
                        resultCardY = it.positionInParent().y.toInt()
                    }
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(24.dp))
                        // 제목 줄. 카드 안에 카드가 들어가지 않도록 바깥 카드는 없애고 제목만 둔다.
                        // 리포트 본문(AnalysisReport)이 끼니·운동·목표 카드를 배경 위에 직접 깐다.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, bottom = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ai_report_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (showJustDoneBadge) {
                                Spacer(modifier = Modifier.width(8.dp))
                                JustCompletedBadge()
                            }
                        }
                        // 항목별 결과(b33~)가 있으면 구조로 그려서 항목을 눌러 kcal을 고칠 수 있게 한다.
                        // 그 전에 분석한 기록은 텍스트뿐이라 장식만 걷어내고 카드 안에 보여준다.
                        val detail = uiState.analysisDetail
                        if (detail != null && detail.isRenderable) {
                            AnalysisReport(
                                detail = detail,
                                edited = uiState.resultEdited,
                                editable = !uiState.analyzing,
                                onEditItem = { editTarget = it },
                                playScale = justFinishedAnalysis,
                                onPreview = { showNetPreview = true }
                            )
                        } else {
                            LegacyReport(text = uiState.analysisResult)
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }

        // 리포트 항목의 kcal 수정 창
        editTarget?.let { target ->
            EditKcalDialog(
                target = target,
                onConfirm = { kcal ->
                    mainViewModel.updateItemKcal(target.section, target.index, kcal)
                    editTarget = null
                    // 무엇을 얼마로 고쳤는지 한 줄로 알린다. AI 값이 없는 옛 기록은 "수정됨" 만
                    val message = if (target.item.aiKcal > 0) {
                        context.getString(R.string.report_edit_snackbar, target.item.aiKcal, kcal)
                    } else {
                        context.getString(R.string.toast_result_edited)
                    }
                    scope.launch { snackbarHostState.showSnackbar(message) }
                },
                onDismiss = { editTarget = null }
            )
        }

        // 분석 중에는 화면 전체를 덮는 오버레이로 진행 상황을 확실히 보여준다
        if (uiState.analyzing) {
            AnalyzingOverlay()
        }
        if (makingVideo) DnBlockingOverlay(stringResource(R.string.share_video_making))
    }
}

/** "✅ 방금 완료!" 배지 — 결과가 새로 도착했음을 알린다 */
@Composable
private fun JustCompletedBadge() {
    val transition = rememberInfiniteTransition(label = "badge")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badgeAlpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
    ) {
        Text(
            text = stringResource(R.string.badge_just_done),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * 분석 중 전체 화면 오버레이.
 * 버튼 안의 작은 스피너만으로는 진행 여부를 알기 어려워서,
 * 경과 시간 + 단계별 문구로 "지금 뭘 하고 있는지"를 보여준다.
 */
@Composable
private fun AnalyzingOverlay() {
    val phases = listOf(
        stringResource(R.string.analyzing_step_1),
        stringResource(R.string.analyzing_step_2),
        stringResource(R.string.analyzing_step_3),
        stringResource(R.string.analyzing_step_4)
    )

    var elapsed by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsed++
        }
    }
    val phase = phases[(elapsed / 4).coerceAtMost(phases.lastIndex)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            // 오버레이가 떠 있는 동안 뒤쪽 입력창이 눌리지 않도록 터치를 모두 소비한다
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(52.dp),
                    strokeWidth = 4.dp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.analyzing_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Crossfade(targetState = phase, label = "phase") { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.analyzing_elapsed, elapsed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.analyzing_auto_move),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** "AI가 분석 중" + 점(...)이 순차적으로 깜빡이는 텍스트 */
@Composable
private fun AnimatedAnalyzingText() {
    val transition = rememberInfiniteTransition(label = "analyzing")
    val dotCount by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3.99f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots"
    )
    val dots = ".".repeat(dotCount.toInt())
    Text(
        text = stringResource(R.string.analyzing_inline) + dots,
        style = MaterialTheme.typography.titleMedium
    )
}

/** 55.0 → "55", 55.3 → "55.3" */
private fun formatWeight(kg: Float): String =
    if (kg % 1f == 0f) kg.toInt().toString() else kg.toString()

/**
 * 칸이 비었을 때 [hint]를 흐린 글씨로 보여준다. 실제 값은 빈칸 그대로다.
 * placeholder는 라벨이 있으면 칸을 눌러야만 보여서, 누르지 않아도 보이도록 이쪽을 쓴다.
 */
private class EmptyHintTransformation(
    private val hint: String,
    private val color: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isNotEmpty() || hint.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val shown = AnnotatedString(hint, SpanStyle(color = color))
        // 힌트 안으로는 커서가 들어갈 수 없다
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = 0
            override fun transformedToOriginal(offset: Int) = 0
        }
        return TransformedText(shown, mapping)
    }
}
