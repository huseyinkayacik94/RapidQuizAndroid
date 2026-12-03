package com.huseyink.rapidquiz.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.huseyink.rapidquiz.RapidQuizApp
import com.huseyink.rapidquiz.data.AnswerDto
import com.huseyink.rapidquiz.data.ApiError
import com.huseyink.rapidquiz.data.CurrentDto
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.LastFinishStore
import com.huseyink.rapidquiz.data.QuestionDto
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.data.SummaryDto
import com.huseyink.rapidquiz.data.apiError
import com.huseyink.rapidquiz.ui.navigation.Quiz
import com.huseyink.rapidquiz.util.NameCheck
import com.huseyink.rapidquiz.util.PLAYER_NAME_MAX
import com.huseyink.rapidquiz.util.checkPlayerName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class QuizPhase { Loading, Ready, Question, Feedback, Finished, Error }

/** One answered (or lost) question, used for the progress segments and the local summary. */
data class AnswerRecord(
    val questionId: Long,
    val position: Int,
    val choiceId: Long?,
    /** Null when the answer reached the server but its response was lost ("bilinmiyor", 0 points). */
    val isCorrect: Boolean?,
    val timedOut: Boolean,
    val correctChoiceId: Long?,
    val scoreGained: Int,
    val elapsedMs: Int?,
)

/** What the feedback step (0.8 s) shows for the question just answered. */
data class AnswerFeedback(
    val selectedChoiceId: Long?,
    val correctChoiceId: Long,
    val isCorrect: Boolean,
    val timedOut: Boolean,
    val scoreGained: Int,
)

data class QuizUiState(
    val phase: QuizPhase = QuizPhase.Loading,
    val categorySlug: String,
    val categoryName: String? = null,
    val totalQuestions: Int = 20,
    val timeLimitMs: Int = 5000,
    /** 3, 2, 1 during [QuizPhase.Ready]. */
    val readyCount: Int = 3,
    val question: QuestionDto? = null,
    /** Visual timer budget for the current question (server's remaining time after a resync). */
    val questionBudgetMs: Int = 5000,
    /** Increases every time a question is (re)shown; restarts the visual timer. */
    val questionToken: Int = 0,
    val answers: List<AnswerRecord> = emptyList(),
    val totalScore: Int = 0,
    val summary: SummaryDto? = null,
    val error: ApiError? = null,
    /** An answer is on its way: every choice is locked. */
    val submitting: Boolean = false,
    /** The choice the user tapped while [submitting]. */
    val pendingChoiceId: Long? = null,
    val feedback: AnswerFeedback? = null,

    // ---- Result screen: saving the score under a name (CLAUDE.md §5.3-6, §8.3) ----
    val playerName: String = "",
    /** The client pre-check failed (shown under the field); null when fine or not checked yet. */
    val nameCheck: NameCheck? = null,
    /** The server's message for a 400 validation_error (e.g. "Bu isim kullanılamaz…"). */
    val nameServerError: String? = null,
    /** Any other /finish/ error (network, rate limit, server); the user can press save again. */
    val finishError: ApiError? = null,
    val saving: Boolean = false,
    val finishResult: FinishDto? = null,
    /** One-shot: the score was just saved, open the leaderboard. Reset by [QuizViewModel.onLeaderboardOpened]. */
    val openLeaderboard: Boolean = false,
)

/**
 * The single source of truth for one quiz (CLAUDE.md §7), the counterpart of the web's quiz store.
 * Scoring and timing are the server's; this class only shows questions, sends answers and keeps in sync.
 *
 * Timing: the server starts a question's clock on GET /current/, which is called the moment the question
 * is shown. The visual timer is the UI's; the timeout that sends `choice_id: null` lives here.
 */
