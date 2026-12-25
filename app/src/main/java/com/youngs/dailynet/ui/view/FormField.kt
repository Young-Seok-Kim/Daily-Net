package com.youngs.dailynet.ui.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youngs.dailynet.R

/*
 * 시트와 수정 화면의 입력칸. 하루 입력 화면([InputSection])과 같은 모양이다.
 * 테두리 상자 없이 제목과 얇은 선으로 나누고, 적고 있는 칸만 바탕이 민트로 바뀐다.
 */

/** 바탕과 선을 칸 밖 [bleed]만큼 넓혀 그린다. 글자는 시트 제목과 줄이 맞고 바탕은 시트 끝까지 닿는다 */
private fun Modifier.formBand(band: Color, line: Color, bleed: Dp) = drawBehind {
    val out = bleed.toPx()
    val stroke = 1.dp.toPx()
    drawRect(band, Offset(-out, 0f), Size(size.width + out * 2, size.height))
    drawRect(line, Offset(-out, size.height - stroke), Size(size.width + out * 2, stroke))
}

@Composable
private fun FormLabel(label: String) = Text(
    text = label,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onSurface,
    modifier = Modifier.padding(bottom = 4.dp)
)

@Composable
private fun formTextStyle() = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp)

/**
 * @param bleed 바탕을 좌우로 넓힐 폭. 기본은 시트의 안쪽 여백이다
 * @param below 글 아래 (추천 칩). 적는 중인지를 받아 칩 색을 맞춘다
 */
@Composable
internal fun FormField(
    label: String?,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    note: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboard: KeyboardType = KeyboardType.Text,
    bleed: Dp = DnDialogDefaults.Padding,
    onFocus: (Boolean) -> Unit = {},
    below: @Composable ColumnScope.(focused: Boolean) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val requester = remember { FocusRequester() }
    val band by animateColorAsState(
        if (focused) colors.primaryContainer else colors.primaryContainer.copy(alpha = 0f), label = "formBand"
    )
    val style = formTextStyle()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .formBand(band, colors.outlineVariant, bleed)
            .clickable(interactionSource = null, indication = null) { requester.requestFocus() }
            .padding(top = 8.dp, bottom = 10.dp)
    ) {
        if (label != null) FormLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            textStyle = style.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(requester)
                .onFocusChanged { onFocus(it.isFocused) }
                .semantics { contentDescription = label ?: hint },
            decorationBox = { inner ->
                Box {
                    if (value.text.isEmpty()) Text(hint, style = style, color = colors.onSurfaceVariant.copy(alpha = 0.8f))
                    inner()
                }
            }
        )
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        below(focused)
    }
}

/** 글자만 주고받는 칸 */
@Composable
internal fun FormField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    note: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboard: KeyboardType = KeyboardType.Text,
    bleed: Dp = DnDialogDefaults.Padding
) {
    // 밖에서 글이 바뀌면(칩으로 넣기 등) 커서를 끝에 둔다. 걸러 낸 글자(숫자만 받는 칸)도 여기서 맞춰진다
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    FormField(
        label = label,
        value = shown,
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier,
        hint = hint,
        note = note,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboard = keyboard,
        bleed = bleed
    )
}

/** 누르면 선택 창이 뜨는 칸 (날짜·시각). [onClear]가 있으면 끝에 지우기 버튼 */
@Composable
internal fun DateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    hint: String = "",
    bleed: Dp = DnDialogDefaults.Padding
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .formBand(Color.Transparent, colors.outlineVariant, bleed)
            .clickable(onClick = onClick)
            .padding(top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            FormLabel(label)
            Text(
                text = value.ifEmpty { hint },
                style = formTextStyle(),
                color = if (value.isEmpty()) colors.onSurfaceVariant.copy(alpha = 0.8f) else colors.onSurface
            )
        }
        onClear?.let { clear ->
            TextButton(onClick = clear) { Text(stringResource(R.string.pass_clear_date)) }
        }
    }
}
