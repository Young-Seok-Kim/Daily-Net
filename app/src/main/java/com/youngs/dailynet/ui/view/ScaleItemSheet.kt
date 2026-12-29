package com.youngs.dailynet.ui.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.model.AnalysisItem
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.number
import com.youngs.dailynet.util.FavoriteRank

/** 사용자가 직접 적는 칸. 걸음·기초대사는 고칠 글이 없어 null */
internal fun ScaleKind.inputField(): String? = when (this) {
    ScaleKind.BREAKFAST -> "breakfast"
    ScaleKind.LUNCH -> "lunch"
    ScaleKind.DINNER -> "dinner"
    ScaleKind.SNACK -> "snack"
    ScaleKind.WORKOUT -> "exercise"
    ScaleKind.EXTRA_FOOD, ScaleKind.BMR, ScaleKind.STEPS -> null
}

internal fun DailyRecordModel.typedIn(field: String): String = when (field) {
    "breakfast" -> breakfast
    "lunch" -> lunch
    "dinner" -> dinner
    "snack" -> snack
    "exercise" -> exercise
    else -> ""
}

/**
 * 홈이나 정산 화면의 저울에서 블록 하나를 누르면 뜨는 내역. 끼니면 메뉴와 탄단지, 운동이면 종목, 기초대사면 뜻을 보여준다.
 * 직접 적은 칸이면 여기서 글을 고쳐 다시 분석할 수 있다. kcal만 고치는 것은 [onOpenDay]로 가는 하루 상세에서 한다.
 *
 * @param busy 다시 분석하는 중. 끝날 때까지 닫히지 않는다
 * @param favorites 고치는 동안 아래에 띄울 추천 (그 칸의 순서로 정렬된 것)
 * @param onOpenDay 하루 상세로 간다. 이미 그 화면이면 null이고, 단추를 두지 않는다
 * @param onReanalyze (칸 이름, 고친 글). 성공하면 [record]가 새 결과로 바뀌어 들어온다
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ScaleItemSheet(
    record: DailyRecordModel,
    kind: ScaleKind,
    busy: Boolean,
    favorites: List<FavoriteItemEntity>,
    onReanalyze: (field: String, text: String) -> Unit,
    onOpenDay: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val field = kind.inputField()
    val saved = field?.let(record::typedIn).orEmpty()
    var editing by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(saved) }
    // 분석을 맡긴 글. 저장된 글이 이것과 같아지면 성공한 것이다. 실패하면 고친 글을 둔 채 다시 누를 수 있다
    var submitted by remember { mutableStateOf<String?>(null) }
    var askDiscard by remember { mutableStateOf(false) }
    var askOverwrite by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    LaunchedEffect(saved, busy, submitted) {
        if (submitted == null || busy || saved != submitted) return@LaunchedEffect
        submitted = null
        editing = false
        // 글을 다 지웠으면 보여줄 항목이 없다
        if (scaleItemsOf(record).none { it.kind == kind }) onDismiss()
    }

    fun submit() {
        focus.clearFocus()
        submitted = text
        onReanalyze(field ?: return, text)
    }

    // 고치거나 분석하는 중에는 밀거나 바깥을 눌러도 닫히지 않는다. 적던 글이 사라지기 때문이다
    val locked by rememberUpdatedState(editing || busy)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !locked }
    )
    val imeVisible = WindowInsets.isImeVisible
    ModalBottomSheet(
        onDismissRequest = { if (!locked) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = DnDimens.RadiusHero, topEnd = DnDimens.RadiusHero),
        containerColor = MaterialTheme.colorScheme.background,
        // 뒤로가기는 아래에서 직접 가른다 (AiAskSheet와 같은 까닭)
        properties = ModalBottomSheetDefaults.properties(shouldDismissOnBackPress = false)
    ) {
        BackHandler {
            when {
                busy -> Unit
                imeVisible -> focus.clearFocus()
                editing && text != saved -> askDiscard = true
                editing -> editing = false
                else -> onDismiss()
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            if (editing && field != null) {
                InputSection(
                    title = stringResource(kind.inputLabel()),
                    value = text,
                    onValueChange = { text = it },
                    hint = "",
                    enabled = !busy,
                    autoFocus = true
                ) { focused ->
                    val shown = remember(favorites, text) { FavoriteRank.matching(favorites, text) }
                    FavoriteChipRow(
                        field = field,
                        items = if (busy) emptyList() else shown,
                        onChip = { text = FavoriteRank.complete(text, it.insertText) },
                        onMore = null,
                        onBand = focused
                    )
                }
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ItemNote(stringResource(R.string.scale_item_edit_note))
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetButton(
                            label = stringResource(R.string.cancel),
                            enabled = !busy,
                            onClick = {
                                focus.clearFocus()
                                editing = false
                            }
                        )
                        Button(
                            onClick = { if (record.resultEdited) askOverwrite = true else submit() },
                            enabled = !busy && text != saved,
                            shape = RoundedCornerShape(DnDimens.RadiusChip),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = LocalContentColor.current,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                stringResource(if (busy) R.string.analyzing_inline else R.string.analyze_again),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    ScaleItemContent(record, kind)
                    Spacer(modifier = Modifier.height(20.dp))
                    if (field != null) {
                        Button(
                            onClick = {
                                text = saved
                                editing = true
                            },
                            shape = RoundedCornerShape(DnDimens.RadiusChip),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.scale_item_edit), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (onOpenDay != null) {
                        if (field != null) Spacer(modifier = Modifier.height(8.dp))
                        SheetButton(
                            label = stringResource(R.string.scale_item_open_day),
                            onClick = onOpenDay,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (askDiscard) {
        DnDialog(
            title = stringResource(R.string.leave_unsaved_title),
            body = stringResource(R.string.leave_unsaved_body),
            tone = DnDialogTone.Destructive,
            primaryLabel = stringResource(R.string.leave_unsaved_confirm),
            onPrimary = {
                askDiscard = false
                editing = false
            },
            secondaryLabel = stringResource(R.string.leave_unsaved_stay),
            onDismiss = { askDiscard = false }
        )
    }
    // 다시 분석하면 손으로 고친 kcal이 AI 값으로 돌아간다
    if (askOverwrite) {
        DnDialog(
            title = stringResource(R.string.scale_item_overwrite_title),
            body = stringResource(R.string.scale_item_overwrite_body),
            primaryLabel = stringResource(R.string.analyze_again),
            onPrimary = {
                askOverwrite = false
                submit()
            },
            onDismiss = { askOverwrite = false }
        )
    }
}

private fun ScaleKind.inputLabel(): Int = when (this) {
    ScaleKind.BREAKFAST -> R.string.category_breakfast
    ScaleKind.LUNCH -> R.string.category_lunch
    ScaleKind.DINNER -> R.string.category_dinner
    ScaleKind.SNACK -> R.string.category_snack
    else -> R.string.category_exercise
}

@Composable
private fun SheetButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(DnDimens.RadiusChip),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = modifier.height(48.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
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
