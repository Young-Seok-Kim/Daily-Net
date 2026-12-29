package com.youngs.dailynet.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import com.youngs.dailynet.R
import com.youngs.dailynet.data.calendar.GoogleCalendarSync
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.data.repository.DailyRecordRepository
import com.youngs.dailynet.data.repository.ExercisePassRepository
import com.youngs.dailynet.util.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 구글 캘린더 연동. [MainViewModel]에서 떼어낸 묶음이다. */
class CalendarActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val calendarSync: GoogleCalendarSync,
    private val repository: DailyRecordRepository,
    private val passRepository: ExercisePassRepository,
    private val dailyRecordDao: DailyRecordDao,
    private val showToast: (String) -> Unit
) {

    /** 기기 언어에 맞는 문구로 토스트를 띄운다. */
    private fun toast(@StringRes resId: Int, vararg args: Any) {
        showToast(context.getString(resId, *args))
    }

    // ── 구글 캘린더 연동 ──────────────────────────────────────────

    fun isCalendarSyncEnabled(): Boolean = calendarSync.isEnabled()
    fun calendarTitleMode(): String = calendarSync.titleMode()
    fun calendarFixedTitle(): String = calendarSync.fixedTitle()
    fun setCalendarTitleMode(mode: String) = calendarSync.setTitleMode(mode)
    fun setCalendarFixedTitle(title: String) = calendarSync.setFixedTitle(title)
    fun calendarPassMode(): String = calendarSync.passMode()

    /** 이용권 표시 방식을 바꾸고, 이미 승인된 계정이면 캘린더의 이용권 일정을 바로 새 방식으로 다시 만든다 */
    fun setCalendarPassMode(mode: String) {
        calendarSync.setPassMode(mode)
        if (!calendarSync.isEnabled()) return
        scope.launch {
            try {
                val access = calendarSync.requestAccess()
                if (access is GoogleCalendarSync.Access.Granted) {
                    calendarSync.syncAllPasses(access.token, passRepository.getAll())
                }
                // 동의가 필요한 상태면 다음 "지금 동기화" 때 따라온다
            } catch (e: Exception) {
                CrashReporter.report("setCalendarPassMode", e)
            }
        }
    }
    fun disableCalendarSync() = calendarSync.setEnabled(false)

    /** 정산 저장 뒤 캘린더에 반영. 실패는 [GoogleCalendarSync.mirror] 안에서 삼키므로 정산 흐름을 막지 않는다. */
    fun mirrorToCalendar(record: DailyRecordModel) {
        if (!calendarSync.isEnabled()) return
        scope.launch { calendarSync.mirror(record) }
    }

    /**
     * 설정에서 토글을 켤 때. 이미 승인된 계정이면 바로 켜고 보조 캘린더를 만든다.
     * 동의 화면이 필요하면 [onNeedsConsent]로 PendingIntent를 넘기고, 화면이 닫힌 뒤
     * [finishCalendarConsent]가 이어받는다.
     */
    fun connectCalendar(
        onNeedsConsent: (android.app.PendingIntent) -> Unit,
        onDone: (Boolean) -> Unit
    ) {
        scope.launch {
            when (val access = calendarSync.requestAccess()) {
                is GoogleCalendarSync.Access.Granted -> onDone(enableCalendar(access.token, onNeedsConsent))
                is GoogleCalendarSync.Access.NeedsConsent -> onNeedsConsent(access.pendingIntent)
                is GoogleCalendarSync.Access.Failed -> {
                    toast(R.string.calendar_connect_failed, access.error.message.orEmpty())
                    onDone(false)
                }
            }
        }
    }

    /** 동의 화면이 닫힌 뒤. 취소했으면 조용히 꺼진 채로 둔다. */
    fun finishCalendarConsent(data: android.content.Intent?, onDone: (Boolean) -> Unit) {
        scope.launch {
            when (val access = calendarSync.accessFromConsent(data)) {
                // 방금 동의했으니 또 동의가 필요할 일은 없다. 그래도 요구하면 그냥 꺼진 채로 둔다.
                is GoogleCalendarSync.Access.Granted -> onDone(enableCalendar(access.token, onNeedsConsent = {}))
                else -> onDone(false)
            }
        }
    }

    /**
     * 캘린더를 준비하고 실제로 읽어 본 뒤에야 켠다.
     * 캐시된 토큰이 죽어 있으면 [onNeedsConsent]로 동의 화면을 띄우고, 이번엔 켜지 않는다.
     */
    private suspend fun enableCalendar(
        token: String,
        onNeedsConsent: (android.app.PendingIntent) -> Unit
    ): Boolean {
        return try {
            calendarSync.verifyCalendar(token)
            calendarSync.setEnabled(true)
            toast(R.string.calendar_connected)
            true
        } catch (e: GoogleCalendarSync.ConsentRequiredException) {
            onNeedsConsent(e.pendingIntent)
            false
        } catch (e: Exception) {
            val body = (e as? retrofit2.HttpException)?.response()?.errorBody()?.string()
            Log.w("GoogleCalendarSync", "enableCalendar failed: ${e.message} ${body.orEmpty()}", e)
            toast(R.string.calendar_connect_failed, e.message.orEmpty())
            false
        }
    }

    /**
     * 지금까지 기록한 운동 중 캘린더에 없는 날짜를 전부 넣는다. 결과는 토스트로 알린다.
     * 로컬에 없는 과거 기록도 포함하려고 먼저 Firestore 전체를 받아 둔다.
     */
    fun syncCalendarNow(
        onNeedsConsent: (android.app.PendingIntent) -> Unit,
        onDone: () -> Unit
    ) {
        scope.launch {
            try {
                when (val access = calendarSync.requestAccess()) {
                    is GoogleCalendarSync.Access.Granted -> {
                        repository.fetchAllFromFirebase()
                        val result = calendarSync.syncAll(access.token, dailyRecordDao.getAllWithExercise())
                        // 이용권 일정도 같이 맞춘다 (연동을 켜기 전에 등록한 것이 여기서 들어간다).
                        // 여기서 실패해도 앞의 운동 일정은 이미 들어갔으니 전체를 실패로 보고하지 않는다.
                        val passesChanged = try {
                            calendarSync.syncAllPasses(access.token, passRepository.getAll())
                        } catch (e: Exception) {
                            Log.w("GoogleCalendarSync", "pass sync failed: ${e.message}", e)
                            null
                        }
                        when {
                            passesChanged == null ->
                                toast(R.string.calendar_sync_partial, result.added, result.updated)
                            result.added == 0 && result.updated == 0 && passesChanged == 0 ->
                                toast(R.string.calendar_sync_nothing)
                            else -> toast(R.string.calendar_sync_done, result.added, result.updated + passesChanged)
                        }
                    }
                    is GoogleCalendarSync.Access.NeedsConsent -> onNeedsConsent(access.pendingIntent)
                    is GoogleCalendarSync.Access.Failed ->
                        toast(R.string.calendar_sync_failed, access.error.message.orEmpty())
                }
            } catch (e: GoogleCalendarSync.ConsentRequiredException) {
                // 캐시된 토큰이 죽어 있던 경우. 동의가 끝나면 화면이 동기화를 다시 부른다.
                onNeedsConsent(e.pendingIntent)
            } catch (e: Exception) {
                val body = (e as? retrofit2.HttpException)?.response()?.errorBody()?.string()
                Log.w("GoogleCalendarSync", "sync failed: ${e.message} ${body.orEmpty()}", e)
                // "Unable to resolve host" 같은 영어 원문 대신, 네트워크 오류면 그렇다고 말한다
                if (e is java.io.IOException) toast(R.string.calendar_sync_failed_network)
                else toast(R.string.calendar_sync_failed, e.message.orEmpty())
            }
            onDone()
        }
    }
}