class QuizViewModel(
    private val repository: QuizRepository,
    categorySlug: String,
    private val lastFinish: LastFinishStore = LastFinishStore(),
) : ViewModel() {

    private val _state = MutableStateFlow(QuizUiState(categorySlug = categorySlug))
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    private var sessionId: String? = null
    private var lastAnswer: AnswerDto? = null
    private var wentToBackground = false

    private var startJob: Job? = null
    private var currentJob: Job? = null
    private var timeoutJob: Job? = null
    private var answerJob: Job? = null
    private var feedbackJob: Job? = null
    private var syncJob: Job? = null
    private var finishJob: Job? = null

    init {
        start()
    }

    // ---- Public actions ----

    /** Opens a new session for the category and runs the 3-2-1 countdown. Also "Yeniden başla". */
    fun start() {
        cancelAllJobs()
        sessionId = null
        lastAnswer = null
        _state.value = QuizUiState(categorySlug = _state.value.categorySlug, phase = QuizPhase.Loading)
        startJob = viewModelScope.launch {
            val result = repository.createSession(_state.value.categorySlug)
            val session = result.getOrNull() ?: return@launch setError(result.apiError)
            sessionId = session.sessionId
            _state.update {
                it.copy(
                    phase = QuizPhase.Ready,
                    categoryName = session.category.name,
                    totalQuestions = session.totalQuestions,
                    timeLimitMs = session.timeLimitMs,
                    readyCount = READY_FROM,
                )
            }
            // The session is open while the countdown runs; the question's clock has not started yet.
            for (n in READY_FROM downTo 1) {
                _state.update { it.copy(readyCount = n) }
                delay(READY_STEP_MS)
            }
            showQuestion(session.question, session.timeLimitMs)
        }
    }

    /** A choice was tapped, or [choiceId] null when the time ran out. Ignored unless a question is open. */
    fun answer(choiceId: Long?) {
        val s = _state.value
        if (s.phase != QuizPhase.Question || s.submitting) return
        val question = s.question ?: return
        val sid = sessionId ?: return
        timeoutJob?.cancel()
        timeoutJob = null
        _state.update { it.copy(submitting = true, pendingChoiceId = choiceId) }

        answerJob = viewModelScope.launch {
            // Never answer before the server has served the question (would be 409 question_not_served).
            currentJob?.join()
            val now = _state.value
            if (now.phase != QuizPhase.Question || now.question?.id != question.id) return@launch
            val result = repository.submitAnswer(sid, question.id, choiceId)
            val response = result.getOrNull()
            if (response != null) {
                onAnswered(question, choiceId, response)
            } else {
                recoverFromAnswerError(result.apiError, question)
            }
        }
    }

    /** "Tekrar dene" on the error screen: continue from the server's current question and remaining time. */
    fun resume() {
        if (sessionId == null) return start()
        cancelAllJobs()
        _state.update { it.copy(phase = QuizPhase.Loading, submitting = false, pendingChoiceId = null, error = null) }
        syncJob = viewModelScope.launch { syncCurrent(force = true) }
    }

    fun onNameChange(name: String) {
        val s = _state.value
        if (s.saving || s.finishResult != null) return
        _state.update {
            it.copy(playerName = name.take(PLAYER_NAME_MAX), nameCheck = null, nameServerError = null, finishError = null)
        }
    }

    /**
     * POST /finish/ with the trimmed name. A rejected name does not use up the single finish, so the user
     * can fix it and send again; a successful finish happens once (CLAUDE.md §5.3-6).
     */
    fun saveName() {
        val s = _state.value
        if (s.phase != QuizPhase.Finished || s.saving || s.finishResult != null) return
        val sid = sessionId ?: return
        val check = checkPlayerName(s.playerName)
        if (check != NameCheck.Ok) {
            _state.update { it.copy(nameCheck = check) }
            return
        }
        _state.update { it.copy(saving = true, nameCheck = null, nameServerError = null, finishError = null) }
        finishJob = viewModelScope.launch {
            val result = repository.finish(sid, s.playerName.trim())
            val finish = result.getOrNull()
            if (finish != null) {
                lastFinish.value = finish
                _state.update {
                    it.copy(saving = false, finishResult = finish, playerName = finish.playerName, openLeaderboard = true)
                }
            } else {
                val error = result.apiError ?: ApiError(ApiError.ERROR, "")
                _state.update {
                    if (error.code == ApiError.VALIDATION_ERROR) {
                        val message = error.message.ifBlank { error.fields?.get("player_name")?.firstOrNull().orEmpty() }
                        it.copy(saving = false, nameServerError = message)
                    } else {
                        it.copy(saving = false, finishError = error)
                    }
                }
            }
        }
    }

    fun onLeaderboardOpened() {
        _state.update { it.copy(openLeaderboard = false) }
    }

    fun onAppBackground() {
        wentToBackground = true
    }

    /** The server clock kept running while the app was in the background: resync. */
    fun onAppForeground() {
        if (!wentToBackground) return
        wentToBackground = false
        val phase = _state.value.phase
        val finalFeedback = phase == QuizPhase.Feedback && lastAnswer?.finished == true
        if ((phase == QuizPhase.Question || phase == QuizPhase.Feedback) && !finalFeedback) resume()
    }

    // ---- Flow ----

    private fun showQuestion(question: QuestionDto, budgetMs: Int) {
        val sid = sessionId ?: return
        timeoutJob?.cancel()
        feedbackJob?.cancel()
        _state.update {
            it.copy(
                phase = QuizPhase.Question,
                question = question,
                questionBudgetMs = budgetMs,
                questionToken = it.questionToken + 1,
                feedback = null,
                submitting = false,
                pendingChoiceId = null,
                error = null,
            )
        }
        startTimeout(budgetMs)
        val token = _state.value.questionToken

        // Start the server clock at the same moment the question appears.
        currentJob = viewModelScope.launch {
            val result = repository.current(sid)
            val current = result.getOrNull()
            if (current != null) {
                val s = _state.value
                if (s.phase == QuizPhase.Question && !s.submitting && s.questionToken == token) {
                    applyCurrent(current, force = false)
                }
            } else {
                when (result.apiError?.code) {
                    ApiError.ALREADY_FINISHED -> finishLocally()
                    ApiError.SESSION_EXPIRED, ApiError.NOT_FOUND -> setError(result.apiError)
                    // Anything else: the answer will fail and recover through syncCurrent().
                    else -> Unit
                }
            }
        }
    }

    private fun startTimeout(budgetMs: Int) {
        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            delay(budgetMs.toLong().coerceAtLeast(0))
            timeoutJob = null
            answer(null)
        }
    }

    private fun onAnswered(question: QuestionDto, choiceId: Long?, response: AnswerDto) {
        lastAnswer = response
        val record = AnswerRecord(
            questionId = question.id,
            position = question.position,
            choiceId = choiceId,
            isCorrect = response.isCorrect,
            timedOut = response.timedOut,
            correctChoiceId = response.correctChoiceId,
            scoreGained = response.scoreGained,
            elapsedMs = response.elapsedMs,
        )
        _state.update {
            it.copy(
                phase = QuizPhase.Feedback,
                answers = it.answers.filterNot { a -> a.questionId == question.id } + record,
                totalScore = response.totalScore,
                summary = response.summary ?: it.summary,
                submitting = false,
                pendingChoiceId = null,
                feedback = AnswerFeedback(
                    selectedChoiceId = choiceId,
                    correctChoiceId = response.correctChoiceId,
                    isCorrect = response.isCorrect,
                    timedOut = response.timedOut,
                    scoreGained = response.scoreGained,
                ),
            )
        }
        feedbackJob = viewModelScope.launch {
            delay(FEEDBACK_MS)
            advance()
        }
    }

    private fun advance() {
        val response = lastAnswer
        val next = response?.nextQuestion
        if (response == null || response.finished || next == null) {
            val summary = response?.summary
            if (summary != null) finishWith(summary) else finishLocally()
        } else {
            showQuestion(next, _state.value.timeLimitMs)
        }
    }

    private suspend fun recoverFromAnswerError(error: ApiError?, attempted: QuestionDto) {
        when (error?.code) {
            ApiError.ALREADY_FINISHED -> finishLocally()
            ApiError.NETWORK_ERROR, ApiError.WRONG_QUESTION, ApiError.QUESTION_NOT_SERVED ->
                syncCurrent(force = true, attempted = attempted)
            else -> setError(error)
        }
    }

    /**
     * GET /current/ and adopt the server's view. When [attempted] is no longer the server's question,
     * the answer reached the server but its response was lost: record it as unknown (0 points).
     */
    private suspend fun syncCurrent(force: Boolean, attempted: QuestionDto? = null) {
        val sid = sessionId ?: return start()
        val result = repository.current(sid)
        val current = result.getOrNull()
        if (current == null) {
            if (result.apiError?.code == ApiError.ALREADY_FINISHED) finishLocally() else setError(result.apiError)
            return
        }
        if (attempted != null && current.question.id != attempted.id) {
            recordLost(attempted)
        }
        applyCurrent(current, force)
    }

    private fun applyCurrent(current: CurrentDto, force: Boolean) {
        _state.update { it.copy(totalScore = current.totalScore) }
        val s = _state.value
        val changed = current.question.id != s.question?.id
        if (!changed && !force && current.remainingMs >= s.timeLimitMs - DRIFT_TOLERANCE_MS) return

        feedbackJob?.cancel()
        val budget = current.remainingMs.coerceAtLeast(0)
        _state.update {
            it.copy(
                phase = QuizPhase.Question,
                question = current.question,
                questionBudgetMs = budget,
                questionToken = it.questionToken + 1,
                feedback = null,
                submitting = false,
                pendingChoiceId = null,
                error = null,
            )
        }
        startTimeout(budget)
    }

    private fun recordLost(question: QuestionDto) {
        _state.update {
            if (it.answers.any { a -> a.questionId == question.id }) return@update it
            it.copy(
                answers = it.answers + AnswerRecord(
                    questionId = question.id,
                    position = question.position,
                    choiceId = null,
                    isCorrect = null,
                    timedOut = false,
                    correctChoiceId = null,
                    scoreGained = 0,
                    elapsedMs = null,
                ),
            )
        }
    }

    private fun finishWith(summary: SummaryDto) {
        cancelTimers()
        _state.update {
            it.copy(phase = QuizPhase.Finished, summary = summary, totalScore = summary.totalScore, submitting = false)
        }
    }

    /** Builds the summary from the answers we have (CLAUDE.md §7.4 already_finished). */
    private fun finishLocally() {
        val s = _state.value
        val summary = s.summary ?: run {
            val inTime = s.answers.mapNotNull { a -> a.elapsedMs.takeIf { a.isCorrect != null && !a.timedOut } }
            SummaryDto(
                totalScore = s.totalScore,
                correctCount = s.answers.count { it.isCorrect == true },
                totalQuestions = s.totalQuestions,
                averageElapsedMs = if (inTime.isEmpty()) null else inTime.average().roundToInt(),
            )
        }
        finishWith(summary)
    }

    private fun setError(error: ApiError?) {
        cancelTimers()
        _state.update {
            it.copy(
                phase = QuizPhase.Error,
                error = error ?: ApiError(ApiError.ERROR, ""),
                submitting = false,
                pendingChoiceId = null,
            )
        }
    }

    private fun cancelTimers() {
        timeoutJob?.cancel()
        feedbackJob?.cancel()
    }

    private fun cancelAllJobs() {
        listOf(startJob, currentJob, timeoutJob, answerJob, feedbackJob, syncJob, finishJob).forEach { it?.cancel() }
    }

    companion object {
        const val READY_FROM = 3
        const val READY_STEP_MS = 1000L
        const val FEEDBACK_MS = 800L
        /** A /current/ remaining time this much below the limit means our clock drifted: resync. */
        const val DRIFT_TOLERANCE_MS = 500

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as RapidQuizApp).container
                QuizViewModel(
                    repository = container.repository,
                    categorySlug = createSavedStateHandle().toRoute<Quiz>().slug,
                    lastFinish = container.lastFinish,
                )
            }
        }
    }
}
