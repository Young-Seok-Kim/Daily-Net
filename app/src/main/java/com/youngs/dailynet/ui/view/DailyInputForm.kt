package com.youngs.dailynet.ui.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youngs.dailynet.R
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.number

/*
 * 하루 입력 화면의 부품. 칸마다 테두리 상자를 두르지 않고 제목과 얇은 선으로만 나눈다.
 * 지금 적고 있는 칸만 바탕이 민트로 바뀐다.
 */

/**
 * 끼니·운동·비고 한 칸. 제목 아래에 바로 적는다. 빈 곳을 눌러도 입력이 시작된다.
 *
 * @param action 제목 오른쪽 (카메라)
 * @param below 글 아래 (즐겨찾기 칩). 적는 중인지를 받아 칩 색을 맞춘다
 */
@Composable
internal fun InputSection(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    enabled: Boolean,
    /** 나타나자마자 커서를 두고 키보드를 올린다 */
    autoFocus: Boolean = false,
    /** 값이 바뀔 때마다 커서를 두고 키보드를 올린다. 0이면 아무 일도 없다 */
    focusSignal: Int = 0,
    action: @Composable () -> Unit = {},
    below: @Composable ColumnScope.(focused: Boolean) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val requester = remember { FocusRequester() }
    val band by animateColorAsState(if (focused) colors.primaryContainer else colors.background, label = "inputBand")
    LaunchedEffect(Unit) { if (autoFocus) requester.requestFocus() }
    LaunchedEffect(focusSignal) { if (focusSignal > 0) requester.requestFocus() }
    // 칩이나 사진으로 글이 바뀌면 커서를 끝에 둔다. 글자만 넘기면 커서가 제자리에 남아 단어 중간에 이어 적힌다
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var last by remember { mutableStateOf(value) }
    if (value != last) {
        last = value
        if (value != field.text) field = TextFieldValue(value, TextRange(value.length))
    }
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 29.sp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(band)
            .clickable(interactionSource = null, indication = null, enabled = enabled) { requester.requestFocus() }
            .padding(horizontal = 20.dp)
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            action()
        }
        BasicTextField(
            value = field,
            onValueChange = {
                val changed = it.text != field.text
                field = it
                if (changed) onValueChange(it.text)
            },
            enabled = enabled,
            textStyle = style.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.onSurface),
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(requester)
                .semantics { contentDescription = title },
            decorationBox = { inner ->
                Box(modifier = Modifier.padding(bottom = 4.dp)) {
                    if (field.text.isEmpty()) Text(hint, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.8f))
                    inner()
                }
            }
        )
        below(focused)
    }
    HorizontalDivider(color = colors.outlineVariant)
}

/** 제목 오른쪽 카메라. 사진을 읽는 동안은 돌아가는 표시로 바뀐다 */
@Composable
internal fun MealPhotoButton(busy: Boolean, onClick: () -> Unit) {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.CenterEnd) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            IconButton(onClick = onClick) {
                Icon(painterResource(R.drawable.ic_camera), contentDescription = stringResource(R.string.photo_source_title))
            }
        }
    }
}

/** 맨 위 체중과 걸음. 숫자 하나씩이라 나란히 크게 둔다 */
@Composable
internal fun BodyNumbersRow(
    weight: String,
    onWeightChange: (String) -> Unit,
    /** 비었을 때 옅게 보일 지난 체중 */
    weightHint: String,
    steps: String,
    onStepsChange: (String) -> Unit,
    onRefreshSteps: () -> Unit,
    enabled: Boolean
) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        NumberCell(
            label = stringResource(R.string.input_weight),
            value = weight,
            onValueChange = onWeightChange,
            hint = weightHint.ifEmpty { "0.0" },
            unit = "kg",
            keyboard = KeyboardType.Decimal,
            enabled = enabled
        )
        VerticalDivider(
            modifier = Modifier.fillMaxHeight().padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        NumberCell(
            label = stringResource(R.string.scale_steps),
            value = steps,
            onValueChange = onStepsChange,
            hint = "0",
            unit = stringResource(R.string.input_steps_unit),
            keyboard = KeyboardType.Number,
            enabled = enabled,
            transformation = ThousandsTransformation
        ) {
            if (enabled) {
                IconButton(onClick = onRefreshSteps) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_steps),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun RowScope.NumberCell(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    unit: String,
    keyboard: KeyboardType,
    enabled: Boolean,
    transformation: VisualTransformation = VisualTransformation.None,
    action: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val requester = remember { FocusRequester() }
    val band by animateColorAsState(if (focused) colors.primaryContainer else colors.background, label = "numberBand")
    val style = TextStyle(fontSize = 34.sp, lineHeight = 40.sp).number()

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(band)
            .clickable(interactionSource = null, indication = null, enabled = enabled) { requester.requestFocus() }
            .padding(start = 20.dp, end = 4.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
            action()
        }
        Row {
            // 숫자 폭만큼만 차지해야 단위가 바로 뒤에 붙는다
            Box(modifier = Modifier.alignByBaseline()) {
                if (value.isEmpty()) Text(hint, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.55f), maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = style.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.onSurface),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                    visualTransformation = transformation,
                    interactionSource = interaction,
                    modifier = Modifier
                        .widthIn(min = 12.dp)
                        .width(IntrinsicSize.Min)
                        .focusRequester(requester)
                        .semantics { contentDescription = label }
                )
            }
            if (unit.isNotEmpty()) {
                Text(
                    unit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 4.dp).alignByBaseline()
                )
            }
        }
    }
}

/**
 * 아래에 고정한 줄. 왼쪽은 AI([side]), 오른쪽은 분석 버튼.
 *
 * @param strong 지금 눌러야 하는 버튼인지. 이미 분석을 마친 날을 다시 볼 때는 테두리만 둔다.
 *   리포트를 읽는 내내 진한 "다시 분석하기"가 떠 있으면 무심코 누르기 쉽다
 */
@Composable
internal fun RecordBottomBar(
    /** 키보드가 올라와 있으면 접는다. 없애면 [side]가 띄운 AI 시트까지 닫혀 높이만 0으로 둔다 */
    visible: Boolean,
    onAnalyze: () -> Unit,
    /** 읽기 전용이면 분석 버튼을 두지 않는다 */
    showAnalyze: Boolean,
    enabled: Boolean,
    strong: Boolean,
    side: @Composable () -> Unit,
    label: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .then(if (visible) Modifier else Modifier.height(0.dp).clipToBounds())
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        side()
        if (!showAnalyze) return@Row
        val modifier = Modifier.weight(1f).height(56.dp)
        val shape = RoundedCornerShape(DnDimens.RadiusTile)
        val padding = PaddingValues(horizontal = 12.dp)
        if (strong) {
            Button(onAnalyze, modifier, enabled, shape, contentPadding = padding, content = label)
        } else {
            OutlinedButton(
                onAnalyze, modifier, enabled, shape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                contentPadding = padding, content = label
            )
        }
    }
}

/** 걸음 수에 천 단위 쉼표를 찍어 보여준다. 값에는 숫자만 있다 */
internal object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val shown = buildString {
            digits.forEachIndexed { i, c ->
                if (i > 0 && (digits.length - i) % 3 == 0) append(',')
                append(c)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val right = digits.length - offset
                return shown.length - right - (right - 1).coerceAtLeast(0) / 3
            }

            override fun transformedToOriginal(offset: Int): Int = shown.take(offset).count { it != ',' }
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}
