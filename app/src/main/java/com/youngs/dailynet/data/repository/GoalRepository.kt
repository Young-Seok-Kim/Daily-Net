package com.youngs.dailynet.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.data.local.entity.dao.GoalDao
import com.youngs.dailynet.util.CrashReporter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 날짜별 목표 저장소. `users/{uid}/goals/{id}`가 원본, Room `goals`가 캐시다.
 *
 * Room에 먼저 쓰고 Firestore는 기다리지 않는다. 달성 표시는 누르는 즉시 바뀌어야 하고,
 * 오프라인이면 SDK가 들고 있다가 보낸다.
 */
@Singleton
class GoalRepository @Inject constructor(
    private val goalDao: GoalDao,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val TAG = "GoalRepo"

    private val collection
        get() = auth.currentUser?.uid?.let {
            firestore.collection("users").document(it).collection("goals")
        }

    fun observe(): Flow<List<GoalEntity>> = goalDao.observeAll()

    /** Firestore의 목표를 Room에 덮어쓴다. 계정에서 지워진 것은 기기에서도 지운다 */
    suspend fun sync() {
        val col = collection ?: return
        try {
            val snapshot = col.get().await()
            // 오프라인이면 캐시가 온다. 비어 있을 수 있어 그걸로 로컬을 지우면 안 된다
            if (snapshot.metadata.isFromCache) return
            val cloud = snapshot.documents.mapNotNull { GoalEntity.fromMap(it.data) }
            val cloudIds = cloud.map { it.id }.toSet()
            goalDao.getAll().filter { it.id !in cloudIds }.forEach { goalDao.delete(it.id) }
            cloud.forEach { goalDao.upsert(it) }
        } catch (e: Exception) {
            Log.w(TAG, "sync failed", e)
        }
    }

    suspend fun save(goal: GoalEntity) {
        require(goal.id.isNotBlank() && goal.text.isNotBlank()) { "id and text required" }
        val col = collection ?: throw IllegalStateException("not signed in")
        goalDao.upsert(goal)
        col.document(goal.id).set(goal.toMap())
            .addOnFailureListener { CrashReporter.report("saveGoal", it) }
    }

    suspend fun delete(id: String) {
        val col = collection ?: throw IllegalStateException("not signed in")
        goalDao.delete(id)
        col.document(id).delete()
            .addOnFailureListener { CrashReporter.report("deleteGoal", it) }
    }

    suspend fun clearLocal() = goalDao.clear()
}
