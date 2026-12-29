package com.youngs.dailynet.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import com.google.firebase.auth.FirebaseAuth
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.InbodyRecordEntity
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.local.entity.dao.UserProfileDao
import com.youngs.dailynet.data.model.InbodyData
import com.youngs.dailynet.data.network.GeminiManager
import com.youngs.dailynet.data.network.PhotoLimitException
import com.youngs.dailynet.data.repository.InbodyRepository
import com.youngs.dailynet.util.CrashReporter
import com.youngs.dailynet.util.MealPhoto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 인바디 측정 이력·사진 인식·해석. [MainViewModel]에서 떼어낸 묶음이다. */
class InbodyActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val inbodyRepository: InbodyRepository,
    private val userProfileDao: UserProfileDao,
    private val dailyRecordDao: DailyRecordDao,
    private val geminiManager: GeminiManager,
    private val auth: FirebaseAuth,
    private val showToast: (String) -> Unit
) {

    /** 기기 언어에 맞는 문구로 토스트를 띄운다. */
    private fun toast(@StringRes resId: Int, vararg args: Any) {
        showToast(context.getString(resId, *args))
    }

    // ── 인바디 ─────────────────────────────────────────────────

    /** 결과지 사진을 서버가 읽는 중인지. 설정의 인바디 다이얼로그가 버튼을 잠그는 데 쓴다 */
    private val _inbodyPhotoProcessing = MutableStateFlow(false)
    val inbodyPhotoProcessing = _inbodyPhotoProcessing.asStateFlow()

    /** 인바디 측정 이력. 최근 것이 앞 */
    val inbodyRecords: StateFlow<List<InbodyRecordEntity>> =
        inbodyRepository.observe()
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 서버가 해석 글을 쓰는 중인 측정일. null이면 없음 */
    private val _inbodyAnalyzingFor = MutableStateFlow<String?>(null)
    val inbodyAnalyzingFor = _inbodyAnalyzingFor.asStateFlow()

    /** 계정 쪽 이력을 로컬에 맞춘다. 목록 화면에 들어올 때 부른다 */
    fun syncInbody() {
        scope.launch { inbodyRepository.sync() }
    }

    /**
     * 측정 한 건을 저장한다. 측정일이 키라 같은 날짜면 덮어쓴다.
     * 값이 바뀌면 예전 해석은 비워지고, 저장이 끝나면 해석을 새로 받는다.
     * 가장 최근 측정이면 다음 식단 분석부터 그 기초대사량이 쓰인다.
     */
    fun saveInbody(data: InbodyData, onDone: (Boolean) -> Unit) {
        if (auth.currentUser?.uid == null || !data.hasData || data.measuredAt.isBlank()) {
            onDone(false)
            return
        }
        scope.launch {
            try {
                inbodyRepository.save(data)
                toast(R.string.toast_inbody_saved)
                onDone(true)
                if (inbodyRepository.get(data.measuredAt)?.analysis.isNullOrBlank()) {
                    analyzeInbody(data.measuredAt)
                }
            } catch (e: Exception) {
                CrashReporter.report("saveInbody", e)
                toast(R.string.toast_inbody_save_failed, e.message.orEmpty())
                onDone(false)
            }
        }
    }

    /** 디버그 전용: 추이 화면 확인용 더미 측정을 기기에만 넣는다 */
    fun insertInbodyDummy() {
        scope.launch { inbodyRepository.insertDummy() }
    }

    fun clearInbodyDummy() {
        scope.launch { inbodyRepository.clearDummy() }
    }

    fun deleteInbody(measuredAt: String, onDone: (Boolean) -> Unit) {
        scope.launch {
            try {
                inbodyRepository.delete(measuredAt)
                toast(R.string.toast_inbody_cleared)
                onDone(true)
            } catch (e: Exception) {
                CrashReporter.report("deleteInbody", e)
                toast(R.string.toast_inbody_save_failed, e.message.orEmpty())
                onDone(false)
            }
        }
    }

    /**
     * 측정 한 건을 서버가 해석한 글을 받아 그 측정에 둔다.
     * 저장 직후 자동으로 돌고, 화면의 "다시 해석 받기"로도 부른다. 분석 횟수는 소모하지 않는다.
     */
    fun analyzeInbody(measuredAt: String) {
        if (auth.currentUser?.uid == null || measuredAt.isBlank()) return
        if (_inbodyAnalyzingFor.value != null) return
        scope.launch {
            _inbodyAnalyzingFor.value = measuredAt
            try {
                val profile = userProfileDao.getProfile() ?: return@launch
                val data = inbodyRepository.get(measuredAt) ?: return@launch
                if (!data.hasData) return@launch

                val result = geminiManager.analyzeInbody(profile, data, dailyRecordDao.getLatestWeight() ?: 0f)
                if (result == null) {
                    toast(R.string.toast_inbody_analysis_failed)
                    return@launch
                }
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                // 구조가 비어 있으면(모델이 전부 비움) 글만 두고 구조는 null — 화면이 글로 그린다
                inbodyRepository.setAnalysis(measuredAt, result.text, today, result.detail?.takeIf { it.isRenderable })
            } catch (e: Exception) {
                CrashReporter.report("analyzeInbody", e)
                toast(R.string.toast_inbody_analysis_failed)
            } finally {
                _inbodyAnalyzingFor.value = null
            }
        }
    }

    /**
     * 결과지 사진에서 숫자를 읽어 [onResult]로 돌려준다. 바로 저장하지 않는다 —
     * 다이얼로그 칸에 채워 사용자가 확인한 뒤 저장한다. 못 읽었으면 null.
     */
    fun extractInbodyFromPhoto(uri: Uri, onResult: (InbodyData?) -> Unit) {
        scope.launch {
            _inbodyPhotoProcessing.value = true
            try {
                val encoded = withContext(Dispatchers.IO) { MealPhoto.encodeToBase64(context, uri) }
                if (encoded == null) {
                    toast(R.string.photo_read_failed)
                    onResult(null)
                    return@launch
                }
                val result = try {
                    geminiManager.extractInbodyFromPhoto(encoded)
                } catch (e: PhotoLimitException) {
                    toast(R.string.photo_limit_reached)
                    onResult(null)
                    return@launch
                }
                toast(if (result == null) R.string.inbody_photo_not_found else R.string.inbody_photo_filled)
                onResult(result)
            } finally {
                _inbodyPhotoProcessing.value = false
                MealPhoto.deleteTemp(context)
            }
        }
    }
}
