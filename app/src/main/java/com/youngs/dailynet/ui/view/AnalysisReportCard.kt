package com.youngs.dailynet.ui.view

import com.youngs.dailynet.ui.theme.number
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.data.model.AnalysisItem
import com.youngs.dailynet.data.model.MacroSet
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.util.ReportSection
import java.util.Locale

/** 사용자가 고치려고 누른 항목 */
data class ReportEditTarget(
    val section: ReportSection,
    val index: Int,
    val item: AnalysisItem
)

/**
 * 분석 결과를 구조(AnalysisDetail)에서 그린 리포트. 카드로 쪼개지 않고 얇은 선으로만 나눈 목록 하나다.
 *
 * 순서: 요약(저울 + 순칼로리 + 권장 대비) → 끼니 카드 4장 → 운동 카드 → 목표 가이드
 * → 일주일 예상 → 총평.
 * 예전에는 같은 구조를 "   • 항목명", "[탄 | 단 | 지]" 같은 문자열로 조판해 메모장처럼 보였다.
 *
 * 텍스트 대신 구조로 그리는 이유는 하나다 — 항목을 눌러 kcal을 고칠 수 있어야 하고,
 * 고치면 합계·결산이 같이 바뀌어야 한다. 텍스트는 숫자 하나를 바꾸면 같은 글 안의 합계와 어긋난다.
 *
 * b33 이전에 분석한 기록은 이 구조가 없어 [LegacyReport]로 텍스트를 보여준다.
 */
