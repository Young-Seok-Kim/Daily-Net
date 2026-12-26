package com.youngs.dailynet.data.model

import com.google.gson.annotations.SerializedName

/**
 * 전역 AI 질문(askAiCoach)의 요청·응답.
 *
 * 앱의 조회 화면 우하단 AI 버튼이 띄우는 시트가 쓴다. 화면 데이터를 앱이 요약해 보내고
 * 서버는 그 값을 근거로 **글 답변**만 만든다 (functions/askAiCoach.js).
 *
 * 세션 안에서만 이어지는 대화라 서버에 저장하지 않는다. 지난 대화는 앱이 [history]로 다시 보낸다.
 */
data class AiAskRequest(
    /** 답변을 받을 언어 (BCP-47). 서버는 앞부분만 본다 */
    val language: String,
    /**
     * 기기의 IANA 시간대("Asia/Seoul"). 서버가 "지금"과 "어제"를 이 시간대로 푼다.
     * 기록 날짜를 기기 시간대로 매기므로 같은 기준이어야 저장된 날짜와 맞는다. 시각 자체는 서버가 잰다
     */
    val timeZone: String,
    /** 지금 보고 있는 화면의 종류. [AiScreenTypes]의 값 */
    val screenType: String,
    /** 뱃지에 그대로 보이는 화면 이름 ("11월 월간 정산") */
    val screenTitle: String,
    /** 화면이 보여주는 값의 요약. 서버는 이 값을 다시 계산하지 않고 인용만 한다 */
    val contextData: String,
    /**
     * 화면과 무관하게 항상 붙는 최근 30일의 하루 줄(AiAskContext.recentDays). "어제·2주 전" 질문을 서버가
     * 저장소를 읽지 않고 한 번에 답하게 한다. 창 안에 기록이 없으면 null → 필드를 빼고 보낸다
     */
    val recentData: String? = null,
    /**
     * 최근 30일 이전의 모든 날을 "날짜 순칼로리 체중 운동" 한 줄로 압축한 것(AiAskContext.olderDays). 전 기간을 훑는
     * 질문("가장 심했던 날")을 한 번에 답하게 한다. 창 이전 기록이 없으면 null
     */
    val olderData: String? = null,
    /** 프로필(키·성별·나이·시작 체중)·최근 인바디·운동 목표·운동 이용권(AiAskContext.profile). 없으면 null */
    val profileData: String? = null,
    /** 설정 > AI 분석 참고 정보(목표·활동량·메모). 비어 있으면 null → 필드를 빼고 보낸다 */
    val aiContext: AiContext? = null,
    val question: String,
    /** 이전 왕복. 최근 것부터 서버가 6개까지만 쓴다 */
    val history: List<AiAskTurn> = emptyList()
)

/** 대화 한 줄. role은 "user" 또는 "assistant"만 쓴다 */
data class AiAskTurn(
    val role: String,
    val text: String
)

data class AiAskResponse(
    @SerializedName("answer")
    val answer: String = "",
    /**
     * 무료 사용자의 남은 질문 횟수. 무료/구독 구분이 없을 때(전면 무료 개방·구독자)는 null이라
     * 앱이 횟수 줄을 그리지 않는다.
     */
    @SerializedName("remainingFreeCount")
    val remainingFreeCount: Int? = null,
    /** 오늘 상한. 남은 횟수를 "2/3회"처럼 보여줄 때 쓴다 */
    @SerializedName("limit")
    val limit: Int? = null,
    /**
     * 답에 필요한 값이 있는 다른 화면. [AiScreenTypes] 값이며, 서버가 지금 화면과 같거나 모르는 값은
     * 이미 걸렀다. 앱은 말풍선 아래에 그 화면으로 가는 버튼을 그린다 (util/AiNavigation).
     */
    @SerializedName("navigateTo")
    val navigateTo: String? = null,
    /** [navigateTo]에 붙는 날짜 인자. 정산 상세는 yyyy-MM-dd, 월간 정산은 yyyy-MM. 없으면 null */
    @SerializedName("navigateArg")
    val navigateArg: String? = null
)

/** 화면에서 오가는 말 한 줄. 오류도 같은 목록에 담아 말풍선으로 보여준다 */
data class AiAskMessage(
    val text: String,
    val fromUser: Boolean,
    /** 답을 받지 못한 줄. 오류 색으로 그리고 "다시 시도"를 붙인다 */
    val error: Boolean = false,
    /** AI가 가 보라고 한 화면. 있으면 말풍선 아래에 이동 버튼을 붙인다 */
    val navigateTo: String? = null,
    val navigateArg: String? = null
)

/**
 * 오늘 남은 질문 횟수. 서버가 숫자를 준 경우(무료/구독 구분이 있을 때)에만 존재한다.
 * 전면 무료 개방 중에는 서버가 null을 주므로 이 값이 없고, 시트는 횟수 줄을 그리지 않는다.
 */
data class AiAskQuota(val remaining: Int, val limit: Int)

/**
 * AI가 인식하는 화면의 종류. 서버(functions/askAiCoach.js의 SCREEN_TYPES)와 값이 같아야 한다.
 * 여기 없는 화면에는 AI 버튼을 두지 않는다 — 로그인·설정·입력·카메라처럼 물을 데이터가 없는 화면이다.
 */
object AiScreenTypes {
    /** 일일 기록 목록 (홈) */
    const val DAILY_LIST = "daily_list"

    /** 하루 정산 상세 */
    const val DAILY_RECORD = "daily_record"

    /** 월간 정산 */
    const val MONTH_REPORT = "month_report"

    /** 주·연 정산 상세 */
    const val PERIOD_REPORT = "period_report"

    /** 인바디 측정 이력 */
    const val INBODY_LIST = "inbody_list"

    /** 인바디 추이 그래프 */
    const val INBODY_TREND = "inbody_trend"

    /** 체중 추이 그래프 */
    const val WEIGHT_TREND = "weight_trend"

    /** 질문 길이 상한. 서버 MAX_QUESTION_CHARS와 같아야 한다 */
    const val MAX_QUESTION = 500

    /**
     * 질문마다 history로 다시 보내는 지난 말풍선 수(질문·답 3쌍). 서버 MAX_HISTORY_TURNS와 같아야 한다.
     * 시트는 이 범위 밖의 말풍선을 흐리게 그려 AI가 어디까지 기억하는지 보여 준다.
     */
    const val HISTORY_MESSAGES = 6
}
