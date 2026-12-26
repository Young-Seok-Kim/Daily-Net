package com.youngs.dailynet.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.MainActivity
import com.youngs.dailynet.ui.view.ScaleItem
import com.youngs.dailynet.ui.view.ScaleKind
import com.youngs.dailynet.ui.view.formatKcal
import com.youngs.dailynet.ui.view.scaleItemsOf
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * 홈 화면에 오늘의 순칼로리를 띄우는 2x1 위젯.
 *
 * 저녁 9시에 한 번 울리는 리마인더와 목적이 다르다. 리마인더는 놓치면 끝이지만
 * 위젯은 홈 화면을 볼 때마다 눈에 들어와, 앱을 여는 이유를 하루 종일 남겨둔다.
 *
 * 홈 화면의 결과 면을 옮겨 온 모양이다. 글자색이 결과를 말하고 저울이 무거운 쪽으로 기운다.
 * - **정산 전**: 보여줄 값이 없어 홈의 "오늘의 정산" 단추와 같은 색으로 입력을 권한다.
 * - **정산 완료**: 흰 카드 위에 결과 색 글자로 쓴다. 더 쓴 날은 초록, 더 먹은 날은 코랄이고
 *   저울도 무거운 쪽만 그 결과 색으로 칠한다. 숫자 글꼴도 홈과 같다.
 *   저울을 못 넣는 폭이면 숫자와 글자를 가운데에 둔다.
 *
 * 데이터는 Room만 읽는다. 위젯이 네트워크를 타면 홈 화면을 넘길 때마다
 * Firestore를 왕복하게 되고, 오프라인에서는 빈 위젯이 된다.
 */
class TodayWidget : GlanceAppWidget() {

    /**
     * 실제 크기를 받아 그 안에 맞춰 그린다.
     *
     * 폭에 따라 한 칸은 숫자와 방향만, 두 칸은 작은 저울, 네 칸×두 칸은 끼니별 블록 저울까지 보여준다.
     * 저울은 비율이 있는 그림이라 실제 크기를 알아야 자리를 다 쓸 수 있다.
     */
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = todayDate()
        val dao = dao(context)

        // 첫 화면에 쓸 값을 미리 읽어둔다.
        // 흐름의 초기값을 null로 두면 위젯을 그릴 때마다 "정산 전"이 한 번 스쳐 지나간다.
        val initial = runCatching { dao.getDailyRecordByDate(today) }.getOrNull()

