package com.youngs.dailynet

import com.youngs.dailynet.ui.view.NetScaleArt
import com.youngs.dailynet.data.model.AnalysisDetail
import com.youngs.dailynet.data.model.AnalysisItem
import com.youngs.dailynet.data.model.CalorieTotals
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.data.model.MealCalories
import com.youngs.dailynet.ui.view.NetScaleStory
import com.youngs.dailynet.ui.view.ScaleItem
import com.youngs.dailynet.ui.view.ScaleKind
import com.youngs.dailynet.ui.view.previewItems
import com.youngs.dailynet.ui.view.scaleItemsOf
import com.youngs.dailynet.ui.view.weekKgText
import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.PreviewFood
import com.youngs.dailynet.util.PreviewLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 저울에 올라가는 값과 미리보기 산수가 리포트·서버와 같은지 */
class NetScaleTest {

    private val detail = AnalysisDetail(
        bmr = 1639,
        calories = MealCalories(breakfast = 210, lunch = 650, dinner = 400, snack = 0, exercise = 364),
        totals = CalorieTotals(intake = 1260, burned = 2003, net = -743),
        exercises = listOf(
            AnalysisItem("근력운동", 129, minutes = 30, mets = 3.5f),
            AnalysisItem("걸음 8,400보", 235)
        )
    )

    @Test
    fun `걸음과 운동을 가르고 0kcal은 올리지 않는다`() {
        assertEquals(
            listOf(
                ScaleItem(ScaleKind.BREAKFAST, 210), ScaleItem(ScaleKind.LUNCH, 650), ScaleItem(ScaleKind.DINNER, 400),
                ScaleItem(ScaleKind.BMR, 1639), ScaleItem(ScaleKind.STEPS, 235), ScaleItem(ScaleKind.WORKOUT, 129)
            ),
            scaleItemsOf(detail)
        )
    }

    @Test
    fun `저울의 합계가 리포트 합계와 같다`() {
        val end = NetScaleStory(scaleItemsOf(detail)).end()
        assertEquals(detail.totals.intake, end.intake)
        assertEquals(detail.totals.burned, end.burned)
        assertEquals(detail.totals.net, end.net)
    }

    @Test
    fun `연출은 빈 저울에서 시작해 마지막 모습으로 끝난다`() {
        val story = NetScaleStory(scaleItemsOf(detail))
        val first = story.frame(0f)
        assertEquals(0, first.net)
        assertEquals(0f, first.angle, 0.001f)
        assertTrue(first.drops.all { it == 0f })
        val last = story.frame(story.duration)
        assertEquals(story.end().net, last.net)
        assertTrue(last.drops.all { it == 1f })
        assertEquals(story.end().angle, last.angle, 0.3f)
    }

    @Test
    fun `적자면 쓴 쪽으로 흑자면 먹은 쪽으로 기울고 한계를 넘지 않는다`() {
        assertTrue(NetScaleStory.angleFor(-500) > 0)
        assertTrue(NetScaleStory.angleFor(500) < 0)
        assertEquals(0f, NetScaleStory.angleFor(0), 0.0001f)
        assertTrue(NetScaleStory.angleFor(-100000) <= NetScaleStory.MAX_ANGLE)
    }

    @Test
    fun `올릴 것이 없어도 죽지 않는다`() {
        val story = NetScaleStory(emptyList())
        assertEquals(0, story.frame(0f).net)
        assertEquals(0, story.end().net)
    }

    @Test
    fun `걸음과 운동 소모는 서버 식과 같다`() {
        // exerciseCalc.js 주석의 실제 사례: 89.5kg 6199보 = 222
        assertEquals(222, NetPreview.stepKcal(89.5f, 6199))
        assertEquals(129, NetPreview.workoutKcal(3.5, 70f, 30))
        assertEquals(0, NetPreview.stepKcal(0f, 5000))
    }

    @Test
    fun `더한 만큼만 순칼로리가 바뀐다`() {
        val same = NetPreview.apply(detail, 70f, NetPreview.Extra(mets = 4.3))
        assertEquals(detail.totals.net, same.net)
        val more = NetPreview.apply(detail, 70f, NetPreview.Extra(steps = 5000, mets = 3.5, minutes = 30, foodKcal = 500))
        assertEquals(detail.totals.net - 140 - 129 + 500, more.net)
        val items = previewItems(detail, 500, more)
        assertEquals(375, items.first { it.kind == ScaleKind.STEPS }.kcal)
        assertEquals(258, items.first { it.kind == ScaleKind.WORKOUT }.kcal)
        assertEquals(more.net, NetScaleStory(items).end().net)
    }

    private fun day(date: String, vararg items: AnalysisItem) =
        DailyRecordModel(date = date, analysisDetail = AnalysisDetail(exercises = items.toList()))

    @Test
    fun `했던 운동은 시간을 떼고 묶어 자주 한 순서로 최근 강도를 쓴다`() {
        val past = NetPreview.pastSports(
            listOf(
                day("2026-12-01", AnalysisItem("킥복싱 1시간", 700, mets = 7.5f)),
                day("2026-12-03", AnalysisItem("헬스 40분", 200, mets = 5f), AnalysisItem("걸음 6,199보", 222)),
                day("2026-12-05", AnalysisItem("킥복싱 50분", 680, mets = 10.3f), AnalysisItem("걷기 1시간", 300, mets = 4.3f)),
                DailyRecordModel(date = "2026-12-06")
            )
        )
        assertEquals(listOf(NetPreview.Sport("킥복싱", 10.3), NetPreview.Sport("헬스", 5.0)), past)
    }

