package com.youngs.dailynet.ui.view

import androidx.core.content.res.ResourcesCompat
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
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

/**
 * 저울 한 장면. 화면 테마 색으로 그린다.
 * @param onField 민트·코랄 면 위인지. 흰 카드 위에서는 먹은 것 블록이 묻히지 않게 민트로 칠한다
 */
@Composable
fun NetScale(
    frame: () -> ScaleFrame,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onField: Boolean = false,
    /** 블록을 눌렀을 때. null이면 누를 수 없다 */
    onItemClick: ((ScaleKind) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val net = DnTheme.net
    val context = LocalContext.current
    val inLabel = stringResource(R.string.scale_in)
    val outLabel = stringResource(R.string.scale_out)
    val names = mapOf(
        ScaleKind.BREAKFAST to stringResource(R.string.report_breakfast),
        ScaleKind.LUNCH to stringResource(R.string.report_lunch),
        ScaleKind.DINNER to stringResource(R.string.report_dinner),
        ScaleKind.SNACK to stringResource(R.string.report_snack),
        ScaleKind.EXTRA_FOOD to stringResource(R.string.scale_extra),
        ScaleKind.BMR to stringResource(R.string.receipt_bmr),
        ScaleKind.STEPS to stringResource(R.string.scale_steps),
        ScaleKind.WORKOUT to stringResource(R.string.receipt_exercise)
    )
    val height = if (compact) NetScaleArt.COMPACT_HEIGHT else NetScaleArt.HEIGHT
    val art = remember(colors, net, names, height, onField) {
        val ink = if (onField) net.onField else colors.onSurface
        NetScaleArt(
            ScalePalette(
                beam = ink.toArgb(),
                text = ink.toArgb(),
                eat = (if (onField) net.blockEat else net.mint).toArgb(),
                onEat = Ink.toArgb(),
                burn = (if (onField) net.blockBurn else colors.onSurface).toArgb(),
                onBurn = (if (onField) net.onBlockBurn else colors.surface).toArgb()
            ),
            inLabel, outLabel, names,
            ResourcesCompat.getFont(context, R.font.barlow_condensed_digits), height
        )
    }
    val click by rememberUpdatedState(onItemClick)
    val currentFrame by rememberUpdatedState(frame)
    val touch = if (onItemClick == null) Modifier else Modifier
        .pointerInput(height) {
            detectTapGestures { at ->
                val unit = NetScaleArt.WIDTH / size.width
                NetScaleArt.hit(at.x * unit, at.y * unit, currentFrame(), height)?.let { click?.invoke(it) }
            }
        }
        .semantics {
            // 그림 하나라 블록마다 초점을 줄 수 없다. 읽어주기 기능에서는 동작 목록으로 고른다
            customActions = frame().items.map { item ->
                CustomAccessibilityAction("${names[item.kind].orEmpty()} ${item.kcal} kcal") {
                    click?.invoke(item.kind)
                    true
                }
            }
        }
    Canvas(modifier = modifier.then(touch).aspectRatio(NetScaleArt.WIDTH / height)) {
        drawIntoCanvas { art.draw(it.nativeCanvas, size.width, frame()) }
    }
}

/**
 * 리포트 맨 위 요약. 결과 색 면 위에 "735 kcal 더 썼어요"와 블록 저울을 두고, 아래에 권장 대비 막대를 둔다.
 * 분석이 막 끝났으면([play]) 카드가 화면에 들어올 때 끼니와 소모를 하나씩 올려 보여준다.
 * 연출 중에 블록을 누르면 건너뛰고, 멈춘 뒤 누르면 홈 저울처럼 그 항목의 내역을 연다([onItemClick]).
 */
@Composable
fun SummaryScaleCard(
    detail: AnalysisDetail,
    play: Boolean,
    onPreview: (() -> Unit)?,
    /** 블록을 눌렀을 때. null이면 누를 수 없다 */
    onItemClick: ((ScaleKind) -> Unit)? = null
) {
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
    val net = DnTheme.net
    val rec = detail.recommended.calories
    val over = rec > 0 && detail.totals.intake > rec

    Column(modifier = Modifier.fillMaxWidth()) {
        // 문장은 연출 중에도 최종 결과를 적는다. 숫자가 오르내리면 다 읽기 전에 바뀐다
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DnDimens.RadiusCard))
                .background(net.field(detail.totals.net))
                .padding(top = 12.dp)
        ) {
            // 메인 맨 위 결과 면과 같은 모양
            NetStatement(
                net = detail.totals.net, plain = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
            NetScale(
                frame = frame,
                compact = true,
                onField = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { visible = it.boundsInWindow().height > it.size.height * 0.6f }
                    .semantics { contentDescription = label },
                onItemClick = onItemClick?.let { open ->
                    { kind ->
                        if (progress.value < 1f) scope.launch { progress.snapTo(1f) } else open(kind)
                    }
                }
            )
        }
        if (onPreview != null) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onPreview,
                shape = RoundedCornerShape(DnDimens.RadiusChip),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(R.string.preview_open), style = MaterialTheme.typography.titleSmall)
            }
        }
        if (rec > 0) {
            Spacer(modifier = Modifier.height(14.dp))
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
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((detail.totals.intake.toFloat() / rec).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(net.area(if (over) 1 else -1))
                )
            }
        }
    }
}

/** 오늘 같은 날이 7일 이어지면. 하루치씩 길어지는 막대 7개 */
@Composable
fun WeekProjectionCard(net: Int) {
    val colors = DnTheme.net
    ReportBlock {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.week_projection_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            NetValue(net = NetPreview.weekNet(net), size = 24.sp)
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
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.area(net))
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
