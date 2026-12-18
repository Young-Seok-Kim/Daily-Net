package com.youngs.dailynet.util

/** 계정에 저장하는 알림 스위치. 목표별 알림 시각은 목표(goals)에 이미 들어 있다. */
data class NotificationSettings(
    val dailyReminder: Boolean = false,
    val goalReminder: Boolean = true
) {
    companion object {
        const val FIELD_DAILY = "dailyReminder"
        const val FIELD_GOAL = "goalReminder"

        /** 이 설치에서 어느 계정의 설정을 맞췄는지 남기는 표시 */
        fun marker(uid: String, installedAt: Long): String = "$uid:$installedAt"

        /**
         * 로그인한 뒤 이 기기가 쓸 설정.
         *
         * 설치마다 계정당 한 번만 맞춘다([marker]가 같으면 null). 그 뒤로는 기기에서 바꾼 값이 기준이다.
         * 표시에 설치 시각을 넣는 이유는, 자동 백업이 옛 표시를 새 설치로 되살려도 다시 받게 하기 위해서다.
         *
         * @param cloud 계정에 저장된 값. 저장된 적이 없으면 null이나 빈 맵
         */
        fun resolve(
            savedMarker: String,
            uid: String,
            installedAt: Long,
            cloud: Map<String, Any?>?,
            local: NotificationSettings
        ): NotificationSettings? {
            if (savedMarker == marker(uid, installedAt)) return null
            // 이 기기를 쓰던 다른 계정의 설정은 물려받지 않는다
            val otherAccount = savedMarker.isNotEmpty() && savedMarker.substringBeforeLast(':') != uid
            val base = if (otherAccount) NotificationSettings() else local
            return NotificationSettings(
                dailyReminder = cloud?.get(FIELD_DAILY) as? Boolean ?: base.dailyReminder,
                goalReminder = cloud?.get(FIELD_GOAL) as? Boolean ?: base.goalReminder
            )
        }
    }
}