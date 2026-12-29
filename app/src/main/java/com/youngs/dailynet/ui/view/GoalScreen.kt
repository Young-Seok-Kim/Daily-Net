package com.youngs.dailynet.ui.view

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.util.FavoriteRank
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.GoalReminder
import com.youngs.dailynet.util.goalsOn
import com.youngs.dailynet.util.nextGoalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

/**
 * 날짜별 목표 목록·등록 화면. 설정 > 내 정보 > 날짜별 목표, 또는 홈의 목표 줄에서 들어온다.
 * 다가오는 것이 가까운 순으로 위, 지나간 하루짜리는 흐리게 아래.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    /** 홈의 "목표 추가"로 들어왔는지. 새 목표 시트를 바로 연다 */
    startAdding: Boolean = false
) {
    val goals by mainViewModel.goals.collectAsState()
    val today = remember { LocalDate.now() }

    LaunchedEffect(Unit) { mainViewModel.syncGoals() }
    BackHandler(enabled = true) { onBack() }

    val askPermission = rememberGoalPermissionRequest()

    var editing by remember {
        mutableStateOf(if (startAdding) GoalEntity(id = "", date = today.toString()) else null)
    }
    editing?.let { target ->
        val meals by mainViewModel.favorites.favoriteMeals.collectAsState()
        val exercises by mainViewModel.favorites.favoriteExercises.collectAsState()
        GoalEditSheet(
            initial = target,
            meals = meals,
            exercises = exercises,
            onPin = mainViewModel.favorites::pinFavorite,
            onHide = mainViewModel.favorites::hideFavorite,
            onAddFavorite = mainViewModel.favorites::addFavorite,
            onClearKcal = { mainViewModel.favorites.clearMyKcal(it.text) },
            onSave = { goal ->
                mainViewModel.saveGoal(goal)
                editing = null
                if (goal.remind) askPermission()
            },
            onDelete = {
                mainViewModel.deleteGoal(target.id)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.goal_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                // id가 비어 있으면 새 목표다
                onClick = { editing = GoalEntity(id = "", date = today.toString()) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.goal_add)) }
            )
        }
    ) { padding ->
        if (goals.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.goal_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val sorted = remember(goals, today) {
            val (upcoming, past) = goals.map { it to nextGoalDate(it, today) }.partition { it.second != null }
            upcoming.sortedWith(compareBy({ it.second }, { it.first.remindMinutes })) +
                past.sortedByDescending { it.first.date }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(sorted, key = { it.first.id }) { (goal, next) ->
                GoalCard(goal = goal, past = next == null, onClick = { editing = goal })
            }
        }
    }
}

