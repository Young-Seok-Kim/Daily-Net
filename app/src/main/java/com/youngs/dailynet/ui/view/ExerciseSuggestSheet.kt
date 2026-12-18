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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.viewmodel.MainViewModel
import java.time.LocalDate

/**
 * 운동 추천 시트. 오늘 정산의 운동 칸 아래 "뭐 하지?"에서 연다.
 *
 * 종목을 적으면 그 종목의 구성을, 비우면 종목부터 골라 준다. 이미 한 운동이 있으면 추가 운동을 추천한다.
 * 추천은 버튼을 눌러야만 받는다. 시트를 여는 것만으로 AI 질문 횟수가 줄면 안 된다.
 *
 * 적은 종목·요구사항과 받은 추천·고른 항목은 [MainViewModel.exerciseSuggest]가 들고 있다. 그래서 시트를
 * 닫았다 다시 열어도 남고, 아래로 쓸어 내리거나 바깥을 눌러도 닫히지 않는다("닫기"·뒤로가기로만 닫힌다).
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
    var pickingDate by remember { mutableStateOf(false) }
    val askPermission = rememberGoalPermissionRequest()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val chosen = state.items.filter { it in state.picked }

    fun hideKeyboard() {
        keyboard?.hide()
        focus.clearFocus()
    }

    // 추천을 보내면 키보드를 내린다. 결과가 시트 아래에 붙어도 입력칸에 가리지 않는다
    LaunchedEffect(state.loading) {
        if (state.loading) hideKeyboard()
    }

    DnFormSheet(
        title = stringResource(R.string.suggest_title),
        onDismiss = onDismiss,
        primaryLabel = stringResource(if (state.items.isEmpty()) R.string.suggest_ask else R.string.suggest_ask_again),
        primaryEnabled = !state.loading,
        // 아래로 쓸어 내리거나 바깥을 눌러도 닫히지 않게 한다. 적은 내용과 받은 추천이 그대로 남는다
        swipeDismissible = false,
        onPrimary = {
            hideKeyboard()
            mainViewModel.suggestExercise(
                sport = state.sport.trim(),
                done = if (state.extra) exercise.trim() else "",
                request = state.request.trim(),
                contextData = contextData
            )
        }
    ) {
        if (exercise.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !state.extra,
                    onClick = { mainViewModel.setExerciseSuggestExtra(false) },
                    label = { Text(stringResource(R.string.suggest_mode_main)) }
                )
                FilterChip(
                    selected = state.extra,
                    onClick = { mainViewModel.setExerciseSuggestExtra(true) },
                    label = { Text(stringResource(R.string.suggest_mode_extra)) }
                )
            }
        }
        OutlinedTextField(
            value = state.sport,
            onValueChange = { mainViewModel.updateExerciseSuggestSport(it) },
            label = { Text(stringResource(R.string.suggest_sport)) },
            placeholder = { Text(stringResource(R.string.suggest_sport_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(DnDimens.RadiusChip),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            stringArrayResource(R.array.suggest_sports).forEach { name ->
                FilterChip(
                    selected = state.sport == name,
                    onClick = {
                        mainViewModel.updateExerciseSuggestSport(if (state.sport == name) "" else name)
                    },
                    label = { Text(name) }
                )
            }
        }

        OutlinedTextField(
            value = state.request,
            onValueChange = { mainViewModel.updateExerciseSuggestRequest(it) },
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
            val on = item in state.picked
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mainViewModel.setExerciseSuggestPicked(item, !on) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = on, onCheckedChange = { mainViewModel.setExerciseSuggestPicked(item, it) })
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
