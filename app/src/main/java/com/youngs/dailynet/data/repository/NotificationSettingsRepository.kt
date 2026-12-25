package com.youngs.dailynet.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.youngs.dailynet.data.local.entity.dao.GoalDao
import com.youngs.dailynet.util.Constants
import com.youngs.dailynet.util.CrashReporter
import com.youngs.dailynet.util.DailyReminder
import com.youngs.dailynet.util.GoalReminder
import com.youngs.dailynet.util.NotificationSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 알림 스위치를 `users/{uid}/preferences/notifications`에도 둔다. 앱을 지웠다 깔거나 폰을 바꿔도 돌아온다.
 *
 * 평소에는 기기 값(SharedPreferences)을 쓰고, 계정 값은 설치 후 처음 로그인했을 때 한 번만 받는다.
 * 알림 권한은 안드로이드가 앱과 함께 지우므로 여기서 되살릴 수 없다. 화면이 다시 물어야 한다.
 */
@Singleton
class NotificationSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val goalDao: GoalDao
) {
    private val prefs
        get() = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    private fun document(uid: String) =
        firestore.collection("users").document(uid).collection("preferences").document("notifications")

    private fun local() = NotificationSettings(
        dailyReminder = DailyReminder.isEnabled(context),
        goalReminder = GoalReminder.isEnabled(context)
    )

    suspend fun setDailyReminder(enabled: Boolean) {
        DailyReminder.setEnabled(context, enabled)
        upload(mapOf(NotificationSettings.FIELD_DAILY to enabled))
    }

    suspend fun setGoalReminder(enabled: Boolean) {
        GoalReminder.setEnabled(context, enabled, goalDao.getAll())
        upload(mapOf(NotificationSettings.FIELD_GOAL to enabled))
    }

    /** 바꾼 스위치만 올린다. 아직 계정 값을 받기 전이어도 다른 스위치를 덮지 않는다. 서버는 기다리지 않는다 */
    private fun upload(fields: Map<String, Boolean>) {
        val uid = auth.currentUser?.uid ?: return
        document(uid).set(fields, SetOptions.merge())
            .addOnFailureListener { CrashReporter.report("saveNotificationSettings", it) }
    }

    /**
     * 설치 후 처음 로그인했으면 계정의 설정을 적용한다. 계정에 없으면 지금 값을 올려 둔다.
     * @return 이번에 맞춘 설정. 이미 맞췄거나 서버에 닿지 못했으면 null
     */
    suspend fun restoreOnce(): NotificationSettings? {
        val uid = auth.currentUser?.uid ?: return null
        val installedAt = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        val marker = NotificationSettings.marker(uid, installedAt)
        val savedMarker = prefs.getString(Constants.KEY_NOTIFICATION_SETTINGS_SYNCED, "").orEmpty()
        if (savedMarker == marker) return null

        return try {
            val before = local()
            val snapshot = document(uid).get().await()
            // 오프라인 캐시는 비어 있을 수 있다. 서버에서 받은 것만 믿고 다음에 다시 시도한다
            if (snapshot.metadata.isFromCache) return null
            // 기다리는 사이 사용자가 스위치를 바꿨거나 계정이 바뀌었으면 이번엔 건드리지 않는다
            if (local() != before || auth.currentUser?.uid != uid) return null

            val settings = NotificationSettings.resolve(savedMarker, uid, installedAt, snapshot.data, before)
                ?: return null
            DailyReminder.setEnabled(context, settings.dailyReminder)
            GoalReminder.setEnabled(context, settings.goalReminder, goalDao.getAll())
            prefs.edit().putString(Constants.KEY_NOTIFICATION_SETTINGS_SYNCED, marker).apply()
            // 기본값은 올리지 않는다. 아직 업데이트 안 된 다른 기기에서 바꿔 둔 값을 덮지 않기 위해서다
            val default = NotificationSettings()
            val changed = buildMap {
                if (settings.dailyReminder != default.dailyReminder) {
                    put(NotificationSettings.FIELD_DAILY, settings.dailyReminder)
                }
                if (settings.goalReminder != default.goalReminder) {
                    put(NotificationSettings.FIELD_GOAL, settings.goalReminder)
                }
            }
            if (changed.isNotEmpty()) upload(changed)
            settings
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CrashReporter.report("restoreNotificationSettings", e)
            null
        }
    }

    /** 알림을 켜 둔 사용자인지. 목표 알림은 기본이 켬이라 알릴 목표가 있을 때만 센다 */
    suspend fun wantsNotifications(settings: NotificationSettings): Boolean =
        settings.dailyReminder || (settings.goalReminder && goalDao.getAll().any { it.remind })
}