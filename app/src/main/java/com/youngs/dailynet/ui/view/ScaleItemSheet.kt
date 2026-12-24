package com.youngs.dailynet.ui.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.model.AnalysisItem
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.number

/**
 * 홈 저울에서 블록 하나를 누르면 뜨는 내역. 끼니면 메뉴와 탄단지, 운동이면 종목, 기초대사면 뜻을 보여준다.
 * 여기서는 보기만 한다. kcal을 고치는 것은 [onOpenDay]로 가는 하루 상세에서 한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScaleItemSheet(
    record: DailyRecordModel,
    kind: ScaleKind,
    onOpenDay: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = DnDimens.RadiusHero, topEnd = DnDimens.RadiusHero),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            ScaleItemContent(record, kind)
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                onClick = onOpenDay,
                shape = RoundedCornerShape(DnDimens.RadiusChip),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(R.string.scale_item_open_day), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun ScaleItemContent(record: DailyRecordModel, kind: ScaleKind) {
    // 저울이 구조로 그려졌을 때만 구조를 쓴다 (scaleItemsOf와 같은 기준)
    val detail = record.analysisDetail?.takeIf { it.isRenderable }
    val kcal = scaleItemsOf(record).firstOrNull { it.kind == kind }?.kcal ?: 0

    @Composable
    fun meal(title: Int, items: List<AnalysisItem>?, typed: String) {
        if (detail == null || items == null) {
            TypedItem(stringResource(title), kcal, typed)
            return
        }
        val (macros, description) = when (kind) {
            ScaleKind.BREAKFAST -> detail.mealMacros.breakfast to detail.descriptions.breakfast
            ScaleKind.LUNCH -> detail.mealMacros.lunch to detail.descriptions.lunch
            ScaleKind.DINNER -> detail.mealMacros.dinner to detail.descriptions.dinner
            else -> detail.mealMacros.snack to detail.descriptions.snack
        }
        MealCard(
            title = stringResource(title), items = items, total = kcal, macros = macros,
            description = description, editable = false, divider = false, onItemClick = { _, _ -> }
        )
    }

    when (kind) {
        ScaleKind.BREAKFAST -> meal(R.string.report_breakfast, detail?.meals?.breakfast, record.breakfast)
        ScaleKind.LUNCH -> meal(R.string.report_lunch, detail?.meals?.lunch, record.lunch)
        ScaleKind.DINNER -> meal(R.string.report_dinner, detail?.meals?.dinner, record.dinner)
        ScaleKind.SNACK, ScaleKind.EXTRA_FOOD -> meal(R.string.report_snack, detail?.meals?.snack, record.snack)

        ScaleKind.STEPS, ScaleKind.WORKOUT -> {
            val title = stringResource(
                if (kind == ScaleKind.STEPS) R.string.scale_steps else R.string.receipt_exercise
            )
            if (detail == null) {
                TypedItem(title, kcal, record.exercise, burned = true)
            } else {
                ItemHeader(title, kcal, burned = true)
                detail.exercises
                    .filter { DailyReceiptBuilder.isStepsItem(it.name) == (kind == ScaleKind.STEPS) }
                    .forEach { ItemRow(item = it, editable = false, burned = true, onClick = {}) }
            }
        }

        ScaleKind.BMR -> {
            ItemHeader(stringResource(R.string.receipt_bmr), kcal, burned = true)
            ItemNote(stringResource(R.string.scale_item_bmr))
        }
    }
}

/** 항목별 결과가 없는 예전 기록. 그날 적어 둔 글을 그대로 보여준다 */
@Composable
private fun TypedItem(title: String, kcal: Int, typed: String, burned: Boolean = false) {
    ItemHeader(title, kcal, burned)
    ItemNote(typed.trim().ifEmpty { stringResource(R.string.scale_item_no_list) })
}

@Composable
private fun ItemHeader(title: String, kcal: Int, burned: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        KcalValue(
            value = kcal,
            style = MaterialTheme.typography.headlineSmall.number(),
            color = if (burned) DnTheme.net.deficit else MaterialTheme.colorScheme.onSurface,
            withUnit = true,
            unitStyle = MaterialTheme.typography.labelMedium
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
}

@Composable
private fun ItemNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