        provideContent {
            // 위젯이 살아 있는 동안 Room을 직접 지켜본다.
            //
            // 밖에서 updateAll()로 밀어넣는 경로만 두면, 이미 돌고 있는 세션이 끝나기를
            // 기다리느라 분석을 끝내고도 1분 넘게 옛 값이 남는다. (실제로 겪은 증상이다)
            // 여기서 구독하면 기록이 저장되는 순간 곧바로 다시 그려진다.
            //
            // updateAll() 경로도 그대로 둔다. 위젯이 잠들어 세션이 없을 때는
            // 이 구독이 돌지 않으므로 둘 다 필요하다.
            val record by remember(today) { dao.observeDailyRecordByDate(today) }
                .collectAsState(initial = initial)

            // 분석을 마친 기록만 값을 갖는다. 없으면 정산 전으로 본다.
            WidgetContent(context, record?.takeIf { it.finalized })
        }
    }

    @Composable
    internal fun WidgetContent(context: Context, record: DailyRecordModel?) {
        // 탭하면 오늘 정산 화면으로 바로 들어간다.
        // 메인으로 보내면 위젯을 누른 이유(오늘 기록)를 한 번 더 찾아 들어가야 한다.
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_INPUT)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val size = LocalSize.current
        val background = when {
            record == null -> IdleColor
            record.netCalories <= 0 -> DeficitField
            else -> SurplusField
        }
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(background)
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(intent)),
            contentAlignment = Alignment.CenterStart
        ) {
            when {
                record == null -> NotRecorded(context, size)
                size.width < WIDE -> Compact(context, record, size)
                else -> Result(context, record, size)
            }
        }
    }

    @Composable
    private fun NotRecorded(context: Context, size: DpSize) {
        val compact = size.width < WIDE
        val large = isLarge(size)
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = if (compact) 4.dp else 16.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = if (compact) Alignment.Horizontal.CenterHorizontally else Alignment.Horizontal.Start
        ) {
            Text(
                text = context.getString(R.string.widget_not_recorded),
                style = TextStyle(
                    color = OnIdle,
                    fontSize = if (compact) 14.sp else if (large) 26.sp else 19.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            // 한 칸에서는 안내 문구를 넣을 자리가 없다. "정산하기"만으로 뜻이 통한다.
            if (!compact) {
                Text(
                    text = context.getString(R.string.widget_not_recorded_hint),
                    style = TextStyle(color = OnIdle, fontSize = if (large) 14.sp else 12.sp),
                    maxLines = 1
                )
            }
        }
    }

    /** 한 칸. 숫자와 방향만 */
    @Composable
    private fun Compact(context: Context, record: DailyRecordModel, size: DpSize) {
        val color = statusColor(record.netCalories)
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = GlanceModifier.padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                NumberImage(context, record.netCalories, height = 24.dp, maxWidth = size.width - 20.dp, color = color)
                Spacer(modifier = GlanceModifier.height(3.dp))
                // 부호를 뺐으므로 어느 쪽인지는 한 칸에서도 말로 남긴다
                Words(context.getString(sideText(record.netCalories)), 12, color)
            }
        }
    }

    @Composable
    private fun Result(context: Context, record: DailyRecordModel, size: DpSize) {
        val large = isLarge(size)
        val items = remember(record) { scaleItemsOf(record) }
        // 항목이 없는 옛 기록은 올릴 것이 없다. 빈 저울은 0kcal로 읽힌다
        val art = when {
            items.isEmpty() || size.width < WITH_SCALE -> null
            large -> WidgetArt.Size.FULL
            else -> WidgetArt.Size.MINI
        }
        // 글자가 저울에 밀려 잘리는 폭이면 "더 씀"으로 줄인다
        val words = if (art == WidgetArt.Size.MINI && size.width < FULL_WORDS) sideText(record.netCalories)
        else if (record.netCalories <= 0) R.string.net_words_burned else R.string.net_words_eaten
        // 저울이 없으면 오른쪽 절반이 비어 보인다. 이때는 숫자와 글자를 가운데에 모은다
        val centered = art == null
        val deficit = record.netCalories <= 0
        val color = statusColor(record.netCalories)

        Row(
            modifier = GlanceModifier.fillMaxSize().padding(
                start = if (centered) 12.dp else if (large) 16.dp else 14.dp,
                end = 12.dp
            ),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier.defaultWeight(),
                contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
            ) {
                Column(
                    horizontalAlignment = if (centered) Alignment.Horizontal.CenterHorizontally
                    else Alignment.Horizontal.Start
                ) {
                    NumberImage(
                        context, record.netCalories,
                        height = if (large) 42.dp else 29.dp,
                        maxWidth = if (large) 110.dp else size.width - 24.dp - if (centered) 0.dp else MINI_WIDTH,
                        color = color
                    )
                    Spacer(modifier = GlanceModifier.height(if (large) 8.dp else 4.dp))
                    Words(context.getString(words), if (large) 14 else 12, color)
                }
            }
            if (art == WidgetArt.Size.MINI) {
                ScaleImage(context, items, art, DpSize(MINI_WIDTH, MINI_WIDTH * (art.height / art.width)), deficit)
            } else if (art != null) {
                val ratio = art.width / art.height
                val width = minOf(size.width - LARGE_TEXT, (size.height - 16.dp) * ratio)
                ScaleImage(context, items, art, DpSize(width, width / ratio), deficit)
            }
        }
    }

    @Composable
    private fun Words(text: String, size: Int, color: ColorProvider) {
        Text(
            text = text,
            style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Medium),
            maxLines = 1
        )
    }

    @Composable
    private fun NumberImage(context: Context, net: Int, height: Dp, maxWidth: Dp, color: ColorProvider) {
        val text = formatKcal(abs(net))
        val bitmap = remember(text) { WidgetArt.number(context, text) }
        val natural = height * (bitmap.width.toFloat() / bitmap.height)
        val fit = if (natural > maxWidth) maxWidth / natural else 1f
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = text,
            colorFilter = ColorFilter.tint(color),
            modifier = GlanceModifier.size(natural * fit, height * fit)
        )
    }

    /**
     * 색이 다른 그림을 겹쳐 저울 하나로 만든다.
     *
     * 흰 카드 위이므로 무거운 쪽은 결과 색(더 쓴 날 초록·더 먹은 날 코랄),
     * 가벼운 쪽은 연한 민트로 칠한다. 저울대와 받침은 잉크색이다.
     */
    @Composable
    private fun ScaleImage(
        context: Context, items: List<ScaleItem>, art: WidgetArt.Size, size: DpSize, deficit: Boolean
    ) {
        val layers = if (art.labeled) WidgetArt.Layer.entries
        else listOf(WidgetArt.Layer.BEAM, WidgetArt.Layer.EAT, WidgetArt.Layer.BURN)
        val heavy = if (deficit) DeficitText else SurplusText
        val eat = if (deficit) SoftColor else heavy
        val burn = if (deficit) heavy else SoftColor
        val onEat = if (deficit) OnSoft else OnStatus
        val onBurn = if (deficit) OnStatus else OnSoft
        Box(modifier = GlanceModifier.size(size.width, size.height)) {
            layers.forEach { layer ->
                val bitmap = remember(items, art, layer) {
                    WidgetArt.scale(context, items, art, layer, scaleNames(context))
                }
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(
                        when (layer) {
                            WidgetArt.Layer.BEAM -> OnField
                            WidgetArt.Layer.EAT -> eat
                            WidgetArt.Layer.ON_EAT -> onEat
                            WidgetArt.Layer.BURN -> burn
                            WidgetArt.Layer.ON_BURN -> onBurn
                        }
                    ),
                    modifier = GlanceModifier.size(size.width, size.height)
                )
            }
        }
    }

    private fun sideText(net: Int) = if (net <= 0) R.string.net_side_burned else R.string.net_side_eaten

    private fun isLarge(size: DpSize) = size.width >= 250.dp && size.height >= 110.dp

    private fun scaleNames(context: Context): Map<ScaleKind, String> = mapOf(
        ScaleKind.BREAKFAST to R.string.report_breakfast,
        ScaleKind.LUNCH to R.string.report_lunch,
        ScaleKind.DINNER to R.string.report_dinner,
        ScaleKind.SNACK to R.string.report_snack,
        ScaleKind.EXTRA_FOOD to R.string.scale_extra,
        ScaleKind.BMR to R.string.receipt_bmr,
        ScaleKind.STEPS to R.string.scale_steps,
        ScaleKind.WORKOUT to R.string.receipt_exercise
    ).mapValues { context.getString(it.value) }

    companion object {
        /** 이보다 좁으면 한 칸으로 본다 */
        private val WIDE = 110.dp

        /** 작은 저울을 둘 수 있는 폭과, 그 옆에 "kcal 더 먹었어요"까지 들어가는 폭 */
        private val WITH_SCALE = 130.dp
        private val FULL_WORDS = 184.dp

        private val MINI_WIDTH = 54.dp

        /** 네 칸 크기에서 숫자와 글자가 쓰는 폭 */
        private val LARGE_TEXT = 138.dp

        /**
         * 위젯 색은 전부 색 리소스로 둔다.
         *
         * Glance 1.1.1에는 day/night를 코드에서 함께 지정하는 ColorProvider가 없다.
         * 리소스로 두면 `values-night/colors.xml`이 다크모드를 알아서 처리하고,
         * 위젯이 그려지는 시점에 시스템 테마에 맞는 값이 해석된다.
         *
         * 결과 면은 흰 카드이고 글자색은 Compose 쪽 DeficitLight·SurplusLight
         * (다크는 DeficitDark·SurplusDark)와 같은 값이어야 한다.
         */
        private val IdleColor = ColorProvider(R.color.widget_idle)
        private val OnIdle = ColorProvider(R.color.widget_on_idle)
        private val DeficitField = ColorProvider(R.color.widget_field_deficit)
        private val SurplusField = ColorProvider(R.color.widget_field_surplus)
        private val DeficitText = ColorProvider(R.color.widget_deficit)
        private val SurplusText = ColorProvider(R.color.widget_surplus)
        private val OnField = ColorProvider(R.color.widget_on_field)
        private val SoftColor = ColorProvider(R.color.widget_soft)
        private val OnSoft = ColorProvider(R.color.widget_on_soft)
        private val OnStatus = ColorProvider(R.color.widget_on_status)

        /** 순칼로리 부호에 따른 결과 글자색. 0은 적자 쪽으로 친다 (앱 전체 규칙) */
        private fun statusColor(net: Int): ColorProvider = if (net <= 0) DeficitText else SurplusText

        /**
         * 앱과 같은 방식으로 오늘 날짜를 구한다.
         *
         * 위젯이 그릴 때마다 새로 계산하므로, 앱을 켜둔 채 자정을 넘겨도 위젯은 날짜가 바뀐다.
         */
        private fun todayDate(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        private fun dao(context: Context): DailyRecordDao =
            EntryPointAccessors
                .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
                .dailyRecordDao()

        /**
         * 홈 화면에 붙어 있는 모든 위젯을 다시 그린다.
         *
         * 기록이 바뀌는 지점(분석 완료 / 기록 삭제 / 로그아웃)에서 호출한다.
         * 위젯이 스스로 갱신되는 주기는 30분이라, 이 호출이 없으면 방금 분석한 결과가
         * 최대 30분 동안 위젯에 안 나타난다.
         */
        suspend fun refresh(context: Context) {
            runCatching { TodayWidget().updateAll(context.applicationContext) }
        }
    }
}

/**
 * 위젯은 Hilt가 생성자 주입을 해주지 않으므로(시스템이 만든다) EntryPoint로 꺼내 쓴다.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun dailyRecordDao(): DailyRecordDao
}