/** 목표를 저장한 직후 부른다. 목표 알림을 켜 뒀는데 알림 권한이 없으면 그때 묻는다 */
@Composable
fun rememberGoalPermissionRequest(): () -> Unit {
    val context = LocalContext.current
    val deniedMessage = stringResource(R.string.reminder_permission_denied)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Toast.makeText(context, deniedMessage, Toast.LENGTH_LONG).show()
    }
    return {
        val missing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (missing && GoalReminder.isEnabled(context)) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun GoalCard(goal: GoalEntity, past: Boolean, onClick: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    DnCard(
        modifier = Modifier.clip(RoundedCornerShape(DnDimens.RadiusCard)).clickable(onClick = onClick),
        containerColor = if (past) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (past) muted else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = goalWhenText(goal) + " · " +
                        if (goal.remind) formatClock(goal.remindMinutes) else stringResource(R.string.goal_remind_off),
                    style = MaterialTheme.typography.labelMedium,
                    color = muted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            // 하루짜리는 그 날, 반복은 오늘 결과를 보여준다
            val day = if (goal.isRepeat) LocalDate.now().toString() else goal.date
            val failed = goal.isFailed(day)
            DnChip(
                text = stringResource(
                    when {
                        goal.isDone(day) -> R.string.goal_done
                        failed -> R.string.goal_failed
                        else -> goalLabel(goal)
                    }
                ),
                containerColor = if (failed) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (failed) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

private fun goalKindLabel(kind: String): Int =
    if (kind == GoalEntity.KIND_MEAL) R.string.goal_kind_meal else R.string.goal_kind_exercise

private fun mealLabel(meal: String): Int = when (meal) {
    "breakfast" -> R.string.report_breakfast
    "lunch" -> R.string.report_lunch
    "dinner" -> R.string.report_dinner
    else -> R.string.report_snack
}

/** 끼니를 골랐으면 "점심", 아니면 "운동"·"식단" */
private fun goalLabel(goal: GoalEntity): Int =
    if (goal.kind == GoalEntity.KIND_MEAL && goal.meal in GoalEntity.MEALS) mealLabel(goal.meal)
    else goalKindLabel(goal.kind)

private fun weekdayLabel(day: Int): String =
    DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, Locale.getDefault())

/** "12-24 (목)" 또는 "매주 화·목" */
@Composable
private fun goalWhenText(goal: GoalEntity): String =
    if (goal.isRepeat) {
        stringResource(R.string.goal_every_week, goal.weekdaySet.sorted().joinToString("·") { weekdayLabel(it) })
    } else shortDate(goal.date)

private fun shortDate(date: String): String {
    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return date
    return "${date.drop(5)} (${weekdayLabel(parsed.dayOfWeek.value)})"
}

private fun formatClock(minutes: Int): String =
    String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

/** 목표 등록·수정 시트 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GoalEditSheet(
    initial: GoalEntity,
    /** 정산 입력칸 아래에 나오는 것과 같은 추천 */
    meals: List<FavoriteItemEntity>,
    exercises: List<FavoriteItemEntity>,
    onPin: (FavoriteItemEntity, String, Boolean) -> Unit,
    onHide: (FavoriteItemEntity) -> Unit,
    onAddFavorite: (String, String) -> Unit,
    onClearKcal: (FavoriteItemEntity) -> Unit,
    onSave: (GoalEntity) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isNew = initial.id.isBlank()
    var kind by remember { mutableStateOf(initial.kind) }
    var meal by remember { mutableStateOf(initial.meal) }
    // 추천을 누르면 커서를 끝에 둬야 이어 적을 수 있어 커서까지 들고 있는다
    var input by remember { mutableStateOf(TextFieldValue(initial.text, TextRange(initial.text.length))) }
    val text = input.text
    /** 키보드로 적는 중인지. 이때만 추천을 적는 말에 맞춘다 */
    var typing by remember { mutableStateOf(false) }
    var pickingMore by remember { mutableStateOf(false) }
    // 끼니를 안 골랐으면 빈 문자열이다. 칸을 가리지 않고 자주 쓴 순으로 나온다
    val field = if (kind == GoalEntity.KIND_MEAL) meal else GoalEntity.KIND_EXERCISE
    val favorites = if (kind == GoalEntity.KIND_MEAL) meals else exercises
    val ranked = remember(favorites, field) { FavoriteRank.rankForField(favorites, field) }
    val suggested = remember(ranked, text, typing) { if (typing) FavoriteRank.matching(ranked, text) else ranked }

    /** 추천으로 바뀐 글. 길이를 넘으면 항목이 중간에 잘리므로 넣지 않는다 */
    fun insert(next: String) {
        if (next.length <= GoalEntity.MAX_TEXT) input = TextFieldValue(next, TextRange(next.length))
        typing = false
    }
    var repeat by remember { mutableStateOf(initial.isRepeat) }
    var weekdays by remember { mutableStateOf(initial.weekdaySet) }
    var date by remember { mutableStateOf(initial.date) }
    var remind by remember { mutableStateOf(initial.remind) }
    var minutes by remember { mutableIntStateOf(initial.remindMinutes) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        DnDialog(
            title = stringResource(R.string.goal_delete_title),
            tone = DnDialogTone.Destructive,
            icon = Icons.Default.Delete,
            targetLabel = stringResource(R.string.delete_target),
            targetValue = initial.text,
            primaryLabel = stringResource(R.string.delete),
            onPrimary = onDelete,
            onDismiss = { confirmDelete = false }
        )
    }

    DnFormSheet(
        title = stringResource(if (isNew) R.string.goal_add else R.string.goal_edit),
        onDismiss = onDismiss,
        primaryLabel = stringResource(R.string.save),
        primaryEnabled = text.isNotBlank() && (!repeat || weekdays.isNotEmpty()),
        destructiveLabel = if (isNew) null else stringResource(R.string.goal_delete),
        onDestructive = { confirmDelete = true },
        onPrimary = {
            onSave(
                initial.copy(
                    id = if (isNew) UUID.randomUUID().toString() else initial.id,
                    kind = kind,
                    meal = if (kind == GoalEntity.KIND_MEAL) meal else "",
                    text = text.trim(),
                    date = date,
                    weekdays = if (repeat) weekdays.sorted().joinToString(",") else "",
                    remindMinutes = minutes,
                    remind = remind
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(GoalEntity.KIND_EXERCISE, GoalEntity.KIND_MEAL).forEach { k ->
                FilterChip(
                    selected = kind == k,
                    // 종류가 바뀌면 적던 말과 상관없이 그쪽 추천을 전부 보여준다
                    onClick = {
                        kind = k
                        typing = false
                    },
                    label = { Text(stringResource(goalKindLabel(k))) }
                )
            }
        }
        if (kind == GoalEntity.KIND_MEAL) {
            Column {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalEntity.MEALS.forEach { m ->
                        FilterChip(
                            selected = meal == m,
                            // 다시 누르면 안 고른 것으로 돌아간다
                            onClick = {
                                meal = if (meal == m) "" else m
                                typing = false
                            },
                            label = { Text(stringResource(mealLabel(m))) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.goal_meal_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FormField(
            label = stringResource(R.string.goal_text),
            value = input,
            onValueChange = {
                if (it.text != input.text) typing = true
                input = if (it.text.length <= GoalEntity.MAX_TEXT) it else it.copy(text = it.text.take(GoalEntity.MAX_TEXT))
            },
            hint = stringResource(
                if (kind == GoalEntity.KIND_MEAL) R.string.goal_text_hint_meal else R.string.goal_text_hint_exercise
            ),
            maxLines = 4,
            onFocus = { if (!it) typing = false }
        ) { focused ->
            FavoriteChipRow(
                field = field,
                items = suggested,
                onChip = { insert(if (typing) FavoriteRank.complete(text, it.insertText) else FavoriteRank.append(text, it.insertText)) },
                // 끼니를 안 골랐으면 고정할 칸이 없어 더보기를 두지 않는다
                onMore = if (field.isEmpty()) null else ({ pickingMore = true }),
                onBand = focused
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !repeat,
                onClick = { repeat = false },
                label = { Text(stringResource(R.string.goal_once)) }
            )
            FilterChip(
                selected = repeat,
                onClick = { repeat = true },
                label = { Text(stringResource(R.string.goal_repeat)) }
            )
        }
        if (repeat) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = day in weekdays,
                        onClick = { weekdays = if (day in weekdays) weekdays - day else weekdays + day },
                        label = { Text(weekdayLabel(day)) }
                    )
                }
            }
        }
        DateField(
            label = stringResource(if (repeat) R.string.goal_start_date else R.string.goal_date),
            value = date,
            onClick = { pickingDate = true }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = remind, role = Role.Switch, onValueChange = { remind = it }),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.goal_remind),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
            )
            Switch(checked = remind, onCheckedChange = null)
        }
        if (remind) {
            DateField(
                label = stringResource(R.string.goal_time),
                value = formatClock(minutes),
                onClick = { pickingTime = true }
            )
        }
    }

    if (pickingMore) {
        FavoriteSheet(
            field = field,
            fieldLabel = stringResource(if (kind == GoalEntity.KIND_MEAL) mealLabel(meal) else goalKindLabel(kind)),
            items = favorites,
            onDismiss = { pickingMore = false },
            onInsert = { insert(FavoriteRank.appendAll(text, it)) },
            onPin = { item, pinned -> onPin(item, field, pinned) },
            onHide = onHide,
            onAdd = { onAddFavorite(if (kind == GoalEntity.KIND_MEAL) FavoriteItemEntity.KIND_MEAL else FavoriteItemEntity.KIND_EXERCISE, it) },
            onClearKcal = onClearKcal
        )
    }
    if (pickingDate) {
        DnDatePickerDialog(
            initial = date,
            onPick = {
                date = it
                pickingDate = false
            },
            onDismiss = { pickingDate = false }
        )
    }
    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(stringResource(R.string.goal_time)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    minutes = state.hour * 60 + state.minute
                    pickingTime = false
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/** 홈의 한 줄. 오늘 목표가 있으면 오늘 것, 없으면 가장 가까운 목표. 앞으로 걸린 게 없으면 그리지 않는다 */
@Composable
fun GoalSummaryRow(goals: List<GoalEntity>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val todays = goalsOn(goals, today)
    val label: String
    val text: String
    if (todays.isNotEmpty()) {
        label = stringResource(R.string.goal_today)
        text = todays.joinToString(" · ") { 
            val day = today.toString()
            (if (it.isDone(day)) "✓ " else if (it.isFailed(day)) "✕ " else "") + it.text
        }
    } else {
        val (goal, day) = goals.mapNotNull { g -> nextGoalDate(g, today)?.let { g to it } }
            .minWithOrNull(compareBy({ it.second }, { it.first.remindMinutes })) ?: return
        label = stringResource(R.string.goal_next)
        text = "${shortDate(day.toString())} ${goal.text}"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DnDimens.RadiusTile))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** 정산 화면 맨 위. 그 날짜에 걸린 목표를 눌러 달성으로 표시한다. 걸린 게 없으면 그리지 않는다 */
@Composable
fun GoalCheckList(
    goals: List<GoalEntity>,
    date: String,
    onDone: (GoalEntity, Boolean) -> Unit,
    /** 못 지켰다고 눌렀을 때. 다시 누르면 false로 온다 */
    onFail: (GoalEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return
    val due = goalsOn(goals, day)
    if (due.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DnDimens.RadiusTile))
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 4.dp)
    ) {
        due.forEach { goal ->
            val done = goal.isDone(date)
            val failed = goal.isFailed(date)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDone(goal, !done) }
                    .padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (failed) {
                    // 체크 자리에 빨간 X. 누르면 실패를 푼다
                    IconButton(onClick = { onFail(goal, false) }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.goal_failed),
                            tint = DnTheme.net.surplus
                        )
                    }
                } else {
                    Checkbox(checked = done, onCheckedChange = { onDone(goal, it) })
                }
                Text(
                    text = goal.text,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (done || failed) TextDecoration.LineThrough else null,
                    color = if (done || failed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                DnChip(text = stringResource(goalLabel(goal)))
                // 달성했으면 실패를 누를 일이 없다
                if (!done) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = failed,
                        onClick = { onFail(goal, !failed) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        label = { Text(stringResource(R.string.goal_failed)) }
                    )
                }
            }
        }
    }
}
