package com.youngs.dailynet.ui.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.util.MissionBoard
import com.youngs.dailynet.util.MissionId
import com.youngs.dailynet.util.MissionProgress

/*
 * 미션 뱃지. 프로필 시트의 "미션 뱃지" 줄에서 열린다.
 *
 * 메인 히어로 카드에 두지 않은 이유 — 히어로는 "결산 숫자" 한 가지만 크게 보이는 자리고, 뱃지는 매일 보는 게 아니라
 * 달성했을 때 한 번 들어가 확인하고 캡처하는 것이다. 프로필(내가 누구인지)에 붙이면 이름·사진과 함께 찍혀
 * 7일 챌린지 인증용 캡처로도 그대로 쓸 수 있다.
 */

/** 프로필 시트 안의 진입 줄. "미션 뱃지 · 4/13 달성 · 연속 7일 >" */
@Composable
fun MissionProfileRow(board: MissionBoard, onClick: () -> Unit) {
    val streakAlive = board.currentStreak > 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DnDimens.RadiusTile),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (streakAlive) DnTheme.net.mint else MaterialTheme.colorScheme.outlineVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = if (streakAlive) DnTheme.net.heroBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mission_sheet_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        R.string.mission_profile_summary,
                        board.achievedCount, board.total, board.currentStreak
                    ),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 뱃지 시트. 위에 연속 정산 카드, 아래 뱃지 격자(3열). 뱃지를 누르면 조건·달성일 다이얼로그.
 *
 * @param userName 시트 머리에 적는 이름. 캡처에 누구 것인지 남기기 위해서다
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionBadgeSheet(
    board: MissionBoard,
    userName: String?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var detail by remember { mutableStateOf<MissionProgress?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = DnDimens.RadiusHero, topEnd = DnDimens.RadiusHero),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            SectionHeader(
                title = stringResource(R.string.mission_sheet_title),
                trailing = {
                    Text(
                        text = stringResource(R.string.mission_progress_count, board.achievedCount, board.total),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
            if (!userName.isNullOrBlank()) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            StreakCard(board)
            Spacer(modifier = Modifier.height(20.dp))

            board.missions.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { m ->
                        BadgeCell(
                            progress = m,
                            modifier = Modifier.weight(1f),
                            onClick = { detail = m }
                        )
                    }
                    // 마지막 줄이 3개 미만이면 남는 칸을 비워 폭을 맞춘다
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    detail?.let { m ->
        MissionDetailDialog(progress = m, onDismiss = { detail = null })
    }
}

/** 연속 정산 카드. 히어로와 같은 짙은 바탕에 지금 연속 일수를 크게 */
@Composable
private fun StreakCard(board: MissionBoard) {
    val net = DnTheme.net
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DnDimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = net.heroBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                text = stringResource(R.string.mission_streak_label),
                style = MaterialTheme.typography.labelLarge,
                color = net.mint
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(R.string.mission_streak_days, board.currentStreak),
                    style = MaterialTheme.typography.displaySmall.tabular(),
                    fontWeight = FontWeight.ExtraBold,
                    color = net.onHero
                )
                if (board.streakStart != null && board.streakEnd != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(
                            R.string.mission_date_range,
                            shortDate(board.streakStart), shortDate(board.streakEnd)
                        ),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = net.onHero.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.mission_streak_best, board.bestStreak, board.settledDays),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = net.onHero.copy(alpha = 0.7f)
            )
            // 오늘 아직 정산 전이면 다음 숫자를 미리 보여 준다 — 연속을 끊지 않게 하는 한 줄
            if (!board.todaySettled) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (board.currentStreak > 0) {
                        stringResource(R.string.mission_streak_hint_today, board.currentStreak + 1)
                    } else {
                        stringResource(R.string.mission_streak_hint_start)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = net.mint
                )
            }
        }
    }
}

