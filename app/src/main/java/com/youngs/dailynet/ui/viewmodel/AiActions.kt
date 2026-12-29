package com.youngs.dailynet.ui.viewmodel

import android.content.Context
import com.youngs.dailynet.R
import com.youngs.dailynet.data.local.entity.dao.UserProfileDao
import com.youngs.dailynet.data.model.AiAskMessage
import com.youngs.dailynet.data.model.AiAskQuota
import com.youngs.dailynet.data.model.AiAskRequest
import com.youngs.dailynet.data.model.AiAskTurn
import com.youngs.dailynet.data.model.AiContext
import com.youngs.dailynet.data.model.AiScreenTypes
import com.youngs.dailynet.data.network.AiAskLimitException
import com.youngs.dailynet.data.network.GeminiManager
import com.youngs.dailynet.data.repository.DailyRecordRepository
import com.youngs.dailynet.data.repository.ExercisePassRepository
import com.youngs.dailynet.data.repository.GoalRepository
import com.youngs.dailynet.data.repository.InbodyRepository
import com.youngs.dailynet.ui.view.AiAskContext
import com.youngs.dailynet.util.AiNavigation
import com.youngs.dailynet.util.CrashReporter
import com.youngs.dailynet.util.EXERCISE_SUGGEST_REQUEST_MAX
import com.youngs.dailynet.util.EXERCISE_SUGGEST_SPORT_MAX
import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.PreviewFood
import com.youngs.dailynet.util.PreviewLookup
import com.youngs.dailynet.util.computePassUsage
import com.youngs.dailynet.util.hasFinishedExercise
import com.youngs.dailynet.util.initialSuggestSport
import com.youngs.dailynet.util.parseExerciseSuggestion
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** AI 질문·운동 추천·미리보기 조회. 셋이 같은 요청과 남은 횟수를 쓴다. [MainViewModel]에서 떼어낸 묶음이다. */
class AiActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val repository: DailyRecordRepository,
    private val inbodyRepository: InbodyRepository,
    private val passRepository: ExercisePassRepository,
    private val goalRepository: GoalRepository,
    private val userProfileDao: UserProfileDao,
    private val geminiManager: GeminiManager
) {

    // ── 전역 AI 질문 (조회 화면 우하단 AI 버튼) ──────────────────────────
    //
    // 대화는 **세션 안에서만** 남긴다. 서버·DB에 저장하지 않고 앱을 끄면 사라진다.
    // 화면을 옮겨도 말풍선이 유지되도록 ViewModel에 두었다(화면은 다시 그려지지만 ViewModel은 남는다).
    private val _aiMessages = MutableStateFlow<List<AiAskMessage>>(emptyList())
    val aiMessages = _aiMessages.asStateFlow()

    /** 답을 기다리는 중. 입력창·전송·추천 질문을 잠그고 말풍선에 진행 표시를 띄운다 */
    private val _aiAsking = MutableStateFlow(false)
    val aiAsking = _aiAsking.asStateFlow()

    /** 오늘 남은 무료 질문. 서버가 숫자를 준 경우에만 생긴다(무료/구독 구분이 있을 때) */
    private val _aiQuota = MutableStateFlow<AiAskQuota?>(null)
    val aiQuota = _aiQuota.asStateFlow()

    /**
     * AI 말풍선의 이동 버튼이 눌렸다. 화면 전환은 MainActivity만 할 수 있어서(ScreenEntry가 거기 있다)
     * 여기 올려 두면 MainActivity가 받아 이동하고 [consumeAiNavigation]으로 비운다.
     * 시트는 어느 화면에나 떠 있을 수 있으므로 콜백을 화면마다 내려보내는 대신 한 통로로 모았다.
     */
    private val _aiNavigation = MutableStateFlow<AiNavigation.Target?>(null)
    val aiNavigation = _aiNavigation.asStateFlow()

    fun requestAiNavigation(screen: String, arg: String?) {
        _aiNavigation.value = AiNavigation.Target(screen, arg)
    }

    fun consumeAiNavigation() {
        _aiNavigation.value = null
    }

    /** 마지막 질문 한 번. 실패한 뒤 "다시 시도"가 같은 화면·같은 질문을 그대로 다시 보낸다 */
    private data class AiAskCall(
        val screenType: String,
        val screenTitle: String,
        val contextData: String,
        val question: String
    )

    private var lastAiAsk: AiAskCall? = null

    /**
     * 지금 보고 있는 화면에 대해 묻는다.
     *
     * @param contextData 화면이 보여주는 값의 요약 (ui/view/AiAskContext)
     */
    fun askAiQuestion(screenType: String, screenTitle: String, contextData: String, question: String) {
        val text = question.trim()
        if (text.isEmpty() || _aiAsking.value) return
        val call = AiAskCall(screenType, screenTitle, contextData, text)
        lastAiAsk = call
        sendAiAsk(call, appendUser = true)
    }

    /** 마지막 질문을 다시 보낸다. 실패 안내 말풍선은 지우고 질문은 그대로 둔다 */
    fun retryAiAsk() {
        val call = lastAiAsk ?: return
        if (_aiAsking.value) return
        _aiMessages.update { list -> list.filterNot { it.error } }
        sendAiAsk(call, appendUser = false)
    }

    /**
     * 지난 대화를 서버 형식으로. 오류 말풍선은 대화가 아니므로 뺐다.
     * 서버도 6개까지만 쓰지만, 토큰을 아끼려고 여기서 먼저 자른다.
     */
    private fun aiHistory(): List<AiAskTurn> = _aiMessages.value
        .filterNot { it.error }
        .takeLast(AiScreenTypes.HISTORY_MESSAGES)
        .map { AiAskTurn(role = if (it.fromUser) "user" else "assistant", text = it.text) }

    private suspend fun buildAiAskRequest(call: AiAskCall, history: List<AiAskTurn>): AiAskRequest {
        // 최근 30일(하루 줄)과 그 이전 전부(압축 줄)를 화면과 무관하게 항상 같이 보낸다. Room에 다 있어
        // 서버가 저장소를 읽을 필요가 없다. allDailyRecord는 구독 화면이 없으면 비어 있을 수 있어 Flow에서
        // 직접 한 번 읽는다. 실패해도 질문은 보낸다
        val profile = userProfileDao.getProfile()
        val blocks = runCatching {
            val records = repository.getAllDailyRecordRoom().first()
            val today = java.time.LocalDate.now().toString()
            val latestInbody = inbodyRepository.observe().first().filterNot { it.isDummy }.maxByOrNull { it.measuredAt }
            val passes = passRepository.observe().first().map { computePassUsage(it, records, today) }
            Triple(
                AiAskContext.recentDays(records, today, call.contextData),
                AiAskContext.olderDays(records, today),
                AiAskContext.profile(profile, latestInbody, passes, today, goalRepository.observe().first())
            )
        }.getOrNull()
        return AiAskRequest(
            language = Locale.getDefault().toLanguageTag(),
            timeZone = java.util.TimeZone.getDefault().id,
            screenType = call.screenType,
            screenTitle = call.screenTitle,
            contextData = call.contextData,
            recentData = blocks?.first,
            olderData = blocks?.second,
            profileData = blocks?.third,
            // 설정의 목표·활동량·메모. 다른 AI 호출과 같은 기준을 쓴다
            aiContext = AiContext.of(profile),
            question = call.question,
            history = history
        )
    }

    // ── 운동 추천 (운동 칸 아래 "뭐 하지?") ───────────────────────────────
    // 새 서버 함수 없이 AI 질문(askAiCoach)에 정해진 꼴로 물어 줄 단위로 가른다 (util/ExerciseSuggest.kt).
    // 대화가 아니므로 AI 시트의 말풍선에는 남기지 않는다.
    //
    // 적은 종목·요구사항과 고른 항목은 시트를 닫았다 다시 열어도 남도록 여기 둔다.
    // 시트 안의 remember에 두면 실수로 닫히는 순간 받아 둔 추천과 적던 내용이 사라졌다.
    data class ExerciseSuggestState(
        val loading: Boolean = false,
        val reason: String = "",
        val items: List<String> = emptyList(),
        val error: String? = null,
        val sport: String = "",
        val extra: Boolean = false,
        val request: String = "",
        val picked: Set<String> = emptySet(),
        /** 입력값을 어느 날에 맞춰 시작했는지. 날이 바뀌면 지난 입력을 비운다 */
        val date: String = "",
        /** 이미 한 번 열어 적던 내용이 있으면 운동 칸 내용으로 덮지 않는다 */
        val opened: Boolean = false
    )

    private val _exerciseSuggest = MutableStateFlow(ExerciseSuggestState())
    val exerciseSuggest = _exerciseSuggest.asStateFlow()

    /**
     * 운동 추천 시트를 연다. 같은 날 이미 열어 적던 내용이 있으면 그대로 이어서 쓰고,
     * 처음 열거나 날이 바뀐 뒤면 운동 칸 내용으로 종목·모드를 채운다. 받는 중이면 건드리지 않는다.
     */
    fun openExerciseSuggest(date: String, exercise: String) {
        val cur = _exerciseSuggest.value
        if (cur.loading || (cur.opened && cur.date == date)) return
        _exerciseSuggest.value = ExerciseSuggestState(
            date = date,
            opened = true,
            sport = initialSuggestSport(exercise),
            extra = hasFinishedExercise(exercise)
        )
    }

    fun updateExerciseSuggestSport(text: String) {
        _exerciseSuggest.update { it.copy(sport = text.take(EXERCISE_SUGGEST_SPORT_MAX)) }
    }

    fun updateExerciseSuggestRequest(text: String) {
        _exerciseSuggest.update { it.copy(request = text.take(EXERCISE_SUGGEST_REQUEST_MAX)) }
    }

    fun setExerciseSuggestExtra(extra: Boolean) {
        _exerciseSuggest.update { it.copy(extra = extra) }
    }

    fun setExerciseSuggestPicked(item: String, picked: Boolean) {
        _exerciseSuggest.update {
            it.copy(picked = if (picked) it.picked + item else it.picked - item)
        }
    }

    /**
     * @param sport 하려는 종목. 비면 AI가 고른다
     * @param done 이미 한 운동. 있으면 그것을 보완할 추가 운동을 묻는다
     * @param request 사용자가 적은 요구사항(시간·장소·아픈 곳 등). 비어도 된다
     */
    fun suggestExercise(sport: String, done: String, request: String, contextData: String) {
        if (_exerciseSuggest.value.loading) return
        // 적어 둔 종목·요구사항은 남기고 지난 결과만 비운다
        _exerciseSuggest.update {
            it.copy(loading = true, reason = "", items = emptyList(), picked = emptySet(), error = null)
        }
        scope.launch {
            try {
                val sportText = sport.ifBlank { context.getString(R.string.suggest_q_any_sport) }
                val goal = if (done.isBlank()) context.getString(R.string.suggest_q_main, sportText)
                else context.getString(R.string.suggest_q_extra, done.take(80), sportText)
                val call = AiAskCall(
                    screenType = AiScreenTypes.DAILY_RECORD,
                    screenTitle = context.getString(R.string.suggest_title),
                    contextData = contextData,
                    question = listOf(
                        goal,
                        if (request.isBlank()) "" else context.getString(R.string.suggest_q_request, request),
                        context.getString(R.string.suggest_q_format)
                    ).filter { it.isNotEmpty() }.joinToString(" ").take(AiScreenTypes.MAX_QUESTION)
                )
                val reply = geminiManager.askAiCoach(buildAiAskRequest(call, emptyList()))
                val parsed = reply?.let { parseExerciseSuggestion(it.answer) }
                if (reply != null) {
                    _aiQuota.value = reply.remainingFreeCount?.let { AiAskQuota(remaining = it, limit = reply.limit ?: 0) }
                }
                _exerciseSuggest.update { cur ->
                    if (parsed == null || (parsed.items.isEmpty() && parsed.reason.isBlank())) {
                        cur.copy(loading = false, error = context.getString(R.string.ai_ask_error))
                    } else {
                        // 추천이 새로 오면 전부 고른 상태에서 시작한다
                        cur.copy(
                            loading = false,
                            error = null,
                            reason = parsed.reason,
                            items = parsed.items,
                            picked = parsed.items.toSet()
                        )
                    }
                }
            } catch (e: AiAskLimitException) {
                _exerciseSuggest.update {
                    it.copy(loading = false, error = context.getString(R.string.ai_ask_limit))
                }
            } catch (e: Exception) {
                CrashReporter.report("suggestExercise", e)
                _exerciseSuggest.update {
                    it.copy(loading = false, error = context.getString(R.string.ai_ask_error))
                }
            }
        }
    }

    // ── 미리보기에 직접 적은 운동·음식 ─────────────────────────────
    // 한 번 물어본 값은 시트를 닫았다 열어도 남긴다. 같은 걸 또 물어 질문 횟수를 쓰지 않게 한다.
    data class PreviewLookupState(
        val sports: List<NetPreview.Sport> = emptyList(),
        val foods: List<PreviewFood> = emptyList(),
        val loadingSport: Boolean = false,
        val loadingFood: Boolean = false,
        val sportError: String? = null,
        val foodError: String? = null
    ) {
        val loading: Boolean get() = loadingSport || loadingFood
    }

    private val _previewLookup = MutableStateFlow(PreviewLookupState())
    val previewLookup = _previewLookup.asStateFlow()

    /** 처음 보는 운동의 강도를 AI에 묻는다. AI 질문 1회를 쓰므로 단추를 눌렀을 때만 부른다 */
    fun lookupPreviewSport(name: String, onDone: (NetPreview.Sport) -> Unit) {
        if (_previewLookup.value.loading) return
        _previewLookup.update { it.copy(loadingSport = true, sportError = null) }
        scope.launch {
            val (mets, error) = askPreview(PreviewLookup.sportQuestion(name), PreviewLookup::parseMets)
            val sport = mets?.let { NetPreview.Sport(name, it) }
            _previewLookup.update {
                it.copy(loadingSport = false, sportError = error, sports = listOfNotNull(sport) + it.sports)
            }
            sport?.let(onDone)
        }
    }

    /** 처음 보는 음식의 열량을 AI에 묻는다. AI 질문 1회를 쓴다 */
    fun lookupPreviewFood(name: String, onDone: (PreviewFood) -> Unit) {
        if (_previewLookup.value.loading) return
        _previewLookup.update { it.copy(loadingFood = true, foodError = null) }
        scope.launch {
            val (kcal, error) = askPreview(PreviewLookup.foodQuestion(name), PreviewLookup::parseKcal)
            val food = kcal?.let { PreviewFood(name, it) }
            _previewLookup.update {
                it.copy(loadingFood = false, foodError = error, foods = listOfNotNull(food) + it.foods)
            }
            food?.let(onDone)
        }
    }

    /** 값 또는 사용자에게 보일 오류 문구. 답이 왔는데 못 읽은 것과 통신 실패는 안내가 다르다 */
    private suspend fun <T : Any> askPreview(question: String, parse: (String) -> T?): Pair<T?, String?> = try {
        val call = AiAskCall(
            screenType = AiScreenTypes.DAILY_RECORD,
            screenTitle = context.getString(R.string.preview_title),
            contextData = "",
            question = question.take(AiScreenTypes.MAX_QUESTION)
        )
        val reply = geminiManager.askAiCoach(buildAiAskRequest(call, emptyList()))
        if (reply == null) {
            null to context.getString(R.string.ai_ask_error)
        } else {
            _aiQuota.value = reply.remainingFreeCount?.let { AiAskQuota(remaining = it, limit = reply.limit ?: 0) }
            val value = parse(reply.answer)
            value to if (value == null) context.getString(R.string.preview_ask_unknown) else null
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: AiAskLimitException) {
        null to context.getString(R.string.ai_ask_limit)
    } catch (e: Exception) {
        CrashReporter.report("previewLookup", e)
        null to context.getString(R.string.ai_ask_error)
    }

    private fun sendAiAsk(call: AiAskCall, appendUser: Boolean) {
        // 방금 넣은 질문을 history에 또 넣지 않도록 보내기 전 목록으로 만든다
        val history = aiHistory().let { turns ->
            // 다시 보내는 경우에는 같은 질문이 목록 끝에 이미 있다. 그걸 history와 [질문]에 두 번 넣으면
            // 모델이 같은 말을 두 번 받는다
            if (!appendUser && turns.lastOrNull()?.role == "user") turns.dropLast(1) else turns
        }
        if (appendUser) {
            _aiMessages.update { it + AiAskMessage(text = call.question, fromUser = true) }
        }
        scope.launch {
            _aiAsking.value = true
            try {
                val reply = geminiManager.askAiCoach(buildAiAskRequest(call, history))
                if (reply == null) {
                    _aiMessages.update { it + aiError() }
                } else {
                    _aiMessages.update {
                        it + AiAskMessage(
                            text = reply.answer,
                            fromUser = false,
                            navigateTo = reply.navigateTo?.takeIf { s -> s.isNotBlank() },
                            navigateArg = reply.navigateArg?.takeIf { s -> s.isNotBlank() }
                        )
                    }
                    // 서버가 남은 횟수를 안 주면(무료 개방·구독자) 이전 값도 지운다
                    _aiQuota.value = reply.remainingFreeCount?.let { remaining ->
                        AiAskQuota(remaining = remaining, limit = reply.limit ?: 0)
                    }
                }
            } catch (e: AiAskLimitException) {
                // 남은 횟수 줄은 건드리지 않는다. 무료 개방 중에는 그 줄이 없는 것이 맞고,
                // 유료 정책에서는 바로 앞 응답의 숫자를 그대로 두는 편이 "0/0"보다 낫다
                _aiMessages.update { it + AiAskMessage(text = context.getString(R.string.ai_ask_limit), fromUser = false, error = true) }
            } catch (e: Exception) {
                CrashReporter.report("askAiCoach", e)
                _aiMessages.update { it + aiError() }
            } finally {
                _aiAsking.value = false
            }
        }
    }

    private fun aiError(): AiAskMessage =
        AiAskMessage(text = context.getString(R.string.ai_ask_error), fromUser = false, error = true)
}