    @Test
    fun `이미 한 운동과 겹치는 기본 종목은 다시 넣지 않는다`() {
        val choices = NetPreview.sportChoices(
            listOf(NetPreview.Sport("킥복싱", 10.3)),
            listOf(NetPreview.Sport("걷기", 4.3), NetPreview.Sport("복싱", 7.8))
        )
        assertEquals(listOf("킥복싱", "걷기"), choices.map { it.name })
        assertEquals(listOf("걷기"), NetPreview.sportChoices(emptyList(), listOf(NetPreview.Sport("걷기", 4.3))).map { it.name })
    }

    @Test
    fun `AI 답에서 정해진 꼴의 숫자만 읽고 상식 밖이면 버린다`() {
        assertEquals(5.8, PreviewLookup.parseMets("METS=5.8")!!, 0.0001)
        assertEquals(8.0, PreviewLookup.parseMets("**METs: 8**")!!, 0.0001)
        assertNull(PreviewLookup.parseMets("클라이밍은 보통 8 정도예요"))
        assertNull(PreviewLookup.parseMets("METS=0"))
        assertNull(PreviewLookup.parseMets("METS=300"))
        assertEquals(1250, PreviewLookup.parseKcal("KCAL=1,250"))
        assertNull(PreviewLookup.parseKcal("KCAL=0"))
        assertNull(PreviewLookup.parseKcal("KCAL=99999"))
    }

    @Test
    fun `적은 글에서 시간과 이름을 가른다`() {
        assertEquals(90, PreviewLookup.minutesOf("클라이밍 1시간 30분"))
        assertEquals(0, PreviewLookup.minutesOf("클라이밍"))
        assertEquals("클라이밍", NetPreview.sportName("클라이밍 1시간 30분"))
        assertEquals("실내 클라이밍", PreviewLookup.sameFood(listOf(PreviewFood("실내 클라이밍", 1)), "실내클라이밍")?.name)
    }

    @Test
    fun `질문은 서버 길이 상한을 넘지 않는다`() {
        val long = "가".repeat(200)
        assertTrue(PreviewLookup.sportQuestion(long).length < 500)
        assertTrue(PreviewLookup.foodQuestion(long).length < 500)
    }

    @Test
    fun `일주일 예상은 7일치를 7700으로 나눈다`() {
        assertEquals(-7700, NetPreview.weekNet(-1100))
        assertEquals("-1.0", weekKgText(-1100))
        assertEquals("0.0", weekKgText(-10))
    }

    /** 똑바로 선 저울에서 아래부터 아침·점심, 오른쪽은 기초대사·운동 */
    @Test
    fun `누른 자리의 블록을 찾는다`() {
        val items = listOf(
            ScaleItem(ScaleKind.BREAKFAST, 30), ScaleItem(ScaleKind.LUNCH, 1470),
            ScaleItem(ScaleKind.BMR, 1200), ScaleItem(ScaleKind.WORKOUT, 300)
        )
        val frame = NetScaleStory(items).end()
        assertEquals(0f, frame.angle, 0.0001f)
        // 저울대는 y=190, 1500kcal이 92 높이다
        assertEquals(ScaleKind.LUNCH, NetScaleArt.hit(86f, 130f, frame))
        assertEquals("얇은 블록도 눌린다", ScaleKind.BREAKFAST, NetScaleArt.hit(86f, 184f, frame))
        assertEquals(ScaleKind.BMR, NetScaleArt.hit(258f, 150f, frame))
        assertEquals(ScaleKind.WORKOUT, NetScaleArt.hit(258f, 100f, frame))
        assertEquals("두 더미 사이", null, NetScaleArt.hit(172f, 150f, frame))
        assertEquals("더미 위 빈 곳", null, NetScaleArt.hit(86f, 40f, frame))
    }

    /** 몇백 걸음은 10kcal 남짓이다. 줄로만 그려져 걸음이 빠진 것처럼 보였다 */
    @Test
    fun `아주 작은 걸음도 제 자리를 차지한다`() {
        val items = listOf(
            ScaleItem(ScaleKind.LUNCH, 1610), ScaleItem(ScaleKind.BMR, 1600), ScaleItem(ScaleKind.STEPS, 10)
        )
        val frame = NetScaleStory(items).end()
        assertEquals(0f, frame.angle, 0.0001f)
        // 기초대사 꼭대기는 y=80.4. 걸음은 그 위 13만큼이다
        assertEquals(ScaleKind.STEPS, NetScaleArt.hit(258f, 74f, frame))
        assertEquals(ScaleKind.BMR, NetScaleArt.hit(258f, 100f, frame))
    }

    @Test
    fun `저울이 기울어도 블록을 따라간다`() {
        val frame = NetScaleStory(listOf(ScaleItem(ScaleKind.LUNCH, 200), ScaleItem(ScaleKind.BMR, 1600))).end()
        assertTrue(frame.angle > 10f)
        // 왼쪽이 들려 올라가 똑바로 섰을 때보다 13쯤 위에 있다
        assertEquals(ScaleKind.LUNCH, NetScaleArt.hit(88f, 166f, frame))
        assertEquals(null, NetScaleArt.hit(88f, 196f, frame))
    }
}
