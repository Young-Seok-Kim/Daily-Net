package com.youngs.dailynet.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.data.local.entity.dao.GoalDao
import com.youngs.dailynet.ui.MainActivity
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 날짜별 목표 알림.
 *
 * 알람은 늘 **가장 가까운 하나만** 걸어 둔다. 울리면 그 시각의 목표를 알리고 다음 것을 건다.
 * 목표가 바뀔 때마다(MainViewModel이 Room을 관찰) 다시 계산하므로 목록과 알람이 어긋나지 않는다.
 *
 * DailyReminder처럼 WorkManager를 쓰지 않는 이유: 밤새 둔 폰은 절전 상태라 아침 8시 작업이
 * 한참 밀릴 수 있다. setAndAllowWhileIdle은 절전 중에도 울리고 정확한 알람 권한도 필요 없다 (몇 분 늦을 수는 있다).
 */
object GoalReminder {

    private const val CHANNEL_ID = "goal_reminder"
    private const val NOTIFICATION_ID = 1002
    private const val REQUEST_ALARM = 2001
    private const val REQUEST_OPEN = 2002
    private const val KEY_PENDING = "goal_reminder_pending"
    private const val KEY_HANDLED = "goal_reminder_handled"
    const val EXTRA_AT = "at"

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(Constants.KEY_GOAL_REMINDER_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean, goals: List<GoalEntity>) {
        prefs(context).edit().putBoolean(Constants.KEY_GOAL_REMINDER_ENABLED, enabled).apply()
        reschedule(context, goals)
    }

    /** 다음 알림을 건다. 껐거나 걸 게 없으면 걸려 있던 것을 지운다 */
    @Synchronized
    fun reschedule(context: Context, goals: List<GoalEntity>) = schedule(
        context, reminderToSchedule(goals, LocalDateTime.now(), time(context, KEY_PENDING), time(context, KEY_HANDLED))
    )

    /** [at] 알람이 울렸을 때. 알리고, 늦게 울린 사이 지나간 것도 놓치지 않게 [at] 다음 것부터 건다 */
    @Synchronized
    fun onAlarm(context: Context, goals: List<GoalEntity>, at: LocalDateTime) {
        if (time(context, KEY_HANDLED) != at && isEnabled(context)) notify(context, goalsDueAt(goals, at))
        prefs(context).edit().putString(KEY_HANDLED, at.toString()).apply()
        schedule(context, nextGoalReminder(goals, at))
    }

    private fun time(context: Context, key: String): LocalDateTime? =
        prefs(context).getString(key, null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    private fun schedule(context: Context, next: LocalDateTime?) {
        val at = next?.takeIf { isEnabled(context) }
        if (at == null) {
            cancel(context)
            return
        }
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarmManager(context).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, millis, alarmIntent(context, at.toString())
        )
        prefs(context).edit().putString(KEY_PENDING, at.toString()).apply()
    }

    fun cancel(context: Context) {
        alarmManager(context).cancel(alarmIntent(context, ""))
        prefs(context).edit().remove(KEY_PENDING).apply()
    }

    private fun notify(context: Context, goals: List<GoalEntity>) {
        val manager = NotificationManagerCompat.from(context)
        if (goals.isEmpty() || !manager.areNotificationsEnabled()) return

        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.goal_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )

        // 누르면 오늘 정산 화면. 맨 위에 오늘 목표가 있어 바로 달성을 누를 수 있다
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ROUTE, MainActivity.ROUTE_INPUT)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val text = goals.joinToString("\n") { it.text }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.goal_notification_title))
            .setContentText(goals.joinToString(" · ") { it.text })
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, REQUEST_OPEN, open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()
        try {
            // 시각이 다른 목표끼리 서로 지우지 않게 시각으로 구분한다
            manager.notify("goal_${goals.first().remindMinutes}", NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            CrashReporter.report("goalNotify", e)
        }
    }

    private fun alarmIntent(context: Context, at: String): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_ALARM,
        Intent(context, GoalReminderReceiver::class.java).putExtra(EXTRA_AT, at),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun alarmManager(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun prefs(context: Context) =
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
}

/** 알람이 울렸을 때, 그리고 알람이 지워지는 순간(재부팅·앱 업데이트·시각 변경) 뒤에 불린다 */
class GoalReminderReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun goalDao(): GoalDao
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val goals = EntryPointAccessors.fromApplication(app, Deps::class.java).goalDao().getAll()
                val at = intent.getStringExtra(GoalReminder.EXTRA_AT)
                    ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
                // 하루 넘게 밀린 알람은 알리지 않는다. 어제 목표를 오늘 알려봐야 할 수 있는 게 없다
                if (at != null && at.toLocalDate() == LocalDate.now()) {
                    GoalReminder.onAlarm(app, goals, at)
                } else {
                    GoalReminder.reschedule(app, goals)
                }
            } catch (e: Exception) {
                CrashReporter.report("goalReminder", e)
            } finally {
                pending.finish()
            }
        }
    }
}
