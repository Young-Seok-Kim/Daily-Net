package com.youngs.dailynet.ui.view

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.youngs.dailynet.R
import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.ui.theme.DnDimens
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.Ink
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.util.NetPreview
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/** 저울 한 장면. 화면 테마 색으로 그린다 */
@Composable
fun NetScale(frame: () -> ScaleFrame, modifier: Modifier = Modifier, compact: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val net = DnTheme.net
    val inLabel = stringResource(R.string.scale_in)
    val outLabel = stringResource(R.string.scale_out)
    val art = remember(colors, net, inLabel, outLabel, compact) {
        NetScaleArt(
            ScalePalette(
                metal = colors.outline.toArgb(),
                pan = colors.outlineVariant.toArgb(),
                line = colors.outline.toArgb(),
                text = colors.onSurface.toArgb(),
                subText = colors.onSurfaceVariant.toArgb(),
                mint = net.mint.toArgb(),
                coral = net.coral.toArgb(),
                // 다크 모드 카드와 잉크색이 거의 같아 그림이 묻힌다
                dark = (if (colors.surface.luminance() < 0.5f) colors.onSurfaceVariant else Ink).toArgb()
            ),
            inLabel, outLabel, compact
        )
    }
    Canvas(modifier = modifier.aspectRatio(NetScaleArt.WIDTH / if (compact) NetScaleArt.COMPACT_HEIGHT else NetScaleArt.HEIGHT)) {
        drawIntoCanvas { art.draw(it.nativeCanvas, size.width, frame()) }
    }
}

/**
 * 리포트 맨 위 요약. 먹은 것과 쓴 것 사이에 낮은 저울을 두고, 아래에 순칼로리와 권장 대비 막대를 둔다.
 * 끼니 카드가 첫 화면에서 밀려나지 않게 낮게 유지한다. 분석이 막 끝났으면([play]) 카드가 화면에 들어올 때 끼니와 소모를 하나씩 올려 보여준다.
 * 연출 중에 누르면 건너뛰고, 멈춘 뒤 누르면 다시 본다.
 */
@Composable
fun SummaryScaleCard(detail: AnalysisDetail, play: Boolean, onPreview: (() -> Unit)?) {
    val story = remember(detail) { NetScaleStory(scaleItemsOf(detail)) }
    // 초가 아니라 비율로 든다. kcal을 고쳐 항목 수가 바뀌어도 끝난 상태가 끝난 상태로 남는다
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    suspend fun run() {
        progress.snapTo(0f)
        progress.animateTo(1f, tween((story.duration * 1000).toInt(), easing = LinearEasing))
    }

    // 분석이 끝난 순간에는 아직 화면 밖일 수 있다. 빈 저울로 기다렸다가 보일 때 시작한다
    var waiting by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(play) {
        if (play) {
            progress.snapTo(0f)
            waiting = true
        }
    }
    LaunchedEffect(waiting, visible) {
        if (waiting && visible) {
            waiting = false
            scope.launch { run() }
        }
    }

    val label = stringResource(R.string.scale_desc, detail.totals.intake, detail.totals.burned, detail.totals.net)
    val frame = { if (progress.value >= 1f) story.end() else story.frame(progress.value * story.duration) }
    // 숫자는 물건이 놓일 때만 바뀐다. 매 프레임 카드를 다시 그리지 않게 합계만 따로 본다
    val sums by remember(story) {
        derivedStateOf {
            // 끝난 뒤에는 저울에 못 올린 값까지 든 기록의 합계를 그대로 쓴다
            if (progress.value >= 1f) detail.totals.intake to detail.totals.burned
            else frame().let { it.intake to it.burned }
        }
    }
    val net = DnTheme.net
    val rec = detail.recommended.calories
    val over = rec > 0 && detail.totals.intake > rec

    DnCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentPadding = PaddingValues(horizontal = DnDimens.CardPadding, vertical = 14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // 숫자가 0에서 네 자리로 늘어나는 동안 저울 크기가 흔들리지 않게 폭을 잡아 둔다
            StatCell(
                label = stringResource(R.string.scale_in),
                value = formatKcal(sums.first),
                modifier = Modifier.widthIn(min = 68.dp)
            )
            NetScale(
                frame = frame,
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .onGloballyPositioned { visible = it.boundsInWindow().height > it.size.height * 0.6f }
                    .semantics { contentDescription = label }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        scope.launch { if (progress.value < 1f) progress.snapTo(1f) else run() }
                    }
            )
            StatCell(
                label = stringResource(R.string.scale_out),
                value = formatKcal(sums.second),
                modifier = Modifier.widthIn(min = 68.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            KcalValue(
                value = sums.first - sums.second,
                style = MaterialTheme.typography.headlineSmall,
                withUnit = true,
                modifier = Modifier.weight(1f)
            )
            if (onPreview != null) {
                Button(
                    onClick = onPreview,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(stringResource(R.string.preview_open), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (rec > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.report_intake_vs, rec),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(if (over) R.string.report_over else R.string.report_under),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (over) net.surplus else net.deficit
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DnDimens.BarThin)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((detail.totals.intake.toFloat() / rec).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (over) net.coral else net.mint)
                )
            }
        }
    }
}

/** 오늘 같은 날이 7일 이어지면. 하루치씩 길어지는 막대 7개 */
@Composable
fun WeekProjectionCard(net: Int) {
    val colors = DnTheme.net
    DnCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.week_projection_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            KcalValue(
                value = NetPreview.weekNet(net), style = MaterialTheme.typography.titleLarge,
                withUnit = true, signed = true
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            for (day in 1..7) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(if (net == 0) 0.05f else day / 7f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (net <= 0) colors.mint else colors.coral)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.week_projection_note, weekKgText(net)),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 7일치 예상 체중 변화. "-0.7". 0으로 반올림되는 값에 "-0.0"이 찍히지 않게 한다 */
fun weekKgText(net: Int): String {
    val kg = NetPreview.fatKg(NetPreview.weekNet(net))
    return if (abs(kg) < 0.05) "0.0" else String.format(Locale.getDefault(), "%+.1f", kg)
}
