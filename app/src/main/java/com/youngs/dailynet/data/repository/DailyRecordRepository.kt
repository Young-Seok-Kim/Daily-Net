package com.youngs.dailynet.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.youngs.dailynet.data.local.entity.UserProfileEntity
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.model.AnalysisUsage
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.data.model.InbodyData
import com.youngs.dailynet.R
import com.youngs.dailynet.data.network.GeminiManager
import com.youngs.dailynet.util.AnalysisEdit
import com.youngs.dailynet.util.Constants
import com.youngs.dailynet.util.saveLocalFirst
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyRecordRepository @Inject constructor(
    @ApplicationContext private val context: Context, // 예외 문구를 기기 언어로 꺼내기 위해 필요
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val geminiManager: GeminiManager,
    private val dailyRecordDao: DailyRecordDao,
    private val appDatabase: com.youngs.dailynet.data.local.AppDatabase,
) {
    private var lastVisibleDocument: DocumentSnapshot? = null
    var isLastPageReached = false
        private set

    private val PAGE_SIZE = 7L

    /** 저장할 때 서버 응답을 기다리는 최대 시간. 넘기면 Firestore 대기열에 맡긴다 ([saveRecord]) */
    private val SERVER_ACK_TIMEOUT_MS = 5_000L

    private val userDailyRecordCollection
        get() = firestore.collection("users")
            .document(auth.currentUser?.uid ?: "guest")
            .collection("settlements")

    /**
     * 1. 실시간 리스트 조회 (Firestore 감시)
     */
    fun getAllDailyRecordFirebase(): Flow<List<DailyRecordModel>> {
        return userDailyRecordCollection
            .orderBy("date", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DailyRecordModel::class.java)
            }
    }

    fun getAllDailyRecordRoom(): Flow<List<DailyRecordModel>> {
        return dailyRecordDao.getAllDailyRecordRoomFlow()
    }

