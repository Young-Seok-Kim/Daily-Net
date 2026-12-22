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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.youngs.dailynet.ui.theme.DnTheme
import com.youngs.dailynet.ui.theme.Ink
import com.youngs.dailynet.ui.theme.tabular
import com.youngs.dailynet.util.NetPreview
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/** 저울 한 장면. 화면 테마 색으로 그린다 */
@Composable
fun NetScale(frame: () -> ScaleFrame, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val net = DnTheme.net
    val inLabel = stringResource(R.string.scale_in)
    val outLabel = stringResource(R.string.scale_out)
    val art = remember(colors, net, inLabel, outLabel) {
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
            inLabel, outLabel
        )
    }
    Canvas(modifier = modifier.aspectRatio(NetScaleArt.WIDTH / NetScaleArt.HEIGHT)) {
        drawIntoCanvas { art.draw(it.nativeCanvas, size.width, frame()) }
    }
}

/**
 * 리포트의 저울 카드. 분석이 막 끝났으면([play]) 카드가 화면에 들어올 때 끼니와 소모를 하나씩 올려 보여준다.
 * 연출 중에 누르면 건너뛰고, 멈춘 뒤 누르면 다시 본다.
 */
@Composable
fun NetScaleCard(detail: AnalysisDetail, play: Boolean, onPreview: (() -> Unit)?) {
    val story = remember(detail) { NetScaleStory(scaleItemsOf(detail)) }
    // 초가 아니라 비율로 든다. kcal을 고쳐 항목 수가 바뀌어도 끝난 상태가 끝난 상태로 남는다
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    suspend fun run() {
        progress.snapTo(0f)
        progress.animateTo(1f, tween((story.duration * 1000).toInt(), easing = LinearEasing))
    }

    // 카드가 리포트 맨 아래라 분석이 끝난 순간에는 화면 밖이다. 빈 저울로 기다렸다가 보일 때 시작한다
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
    DnCard {
        SectionHeader(title = stringResource(R.string.scale_title))
        NetScale(
            frame = { if (progress.value >= 1f) story.end() else story.frame(progress.value * story.duration) },
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { visible = it.boundsInWindow().height > it.size.height * 0.6f }
                .semantics { contentDescription = label }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    scope.launch { if (progress.value < 1f) progress.snapTo(1f) else run() }
                }
        )
        if (onPreview != null) {
            Spacer(modifier = Modifier.height(8.dp))
            FilledTonalButton(onClick = onPreview, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(stringResource(R.string.preview_open), style = MaterialTheme.typography.labelLarge)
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
