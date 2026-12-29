package com.youngs.dailynet.ui.viewmodel

import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.repository.FavoriteRepository
import com.youngs.dailynet.util.FavoriteRank
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 입력 즐겨찾기. [MainViewModel]에서 떼어낸 묶음이다. */
class FavoriteActions(
    private val scope: CoroutineScope,
    private val favoriteRepository: FavoriteRepository,
    private val fieldText: (String) -> String,
    private val updateField: (String, String) -> Unit
) {

    // ── 입력 즐겨찾기 ─────────────────────────────────────────────
    // 칸 아래 칩 줄과 "더보기" 시트가 쓴다. 목록 자체는 Room을 구독해서 고정·숨김이 바로 반영된다.

    val favoriteMeals: StateFlow<List<FavoriteItemEntity>> =
        favoriteRepository.observe(FavoriteItemEntity.KIND_MEAL)
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteExercises: StateFlow<List<FavoriteItemEntity>> =
        favoriteRepository.observe(FavoriteItemEntity.KIND_EXERCISE)
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 칩이나 시트에서 고른 항목을 [fieldName] 칸 끝에 ", "로 이어 붙인다. 이미 있는 항목은 건너뛴다 */
    fun insertFavorites(fieldName: String, items: List<String>) {
        if (items.isEmpty()) return
        updateField(fieldName, FavoriteRank.appendAll(fieldText(fieldName), items))
    }

    /** [field] 칸에서만 고정/해제. 점심에서 고정해도 아침 칸에는 영향이 없다 */
    fun pinFavorite(item: FavoriteItemEntity, field: String, pinned: Boolean) {
        scope.launch { favoriteRepository.setPinned(item, field, pinned) }
    }

    fun hideFavorite(item: FavoriteItemEntity) {
        scope.launch { favoriteRepository.hide(item) }
    }

    /** 시트 검색창에 친 글자를 새 항목으로 저장한다 */
    fun addFavorite(kind: String, text: String) {
        scope.launch { favoriteRepository.add(kind, text) }
    }

    /** 사용자가 확인한 칼로리를 메뉴에 붙인다. 이후 칩을 누르면 양과 칼로리가 같이 들어간다 */
    fun setMyKcal(name: String, amount: String, kcal: Int) {
        scope.launch { favoriteRepository.setMyKcal(name, amount, kcal) }
    }

    fun clearMyKcal(name: String) {
        scope.launch { favoriteRepository.setMyKcal(name, "", null) }
    }
}