//    suspend fun fetchAndSyncFromFirebase() {
//        try {
//            val snapshot = userSettlementsCollection.get().await()
//            val serverList = snapshot.toObjects(SettlementModel::class.java)
//
//            serverList.forEach { model ->
//                settlementDao.insertOrUpdate(model)
//
//            }
//        } catch (e: Exception) {
//            e.printStackTrace()
//        }
//    }

    suspend fun fetchAndSyncFromFirebase() {
        if (isLastPageReached) return

        try {
            // 기본 쿼리: 날짜 내림차순 정렬 + 20개 제한
            var query = userDailyRecordCollection
                .orderBy("date", Query.Direction.DESCENDING)
                .limit(PAGE_SIZE)

            // 이전 페이지의 마지막 문서가 있다면 그 다음부터 가져오도록 커서 설정
            lastVisibleDocument?.let {
                query = query.startAfter(it)
            }

            val snapshot = query.get().await()

            if (snapshot.isEmpty) {
                isLastPageReached = true
                return
            }

            // 다음 페이징 처리를 위해 이번 페이지의 마지막 문서 스냅샷을 저장
            lastVisibleDocument = snapshot.documents.lastOrNull()

            // 가져온 데이터가 요청한 사이즈보다 적다면 마지막 페이지에 도달한 것
            if (snapshot.size() < PAGE_SIZE) {
                isLastPageReached = true
            }

            // Room DB에 누적 캐싱 (기존 데이터를 지우지 않고 추가/업데이트)
            val serverList = snapshot.toObjects(DailyRecordModel::class.java)
            serverList.forEach { model ->
                dailyRecordDao.insertOrUpdate(model)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 최근 [days]일치만 서버에서 받아 Room에 덮어쓴다. 앱을 켤 때마다 한 번 부른다.
     *
     * 전체 로드(fetchAllFromFirebase)는 캐시가 비었을 때만 도는데, 캐시가 **있지만 낡은** 경우가 있다.
     * - 자동 백업이 며칠 전 Room을 복원한 경우 (2026-11-17 실제로 겪음, backup_rules.xml 참고)
     * - 다른 기기에서 정산하거나 고친 경우
     * 전체를 매번 받으면 기록 일수만큼 읽기 비용이 들어 최근 며칠만 받는다. 그 범위 밖이 어긋나는 건
     * 설정의 "지금 동기화"(캘린더)가 전체를 다시 받으니 거기에 맡긴다.
     */
    suspend fun fetchRecentFromFirebase(days: Int) {
        try {
            val since = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_MONTH, -days) }
            val sinceDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(since.time)
            val snapshot = userDailyRecordCollection
                .whereGreaterThanOrEqualTo("date", sinceDate)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            snapshot.toObjects(DailyRecordModel::class.java).forEach { model ->
                dailyRecordDao.insertOrUpdate(model)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 로컬(Room)에 캐시된 정산 기록 개수 */
    suspend fun getCachedRecordCount(): Int = dailyRecordDao.getCount()

    /**
     * 첫 로그인/최초 로드 시 전체 정산 기록을 한 번에 가져와 Room에 캐싱한다.
     * (페이징 없이 단일 쿼리로 모두 조회 → 스크롤로 내려받을 필요 없음)
     */
    suspend fun fetchAllFromFirebase() {
        try {
            val snapshot = userDailyRecordCollection
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()

            val serverList = snapshot.toObjects(DailyRecordModel::class.java)
            serverList.forEach { model ->
                dailyRecordDao.insertOrUpdate(model)
            }
            // 전체를 다 가져왔으므로 추가 페이징 불필요
            lastVisibleDocument = snapshot.documents.lastOrNull()
            isLastPageReached = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 💡 [추가] 로그아웃 혹은 계정 전환 시 페이징 상태를 초기화해 주어야 합니다.
     */
    fun resetPagingState() {
        lastVisibleDocument = null
        isLastPageReached = false
    }

    /**
     * 분석 결과와, 서버가 센 오늘 사용량.
     * [usage]는 서버가 횟수를 세어준 경우에만 채워진다 (구버전 경로에서는 null).
     */
    data class AnalysisOutcome(
        val record: DailyRecordModel,
        val usage: AnalysisUsage?
    )

    suspend fun analyzeAndSave(
        dailyRecordModel: DailyRecordModel,
        userProfile: UserProfileEntity,
        inbody: InbodyData? = null
    ): AnalysisOutcome {
        // 그날 체중을 안 적었으면 계산에만 쓸 체중. 기록(weight)에는 0으로 남겨 잰 날과 구분한다.
        // 프로필의 시작 몸무게는 이것도 없을 때만 (GeminiManager 참고)
        val fallbackWeight = fallbackWeightFor(dailyRecordModel.date, inbody)
        val analysisResponse =
            geminiManager.analyzeFoodAndExercise(dailyRecordModel, userProfile, inbody, fallbackWeight)
                ?: throw Exception(context.getString(R.string.error_server_analysis))


        // 구조화 데이터는 b24 이전 서버 응답에는 없다. 없으면 집계값을 건드리지 않고
        // 예전처럼 텍스트만 저장한다 (전부 0으로 남아 hasNutritionData가 false가 된다).
        val detail = analysisResponse.structured

        val finalizedModel = dailyRecordModel.copy(
            netCalories = analysisResponse.netCalories,
            analysisResult = analysisResponse.feedback,
            finalized = true,
            analyzing = false,

            breakfastKcal = detail?.calories?.breakfast ?: 0,
            lunchKcal = detail?.calories?.lunch ?: 0,
            dinnerKcal = detail?.calories?.dinner ?: 0,
            snackKcal = detail?.calories?.snack ?: 0,
            exerciseKcal = detail?.calories?.exercise ?: 0,

            carbGram = detail?.macros?.carb ?: 0f,
            proteinGram = detail?.macros?.protein ?: 0f,
            fatGram = detail?.macros?.fat ?: 0f,

            bmr = detail?.bmr ?: 0,

            // 항목별 결과는 통째로 남긴다. 사용자가 나중에 kcal을 고칠 수 있게 하려면
            // 각 항목의 AI 값을 지금 새겨둬야 한다 (AnalysisEdit.stampAiKcal 참고).
            // 다시 분석했으면 사용자가 예전에 고친 건 없어진다 — 새 결과가 기준이다
            analysisDetail = detail?.let { AnalysisEdit.stampAiKcal(it) },
            resultEdited = false
        )

        saveRecord(finalizedModel)

        return AnalysisOutcome(record = finalizedModel, usage = analysisResponse.usage)
    }

    /**
     * 기록을 Firestore와 Room에 그대로 저장한다.
     * 분석 결과 저장과, 사용자가 리포트의 kcal을 고쳤을 때 둘 다 여기로 온다.
     *
     * Room에 먼저 쓰고 [onLocalSaved]를 부른다. Firestore의 set()은 오프라인이면 다시 연결될 때까지
     * 끝나지 않아서, 서버를 먼저 기다리면 화면도 그동안 멈춘다. set()을 부른 순간 쓰기는 기기의
     * 대기열에 남아 연결되면 올라가므로, [SERVER_ACK_TIMEOUT_MS]까지만 기다린다.
     * 그 안에 서버가 거절하면 Room을 되돌리고 예외를 던진다.
     */
    suspend fun saveRecord(record: DailyRecordModel, onLocalSaved: () -> Unit = {}) {
        val serverDoc = userDailyRecordCollection.document(record.date)
        saveLocalFirst(
            value = record,
            timeoutMs = SERVER_ACK_TIMEOUT_MS,
            readLocal = { dailyRecordDao.getDailyRecordByDate(record.date) },
            writeLocal = { dailyRecordDao.insertOrUpdate(it) },
            deleteLocal = { dailyRecordDao.deleteByDate(record.date) },
            writeServer = { serverDoc.set(record).await() },
            onLocalSaved = onLocalSaved
        )
    }

    suspend fun getDailyRecordByDate(date: String): DailyRecordModel? {
        val localData = dailyRecordDao.getDailyRecordByDate(date) // room에서 먼저 데이터를 가져옴
        if (localData != null) return localData

        return try {
            val snapshot = userDailyRecordCollection.document(date).get().await() // room에서 가져온 데이터가 없으면 firebase에서 가져옴
            snapshot.toObject(DailyRecordModel::class.java)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * [targetDate]에 체중을 안 적었을 때 대신 쓸 체중. 그 날짜 전에 마지막으로 적은 값,
     * 없으면 인바디 측정 체중, 그것도 없으면 0.
     * 분석과 입력 화면의 힌트가 같이 써서, 화면에 보인 숫자와 계산에 쓴 숫자가 어긋나지 않는다.
     */
    suspend fun fallbackWeightFor(targetDate: String, inbody: InbodyData?): Float =
        dailyRecordDao.getLatestWeightBefore(targetDate)?.takeIf { it > 0f }
            ?: inbody?.weight?.takeIf { it > 0f }
            ?: 0f

    suspend fun clearAllLocalData() {
        // Room DB의 모든 테이블 데이터를 삭제합니다.
        appDatabase.clearAllTables()
        // 즐겨찾기도 같이 지워졌으니, 다음에 기록이 다시 동기화되면 한 번 더 채우고 클라우드 고정·숨김도 다시 받게 한다
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(Constants.KEY_FAVORITES_BACKFILLED)
            .remove(Constants.KEY_FAVORITES_PULLED)
            .apply()
    }
}