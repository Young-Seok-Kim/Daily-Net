package com.youngs.dailynet.ui.view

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.ui.theme.DnDimens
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
fun GoalScreen(mainViewModel: MainViewModel, onBack: () -> Unit) {
    val goals by mainViewModel.goals.collectAsState()
    val today = remember { LocalDate.now() }

    LaunchedEffect(Unit) { mainViewModel.syncGoals() }
    BackHandler(enabled = true) { onBack() }

    val askPermission = rememberGoalPermissionRequest()

    var editing by remember { mutableStateOf<GoalEntity?>(null) }
    editing?.let { target ->
        GoalEditSheet(
            initial = target,
            onSave = { goal ->
                mainViewModel.saveGoal(goal)
                editing = null
                askPermission()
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
                    text = goalWhenText(goal) + " · " + formatClock(goal.remindMinutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = muted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            DnChip(
                text = if (past && goal.isDone(goal.date)) stringResource(R.string.goal_done)
                else stringResource(goalKindLabel(goal.kind))
            )
        }
    }
}

private fun goalKindLabel(kind: String): Int =
    if (kind == GoalEntity.KIND_MEAL) R.string.goal_kind_meal else R.string.goal_kind_exercise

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
private fun GoalEditSheet(
    initial: GoalEntity,
    onSave: (GoalEntity) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isNew = initial.id.isBlank()
    var kind by remember { mutableStateOf(initial.kind) }
    var text by remember { mutableStateOf(initial.text) }
    var repeat by remember { mutableStateOf(initial.isRepeat) }
    var weekdays by remember { mutableStateOf(initial.weekdaySet) }
    var date by remember { mutableStateOf(initial.date) }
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
                    text = text.trim(),
                    date = date,
                    weekdays = if (repeat) weekdays.sorted().joinToString(",") else "",
                    remindMinutes = minutes
                )
            )
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(GoalEntity.KIND_EXERCISE, GoalEntity.KIND_MEAL).forEach { k ->
                FilterChip(
                    selected = kind == k,
                    onClick = { kind = k },
                    label = { Text(stringResource(goalKindLabel(k))) }
                )
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(GoalEntity.MAX_TEXT) },
            label = { Text(stringResource(R.string.goal_text)) },
            placeholder = {
                Text(
                    stringResource(
                        if (kind == GoalEntity.KIND_MEAL) R.string.goal_text_hint_meal
                        else R.string.goal_text_hint_exercise
                    )
                )
            },
            maxLines = 4,
            shape = RoundedCornerShape(DnDimens.RadiusChip),
            modifier = Modifier.fillMaxWidth()
        )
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
        DateField(
            label = stringResource(R.string.goal_time),
            value = formatClock(minutes),
            onClick = { pickingTime = true }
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
        text = todays.joinToString(" · ") { (if (it.isDone(today.toString())) "✓ " else "") + it.text }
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
    onToggle: (GoalEntity, Boolean) -> Unit,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(goal, !done) }
                    .padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = done, onCheckedChange = { onToggle(goal, it) })
                Text(
                    text = goal.text,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                DnChip(text = stringResource(goalKindLabel(goal.kind)))
            }
        }
    }
}
