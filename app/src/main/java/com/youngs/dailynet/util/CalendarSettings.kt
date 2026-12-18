package com.youngs.dailynet.util

/** 계정에 저장하는 구글 캘린더 연동 설정. 값의 뜻은 GoogleCalendarSync의 같은 이름 상수를 본다. */
data class CalendarSettings(
    val enabled: Boolean,
    val titleMode: String,
    /** 사용자가 정한 고정 제목. 정한 적이 없으면 빈 문자열 */
    val fixedTitle: String,
    val passMode: String
) {
    fun toMap(): Map<String, Any> = mapOf(
        FIELD_ENABLED to enabled,
        FIELD_TITLE_MODE to titleMode,
        FIELD_FIXED_TITLE to fixedTitle,
        FIELD_PASS_MODE to passMode
    )

    companion object {
        const val FIELD_ENABLED = "enabled"
        const val FIELD_TITLE_MODE = "titleMode"
        const val FIELD_FIXED_TITLE = "fixedTitle"
        const val FIELD_PASS_MODE = "passMode"

        /**
         * 로그인한 뒤 이 기기가 쓸 설정.
         *
         * 이미 연동을 켜 둔 기기는 그대로 둔다. 이 기능이 생기기 전부터 쓰던 기기가 업데이트됐을 때,
         * 다른 기기에서 올린 값 때문에 연동이 꺼지면 안 된다.
         */
        fun resolve(cloud: Map<String, Any?>?, local: CalendarSettings): CalendarSettings {
            if (local.enabled || cloud == null) return local
            return CalendarSettings(
                enabled = cloud[FIELD_ENABLED] as? Boolean ?: false,
                titleMode = cloud[FIELD_TITLE_MODE] as? String ?: local.titleMode,
                fixedTitle = cloud[FIELD_FIXED_TITLE] as? String ?: local.fixedTitle,
                passMode = cloud[FIELD_PASS_MODE] as? String ?: local.passMode
            )
        }
    }
}