@Composable
fun AnalysisReport(
    detail: AnalysisDetail,
    edited: Boolean,
    editable: Boolean,
    onEditItem: (ReportEditTarget) -> Unit,
    /** 분석이 막 끝났는지. 저울에 하나씩 올리는 연출을 한 번 보여준다 */
    playScale: Boolean = false,
    /** "더 하면 / 더 먹으면" 미리보기를 연다. null이면 단추를 두지 않는다 */
    onPreview: (() -> Unit)? = null,
    /** 저울의 블록을 눌렀을 때. null이면 누를 수 없다 */
    onScaleItemClick: ((ScaleKind) -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DnDimens.SpaceMd)
    ) {
        if (edited || editable) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (edited) {
                    DnChip(
                        text = stringResource(R.string.report_edited_badge),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                if (editable) {
                    Text(
                        text = stringResource(R.string.report_edit_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SummaryScaleCard(detail = detail, play = playScale, onPreview = onPreview, onItemClick = onScaleItemClick)

        MealCard(
            title = stringResource(R.string.report_breakfast),
            items = detail.meals.breakfast,
            total = detail.calories.breakfast,
            macros = detail.mealMacros.breakfast,
            description = detail.descriptions.breakfast,
            editable = editable,
            onItemClick = { i, item -> onEditItem(ReportEditTarget(ReportSection.BREAKFAST, i, item)) }
        )
        MealCard(
            title = stringResource(R.string.report_lunch),
            items = detail.meals.lunch,
            total = detail.calories.lunch,
            macros = detail.mealMacros.lunch,
            description = detail.descriptions.lunch,
            editable = editable,
            onItemClick = { i, item -> onEditItem(ReportEditTarget(ReportSection.LUNCH, i, item)) }
        )
        MealCard(
            title = stringResource(R.string.report_dinner),
            items = detail.meals.dinner,
            total = detail.calories.dinner,
            macros = detail.mealMacros.dinner,
            description = detail.descriptions.dinner,
            editable = editable,
            onItemClick = { i, item -> onEditItem(ReportEditTarget(ReportSection.DINNER, i, item)) }
        )
        MealCard(
            title = stringResource(R.string.report_snack),
            items = detail.meals.snack,
            total = detail.calories.snack,
            macros = detail.mealMacros.snack,
            description = detail.descriptions.snack,
            editable = editable,
            onItemClick = { i, item -> onEditItem(ReportEditTarget(ReportSection.SNACK, i, item)) }
        )

        ExerciseCard(
            items = detail.exercises,
            total = detail.calories.exercise,
            editable = editable,
            onItemClick = { i, item -> onEditItem(ReportEditTarget(ReportSection.EXERCISE, i, item)) }
        )

        GoalCard(detail)
        WeekProjectionCard(net = detail.totals.net)

        if (detail.evaluation.isNotBlank()) {
            ReportBlock {
                Text(
                    text = stringResource(R.string.report_eval_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                QuoteBlock(text = detail.evaluation)
            }
        }
        // 결산 한 줄. 기초대사가 얼마나 들어갔는지는 여기서만 밝힌다
        Text(
            text = stringResource(
                if (detail.bmrSource == "inbody") R.string.report_bmr_note_inbody else R.string.report_bmr_note,
                detail.bmr
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

/** 리포트의 한 구간. 위에 얇은 선을 긋고 여백만 준다 */
@Composable
internal fun ReportBlock(divider: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (divider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))
        }
        content()
        Spacer(modifier = Modifier.height(2.dp))
    }
}

/** 끼니 구간: 끼니명 + kcal → 항목 → 탄단지 막대와 한 줄 → AI 한줄평 */
@Composable
internal fun MealCard(
    title: String,
    items: List<AnalysisItem>,
    total: Int,
    macros: MacroSet,
    description: String,
    editable: Boolean,
    divider: Boolean = true,
    onItemClick: (Int, AnalysisItem) -> Unit
) {
    ReportBlock(divider) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            KcalValue(
                value = total,
                style = MaterialTheme.typography.headlineSmall.number(),
                withUnit = true,
                unitStyle = MaterialTheme.typography.labelMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_info),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            items.forEachIndexed { i, item ->
                ItemRow(item = item, editable = editable, onClick = { onItemClick(i, item) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        MacroStackBar(
            carb = macros.carb, protein = macros.protein, fat = macros.fat,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        MacroLegend(carb = macros.carb, protein = macros.protein, fat = macros.fat)
        if (description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 운동 구간: 제목 + 합계, 항목마다 이름 · 시간/강도 · kcal */
@Composable
private fun ExerciseCard(
    items: List<AnalysisItem>,
    total: Int,
    editable: Boolean,
    onItemClick: (Int, AnalysisItem) -> Unit
) {
    ReportBlock {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.report_exercise_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.report_exercise_sum, total),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = DnTheme.net.deficit
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.report_no_exercise),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            items.forEachIndexed { i, item ->
                ItemRow(
                    item = item,
                    editable = editable,
                    burned = true,
                    onClick = { onItemClick(i, item) }
                )
            }
        }
    }
}

/** 목표 가이드: 탄·단·지 권장량 대비 진행 바 셋 */
@Composable
private fun GoalCard(detail: AnalysisDetail) {
    val net = DnTheme.net
    val rec = detail.recommended
    ReportBlock {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.report_goal_guide),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.report_vs_recommended),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        MacroProgressRow(
            label = stringResource(R.string.macro_carb_full),
            value = detail.macros.carb, recommended = rec.carb, barColor = net.carb
        )
        Spacer(modifier = Modifier.height(12.dp))
        MacroProgressRow(
            label = stringResource(R.string.macro_protein_full),
            value = detail.macros.protein, recommended = rec.protein, barColor = net.protein
        )
        Spacer(modifier = Modifier.height(12.dp))
        MacroProgressRow(
            label = stringResource(R.string.macro_fat_full),
            value = detail.macros.fat, recommended = rec.fat, barColor = net.fat
        )
    }
}

/**
 * 항목 한 줄. 이름 · 양(옅게) · kcal. 행 전체가 눌려 kcal 수정 창이 뜬다 (연필 아이콘 하나보다 훨씬 넓다).
 * 사용자가 고친 항목은 AI가 냈던 값을 작게 같이 보여줘서 무엇을 얼마나 고쳤는지 보이게 한다.
 */
@Composable
internal fun ItemRow(
    item: AnalysisItem,
    editable: Boolean,
    /** 쓴 칼로리(운동·걸음)인지. 적자 색으로 적는다 */
    burned: Boolean = false,
    onClick: () -> Unit
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(DnDimens.RadiusChip))
        .let { if (editable) it.clickable(onClick = onClick) else it }
        .padding(vertical = 6.dp)

    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            val detailText = itemDetailText(item)
            if (detailText.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatKcal(item.kcal),
                style = MaterialTheme.typography.titleLarge.number(),
                color = when {
                    item.isEdited -> MaterialTheme.colorScheme.tertiary
                    burned -> DnTheme.net.deficit
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            if (item.isEdited) {
                Text(
                    text = stringResource(R.string.report_ai_kcal, item.aiKcal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 메뉴면 "150g", 운동이면 "1시간 · 4.3 METs". 둘 다 없으면 빈 문자열 */
@Composable
private fun itemDetailText(item: AnalysisItem): String {
    val time = formatMinutes(
        item.minutes,
        stringResource(R.string.unit_hour),
        stringResource(R.string.unit_minute)
    )
    val mets = if (item.mets > 0f) stringResource(
        R.string.report_exercise_mets,
        String.format(Locale.getDefault(), "%.1f", item.mets)
    ) else ""
    val parts = listOf(item.amount, time, mets).filter { it.isNotBlank() }
    return parts.joinToString(" · ")
}

/**
 * b33 이전 기록(구조 없음)의 텍스트 리포트. 이모지·대괄호 장식만 걷어내고 카드 안에 넣는다.
 * 숫자를 고칠 수는 없으니 "이전 형식" 안내 한 줄을 붙인다.
 */
@Composable
fun LegacyReport(text: String) {
    DnCard {
        Text(
            text = stringResource(R.string.report_legacy_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stripReportDecorations(text),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** 옛 텍스트 리포트의 이모지·대괄호·불릿을 걷어낸다. 글 내용은 손대지 않는다 */
internal fun stripReportDecorations(text: String): String {
    val emoji = Regex("[\\p{So}\\p{Cn}\\uFE0F\\u200D]")
    return text.lines().joinToString("\n") { line ->
        line.replace(emoji, "")
            .replace("[", "").replace("]", "")
            .replace(Regex("^\\s*[•·]\\s*"), "  ")
            .trimEnd()
    }.replace(Regex("\n{3,}"), "\n\n").trim()
}

/**
 * kcal 수정 창. 이름은 못 고친다 — 항목을 바꾸고 싶으면 입력을 고쳐 다시 분석하는 게 맞다.
 * 여기서 고치는 건 "AI가 양을 잘못 잡았다"를 바로잡는 것뿐이다.
 */
@Composable
fun EditKcalDialog(
    target: ReportEditTarget,
    /** 이 메뉴에 정해 둔 칼로리가 이미 있는지 */
    remembered: Boolean,
    /** 고친 값과, 다음에도 쓸지. 물어보지 않은 항목(운동, 나눠 먹은 몫)이면 null */
    onConfirm: (Int, Boolean?) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(target) { mutableStateOf(target.item.kcal.toString()) }
    val parsed = text.trim().toIntOrNull()
    val valid = parsed != null && parsed >= 0
    // 운동 소모는 서버가 체중과 강도로 다시 세므로 적어 둔 값을 쓰지 않는다. 메뉴에만 묻는다
    val canRemember = target.section != ReportSection.EXERCISE && FavoriteItemEntity.canKeepKcal(target.item.name)
    var remember by remember(target) { mutableStateOf(remembered) }

    // 항목 이름이 제목, AI 추정값이 본문(부제). 입력은 한 칸이라 content로 끼운다
    DnDialog(
        title = target.item.name.ifBlank { stringResource(R.string.edit_kcal_title) },
        body = if (target.item.aiKcal > 0) stringResource(R.string.report_ai_kcal, target.item.aiKcal) else null,
        onDismiss = onDismiss,
        primaryLabel = stringResource(R.string.save),
        primaryEnabled = valid,
        onPrimary = { parsed?.let { onConfirm(it, if (canRemember) remember else null) } }
    ) {
        FormField(
            value = text,
            onValueChange = { text = it.filter { ch -> ch.isDigit() } },
            label = stringResource(R.string.edit_kcal_label),
            singleLine = true,
            keyboard = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth()
        )
        if (canRemember) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = remember, role = Role.Checkbox, onValueChange = { remember = it })
                    .padding(vertical = 8.dp)
            ) {
                Checkbox(checked = remember, onCheckedChange = null)
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(stringResource(R.string.edit_kcal_remember), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.edit_kcal_remember_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
