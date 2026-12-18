package com.youngs.dailynet.util

object Constants {
    const val BASE_URL = "https://analyzediet-muvblvcmkq-du.a.run.app/"

    /**
     * 음식 사진에서 메뉴를 읽어오는 함수 주소.
     *
     * Cloud Functions는 함수마다 URL이 달라 baseUrl로 묶을 수 없다.
     * analyzeDiet은 예전에 배포돼 run.app 형태지만 이 함수는 cloudfunctions.net 형태다.
     * 형태를 짐작하지 말고 `firebase deploy` 출력의 Function URL을 그대로 옮겨야 한다.
     */
    const val EXTRACT_MEAL_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/extractMeal"

    /** 인바디 결과지 사진에서 숫자를 읽는 함수 주소. extractMeal과 같은 형태(2세대 함수)다. */
    const val EXTRACT_INBODY_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/extractInbody"

    /** 인바디 값을 해석해 주는 함수 주소 */
    const val ANALYZE_INBODY_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/analyzeInbody"

    /** 주·월·연 정산의 식단·운동을 평가해 주는 함수 주소 */
    const val EVALUATE_PERIOD_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/evaluatePeriod"

    /** 구매 토큰을 검증받는 함수 주소. 구독 여부는 서버가 Play에 물어봐서 정한다. */
    const val VERIFY_SUBSCRIPTION_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/verifySubscription"

    /** 회원탈퇴. 서버가 users/{uid} 트리와 Auth 계정을 통째로 지운다 */
    const val WITHDRAW_ACCOUNT_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/withdrawAccount"

    /**
     * 전역 AI 질문(askAiCoach). 조회 화면 우하단 AI 버튼의 시트가 부른다.
     * 다른 2세대 함수와 같은 형태다. 배포 뒤 `firebase deploy` 출력의 Function URL을 그대로 옮길 것.
     */
    const val ASK_AI_COACH_URL =
        "https://asia-northeast3-daily-net-95d28.cloudfunctions.net/askAiCoach"

    /** 연결 수립 타임아웃 */
    const val CONNECT_TIMEOUT_MS = 15000L

    /**
     * 응답 대기 타임아웃.
     * 분석 Cloud Function은 timeoutSeconds=120 이고 내부적으로 최대 3회 재시도하므로,
     * 30초로 끊으면 정상 분석도 실패로 떨어진다. 서버 한도에 맞춘다.
     */
    const val REQUEST_TIMEOUT_MS = 120000L

    /**
     * Remote Config 응답 대기 한도.
     * 이걸 넘기면 업데이트 검사를 포기하고 앱을 그대로 연다.
     * (지하철처럼 느린 회선에서 앱 진입이 막히면 안 되므로 짧게 잡는다)
     */
    const val REMOTE_CONFIG_TIMEOUT_MS = 4000L

    /**
     * Remote Config 캐시 유효 시간.
     * SDK 기본값은 12시간이라 콘솔에서 값을 바꿔도 반영이 너무 늦다.
     * 긴급 차단이 필요한 용도라 1시간으로 줄인다.
     */
    const val REMOTE_CONFIG_FETCH_INTERVAL_SEC = 3600L

    // Remote Config 파라미터 키 (Firebase 콘솔의 이름과 동일해야 한다)
    const val RC_MIN_VERSION_CODE = "min_version_code"
    const val RC_RECOMMEND_VERSION_CODE = "recommend_version_code"
    const val RC_FORCE_UPDATE_MESSAGE = "force_update_message"
    const val RC_RECOMMEND_UPDATE_MESSAGE = "recommend_update_message"

    // SharedPreferences
    const val PREFS_NAME = "user_prefs"
    const val KEY_TREND_EXPANDED = "trend_expanded"

    /** 권장 업데이트 안내를 마지막으로 보여준 날짜(yyyy-MM-dd). 하루 한 번만 띄우기 위해 쓴다. */
    const val KEY_UPDATE_NOTICE_DATE = "update_notice_date"

    /** 정산 리마인더 알림 사용 여부 */
    const val KEY_REMINDER_ENABLED = "reminder_enabled"

    /** 날짜별 목표 알림 사용 여부. 기본은 켬 — 목표를 적었다는 건 알려 달라는 뜻이다 */
    const val KEY_GOAL_REMINDER_ENABLED = "goal_reminder_enabled"