/** 뱃지 한 칸. 달성은 민트 원, 미달성은 회색 원에 잠금 */
@Composable
private fun BadgeCell(progress: MissionProgress, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val achieved = progress.achieved
    val circleColor = if (achieved) DnTheme.net.mint else MaterialTheme.colorScheme.surfaceVariant
    val glyphColor = if (achieved) DnTheme.net.heroBackground else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DnDimens.RadiusTile))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(badgeIconRes(progress.id)),
                contentDescription = null,
                tint = glyphColor,
                modifier = Modifier.size(32.dp)
            )
            if (!achieved) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = glyphColor.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(missionTitleRes(progress.id)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (achieved) shortDate(progress.achievedDate!!)
            else stringResource(R.string.mission_badge_progress, progress.current, progress.target),
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = if (achieved) DnTheme.net.deficit else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 뱃지 하나의 조건과 달성일. 연속·주간 뱃지는 구간을 같이 적어 인증에 쓸 수 있다 */
@Composable
private fun MissionDetailDialog(progress: MissionProgress, onDismiss: () -> Unit) {
    val achieved = progress.achieved
    val targetValue = if (achieved) {
        val date = progress.achievedDate!!
        progress.rangeStart?.let { start ->
            "$date\n" + stringResource(R.string.mission_date_range, start, date)
        } ?: date
    } else {
        stringResource(R.string.mission_badge_progress, progress.current, progress.target)
    }
    DnDialog(
        title = stringResource(missionTitleRes(progress.id)),
        onDismiss = onDismiss,
        primaryLabel = stringResource(R.string.confirm),
        onPrimary = onDismiss,
        body = stringResource(missionDescRes(progress.id), DAILY_GOAL_KCAL, DAILY_GOAL_KCAL * 7),
        icon = if (achieved) Icons.Default.Star else Icons.Default.Lock,
        targetLabel = stringResource(
            if (achieved) R.string.mission_achieved_on else R.string.mission_progress_label
        ),
        targetValue = targetValue,
        secondaryLabel = null
    )
}

/**
 * 원 안의 그림. 숫자만 두면 "7"이 세 개(연속·목표·운동)라 구분이 안 됐다.
 * 새싹→불꽃→메달→리본(연속 단계), 달력·트로피(누적), 과녁·체크(목표), 아령·달리기·체조(운동), 하강 화살표(일주일 적자), 반짝임(완벽한 주).
 * 드로어블은 Material Icons 경로를 직접 넣은 것 (res/drawable/ic_badge_*.xml)
 */
private fun badgeIconRes(id: MissionId): Int = when (id) {
    MissionId.FIRST_RECORD -> R.drawable.ic_badge_first
    MissionId.STREAK_3 -> R.drawable.ic_badge_streak3
    MissionId.STREAK_7 -> R.drawable.ic_badge_streak7
    MissionId.STREAK_30 -> R.drawable.ic_badge_streak30
    MissionId.TOTAL_30 -> R.drawable.ic_badge_total30
    MissionId.TOTAL_100 -> R.drawable.ic_badge_total100
    MissionId.GOAL_DAY -> R.drawable.ic_badge_goal
    MissionId.GOAL_7 -> R.drawable.ic_badge_goal7
    MissionId.EXERCISE_7 -> R.drawable.ic_badge_exercise
    MissionId.EXERCISE_STREAK_7 -> R.drawable.ic_badge_exstreak7
    MissionId.EXERCISE_STREAK_30 -> R.drawable.ic_badge_exstreak30
    MissionId.DEFICIT_WEEK -> R.drawable.ic_badge_deficit_week
    MissionId.PERFECT_WEEK -> R.drawable.ic_badge_week
}

fun missionTitleRes(id: MissionId): Int = when (id) {
    MissionId.FIRST_RECORD -> R.string.mission_first_record_title
    MissionId.STREAK_3 -> R.string.mission_streak_3_title
    MissionId.STREAK_7 -> R.string.mission_streak_7_title
    MissionId.STREAK_30 -> R.string.mission_streak_30_title
    MissionId.TOTAL_30 -> R.string.mission_total_30_title
    MissionId.TOTAL_100 -> R.string.mission_total_100_title
    MissionId.GOAL_DAY -> R.string.mission_goal_day_title
    MissionId.GOAL_7 -> R.string.mission_goal_7_title
    MissionId.EXERCISE_7 -> R.string.mission_exercise_7_title
    MissionId.EXERCISE_STREAK_7 -> R.string.mission_exercise_streak_7_title
    MissionId.EXERCISE_STREAK_30 -> R.string.mission_exercise_streak_30_title
    MissionId.DEFICIT_WEEK -> R.string.mission_deficit_week_title
    MissionId.PERFECT_WEEK -> R.string.mission_perfect_week_title
}

/** 조건 설명. %1$d 가 하루 목표(500), %2$d 가 주간 목표(3500) */
fun missionDescRes(id: MissionId): Int = when (id) {
    MissionId.FIRST_RECORD -> R.string.mission_first_record_desc
    MissionId.STREAK_3 -> R.string.mission_streak_3_desc
    MissionId.STREAK_7 -> R.string.mission_streak_7_desc
    MissionId.STREAK_30 -> R.string.mission_streak_30_desc
    MissionId.TOTAL_30 -> R.string.mission_total_30_desc
    MissionId.TOTAL_100 -> R.string.mission_total_100_desc
    MissionId.GOAL_DAY -> R.string.mission_goal_day_desc
    MissionId.GOAL_7 -> R.string.mission_goal_7_desc
    MissionId.EXERCISE_7 -> R.string.mission_exercise_7_desc
    MissionId.EXERCISE_STREAK_7 -> R.string.mission_exercise_streak_7_desc
    MissionId.EXERCISE_STREAK_30 -> R.string.mission_exercise_streak_30_desc
    MissionId.DEFICIT_WEEK -> R.string.mission_deficit_week_desc
    MissionId.PERFECT_WEEK -> R.string.mission_perfect_week_desc
}

/** "2026-11-25" → "11.25". 연도가 다르면 "25.11.25" */
private fun shortDate(iso: String): String {
    if (iso.length < 10) return iso
    val year = iso.substring(0, 4)
    val thisYear = java.time.LocalDate.now().year.toString()
    val md = iso.substring(5, 7) + "." + iso.substring(8, 10)
    return if (year == thisYear) md else year.substring(2) + "." + md
}
