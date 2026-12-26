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
import androidx.glance.layout.width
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
import com.youngs.dailynet.util.currentStreak
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
 *   숫자 글꼴도 홈과 같다. 위에 부호 붙은 순칼로리, 아래에 연속 정산 일수를 둔다.
 *   저울은 끼니 이름까지 읽히는 네 칸×두 칸에서만 그리고 무거운 쪽을 결과 색으로 칠한다.
 *
 * 데이터는 Room만 읽는다. 위젯이 네트워크를 타면 홈 화면을 넘길 때마다
 * Firestore를 왕복하게 되고, 오프라인에서는 빈 위젯이 된다.
 */
class TodayWidget : GlanceAppWidget() {

    /**
     * 실제 크기를 받아 그 안에 맞춰 그린다.
     *
     * 어느 크기든 순칼로리와 연속 일수를 두고, 네 칸×두 칸은 끼니별 블록 저울까지 보여준다.
     * 저울은 비율이 있는 그림이라 실제 크기를 알아야 자리를 다 쓸 수 있다.
     */
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = todayDate()
        val dao = dao(context)

        // 첫 화면에 쓸 값을 미리 읽어둔다.
        // 흐름의 초기값을 null로 두면 위젯을 그릴 때마다 "정산 전"이 한 번 스쳐 지나간다.
        val initial = runCatching { dao.getDailyRecordByDate(today) }.getOrNull()

        val streakFlow = dao.observeSettledDates().map { currentStreak(it, today) }
        val initialStreak = runCatching { streakFlow.first() }.getOrDefault(0)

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

            val streak by remember(today) { streakFlow }.collectAsState(initial = initialStreak)

            // 분석을 마친 기록만 값을 갖는다. 없으면 정산 전으로 본다.
            WidgetContent(context, record?.takeIf { it.finalized }, streak)
        }
    }

    @Composable
    internal fun WidgetContent(context: Context, record: DailyRecordModel?, streak: Int = 0) {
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
                record == null -> NotRecorded(context, size, streak)
                else -> Result(context, record, size, streak)
            }
        }
    }

    @Composable
    private fun NotRecorded(context: Context, size: DpSize, streak: Int) {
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
                    // 이어지던 연속이 있으면 그것이 오늘 정산할 이유다
                    text = if (streak > 0) context.getString(R.string.widget_streak, streak)
                    else context.getString(R.string.widget_not_recorded_hint),
                    style = TextStyle(color = OnIdle, fontSize = if (large) 14.sp else 12.sp),
                    maxLines = 1
                )
            }
        }
    }

    /** 결과. 위에 부호 붙은 순칼로리, 아래에 연속 정산 일수. 큰 크기에서만 옆에 저울을 둔다 */
    @Composable
    private fun Result(context: Context, record: DailyRecordModel, size: DpSize, streak: Int) {
        val large = isLarge(size)
        val oneCell = size.width < WIDE
        // 항목이 없는 옛 기록은 올릴 것이 없다. 빈 저울은 0kcal로 읽힌다
        val items = remember(record) { if (large) scaleItemsOf(record) else emptyList() }
        val centered = items.isEmpty()
        val side = if (oneCell) 6.dp else if (centered) 12.dp else 16.dp

        Row(
            modifier = GlanceModifier.fillMaxSize().padding(start = side, end = if (oneCell) 6.dp else 12.dp),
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
                    val color = statusColor(record.netCalories)
                    val room = if (centered) size.width - side * 2 else LARGE_TEXT - 28.dp
                    // 한 칸에는 단위가 들어가지 않는다. 다른 크기는 단위 자리를 먼저 떼고 숫자를 맞춘다
                    val unit = if (oneCell) 0.dp else if (large) 32.dp else 28.dp
                    Row(verticalAlignment = Alignment.Vertical.Bottom) {
                        NumberImage(
                            context, record.netCalories,
                            height = if (large) 38.dp else if (oneCell) 24.dp else 26.dp,
                            maxWidth = room - unit,
                            color = color
                        )
                        if (!oneCell) {
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Words("kcal", if (large) 14 else 12, color)
                        }
                    }
                    if (streak > 0) {
                        Spacer(modifier = GlanceModifier.height(if (large) 8.dp else 3.dp))
                        // 한 칸에는 "일 연속"까지 들어가지 않는다
                        Words(
                            if (oneCell) "🔥$streak" else context.getString(R.string.widget_streak, streak),
                            if (large) 14 else 12, OnField
                        )
                    }
                }
            }
            if (!centered) {
                val art = WidgetArt.Size.FULL
                val ratio = art.width / art.height
                val width = minOf(size.width - LARGE_TEXT, (size.height - 16.dp) * ratio)
                ScaleImage(context, items, art, DpSize(width, width / ratio), record.netCalories <= 0)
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
        // 말을 뺐으므로 어느 쪽인지는 부호가 말한다. 화면 낭독은 문장으로 읽는다
        val text = (if (net < 0) "-" else if (net > 0) "+" else "") + formatKcal(abs(net))
        val spoken = context.getString(
            if (net <= 0) R.string.net_full_burned else R.string.net_full_eaten, formatKcal(abs(net))
        )
        val bitmap = remember(text) { WidgetArt.number(context, text) }
        val natural = height * (bitmap.width.toFloat() / bitmap.height)
        val fit = if (natural > maxWidth) maxWidth / natural else 1f
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = spoken,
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
        val heavy = if (deficit) DeficitText else SurplusText
        val eat = if (deficit) SoftColor else heavy
        val burn = if (deficit) heavy else SoftColor
        val onEat = if (deficit) OnSoft else OnStatus
        val onBurn = if (deficit) OnStatus else OnSoft
        Box(modifier = GlanceModifier.size(size.width, size.height)) {
            WidgetArt.Layer.entries.forEach { layer ->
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

        /** 네 칸 크기에서 숫자와 글자가 쓰는 폭 */
        private val LARGE_TEXT = 148.dp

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