    /** 계정에 저장된 알림 설정을 이 설치에서 맞췄는지. 값은 "계정:설치 시각" (NotificationSettings.marker) */
    const val KEY_NOTIFICATION_SETTINGS_SYNCED = "notification_settings_synced"

    /** 마지막으로 정산을 끝낸 날짜(yyyy-MM-dd). 그날은 리마인더를 띄우지 않는다. */
    const val KEY_LAST_RECORDED_DATE = "last_recorded_date"

    /** 손목닥터9988을 마지막으로 띄운 날짜(yyyy-MM-dd). 하루 한 번만 띄우기 위해 쓴다. */
    const val KEY_WRIST_DOCTOR_LAUNCH_DATE = "wrist_doctor_launch_date"

    /**
     * 과거 분석 결과로 즐겨찾기를 한 번 채웠는지. 두 번 돌면 횟수가 두 배로 센다.
     * 로컬 데이터를 지울 때(로그아웃·탈퇴) 함께 지워서 다음 동기화 뒤에 다시 채운다.
     */
    const val KEY_FAVORITES_BACKFILLED = "favorites_backfilled"

    /**
     * Firestore에 둔 즐겨찾기 고정·숨김·직접 추가를 이 기기에 한 번 내려받았는지.
     * 로컬 데이터를 지울 때 함께 지워서 다음 로그인 뒤 다시 받는다.
     */
    const val KEY_FAVORITES_PULLED = "favorites_pulled"

    // ── 정산 목록 구분선 표시 ──────────────────────────────────────
    // 주·월·연 구분선(요약 패널·AI 평가가 달린 줄)을 목록에 보일지. 기본은 전부 켬.
    // 연 구분선은 연도 첫 기록 위에 항상 나오므로, 번거로우면 여기서 끈다.
    const val KEY_SHOW_WEEK_DIVIDER = "show_week_divider"
    const val KEY_SHOW_MONTH_DIVIDER = "show_month_divider"
    const val KEY_SHOW_YEAR_DIVIDER = "show_year_divider"

    // ── 표시 기간 ──────────────────────────────────────────────────
    // 켜면 목록·그래프·요약이 시작일~종료일(비우면 오늘)의 기록만 본다. 다이어트를 다시 시작한 날부터 보는 용도.
    const val KEY_RANGE_ENABLED = "range_enabled"
    const val KEY_RANGE_START = "range_start"
    const val KEY_RANGE_END = "range_end"

    // ── 구글 캘린더 연동 ──────────────────────────────────────────
    /** 운동을 구글 캘린더에 넣을지 */
    const val KEY_CALENDAR_SYNC_ENABLED = "calendar_sync_enabled"

    /** 계정에 저장된 캘린더 설정을 이 설치에서 맞췄는지. 값은 "계정:설치 시각". 로그아웃하면 지운다 */
    const val KEY_CALENDAR_SETTINGS_SYNCED = "calendar_settings_synced"

    /** 일정 제목 방식. "content"면 운동 내용이 제목, "fixed"면 고정 제목 + 내용은 메모 */
    const val KEY_CALENDAR_TITLE_MODE = "calendar_title_mode"

    /** 제목 방식이 fixed일 때 쓸 제목. 비어 있으면 기본값(운동) */
    const val KEY_CALENDAR_FIXED_TITLE = "calendar_fixed_title"

    /** 이용권을 캘린더에 넣는 방식. "edges"면 시작일·종료일만, "span"이면 기간 전체 띠 */
    const val KEY_CALENDAR_PASS_MODE = "calendar_pass_mode"

    /**
     * 앱이 만든 보조 캘린더의 ID. 매번 목록을 뒤지지 않으려고 기억해 둔다.
     * 사용자가 캘린더를 지워 404가 나면 비우고 다시 만든다.
     */
    /**
     * b61부터는 이 이름 뒤에 "_<계정 이메일>"을 붙여 계정별로 저장한다 (GoogleCalendarSync.calendarIdKey).
     * 로그아웃·탈퇴 때 지우지 않고 남겨서 같은 계정이 다시 들어오면 기존 캘린더를 이어 쓴다.
     * 접미사 없는 옛 칸은 처음 읽을 때 계정별 칸으로 옮긴다.
     */
    const val KEY_CALENDAR_ID = "calendar_id"
}
