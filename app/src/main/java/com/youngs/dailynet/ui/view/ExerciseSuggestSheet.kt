package com.youngs.dailynet.ui.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import com.youngs.dailynet.util.hasFinishedExercise
import java.time.LocalDate

/**
 * 운동 추천 시트. 오늘 정산의 운동 칸 아래 "뭐 하지?"에서 연다.
 *
 * 종목을 적으면 그 종목의 구성을, 비우면 종목부터 골라 준다. 이미 한 운동이 있으면 추가 운동을 추천한다.
 * 추천은 버튼을 눌러야만 받는다. 시트를 여는 것만으로 AI 질문 횟수가 줄면 안 된다.
 *
 * @param exercise 지금 운동 칸에 적힌 글
 * @param contextData 오늘 정산 요약 (AiAskContext.dailyRecord)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseSuggestSheet(
    mainViewModel: MainViewModel,
    exercise: String,
    contextData: String,
    onDismiss: () -> Unit
) {
    val state by mainViewModel.exerciseSuggest.collectAsState()
    val finished = remember { hasFinishedExercise(exercise) }
    var extra by remember { mutableStateOf(finished) }
    var sport by remember { mutableStateOf(if (finished) "" else exercise.trim().take(MAX_SPORT)) }
    var request by rememberSaveable { mutableStateOf("") }
    // 추천이 새로 오면 전부 고른 상태에서 시작한다
    var picked by remember(state.items) { mutableStateOf(state.items.toSet()) }
    var pickingDate by remember { mutableStateOf(false) }
    val askPermission = rememberGoalPermissionRequest()
    val focus = LocalFocusManager.current
    val chosen = state.items.filter { it in picked }

    DnFormSheet(
        title = stringResource(R.string.suggest_title),
        onDismiss = onDismiss,
        primaryLabel = stringResource(if (state.items.isEmpty()) R.string.suggest_ask else R.string.suggest_ask_again),
        primaryEnabled = !state.loading,
        onPrimary = {
            focus.clearFocus()
            mainViewModel.suggestExercise(sport.trim(), if (extra) exercise.trim() else "", request.trim(), contextData)
        }
    ) {
        if (exercise.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !extra,
                    onClick = { extra = false },
                    label = { Text(stringResource(R.string.suggest_mode_main)) }
                )
                FilterChip(
                    selected = extra,
                    onClick = { extra = true },
                    label = { Text(stringResource(R.string.suggest_mode_extra)) }
                )
            }
        }
        OutlinedTextField(
            value = sport,
            onValueChange = { sport = it.take(MAX_SPORT) },
            label = { Text(stringResource(R.string.suggest_sport)) },
            placeholder = { Text(stringResource(R.string.suggest_sport_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(DnDimens.RadiusChip),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            stringArrayResource(R.array.suggest_sports).forEach { name ->
                FilterChip(
                    selected = sport == name,
                    onClick = { sport = if (sport == name) "" else name },
                    label = { Text(name) }
                )
            }
        }

        OutlinedTextField(
            value = request,
            onValueChange = { request = it.take(MAX_REQUEST) },
            label = { Text(stringResource(R.string.suggest_request)) },
            placeholder = { Text(stringResource(R.string.suggest_request_hint)) },
            maxLines = 3,
            shape = RoundedCornerShape(DnDimens.RadiusChip),
            modifier = Modifier.fillMaxWidth()
        )

        if (state.loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.suggest_loading), style = MaterialTheme.typography.bodyMedium)
            }
        }
        state.error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        if (state.reason.isNotBlank()) QuoteBlock(state.reason)
        state.items.forEach { item ->
            val on = item in picked
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { picked = if (on) picked - item else picked + item },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = on, onCheckedChange = { picked = if (it) picked + item else picked - item })
                Text(item, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
        }
        if (state.items.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        mainViewModel.insertFavorites("exercise", chosen)
                        onDismiss()
                    },
                    enabled = chosen.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.suggest_insert)) }
                OutlinedButton(
                    onClick = { pickingDate = true },
                    enabled = chosen.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.suggest_as_goal)) }
            }
        }
    }

    if (pickingDate) {
        DnDatePickerDialog(
            initial = LocalDate.now().toString(),
            onPick = { date ->
                pickingDate = false
                mainViewModel.saveExerciseGoal(date, chosen)
                askPermission()
            },
            onDismiss = { pickingDate = false }
        )
    }
}

/** 종목 칸의 길이 상한. 질문 전체가 서버 상한(500자)을 넘지 않게 한다 */
private const val MAX_SPORT = 40

/** 요구사항 칸의 길이 상한. 이유는 [MAX_SPORT]와 같다 */
private const val MAX_REQUEST = 100
