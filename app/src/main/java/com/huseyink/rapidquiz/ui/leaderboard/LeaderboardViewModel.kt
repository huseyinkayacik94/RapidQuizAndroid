package com.huseyink.rapidquiz.ui.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.huseyink.rapidquiz.RapidQuizApp
import com.huseyink.rapidquiz.data.EntryDto
import com.huseyink.rapidquiz.data.FinishDto
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.components.toLoadState
import com.huseyink.rapidquiz.ui.navigation.Leaderboard
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One tab: [slug] null is "Tümü". */
data class LeaderboardTab(val slug: String?, val name: String?)

data class LeaderboardUiState(
    /** Category tabs from the API, without "Tümü" (the screen adds it first). */
    val categoryTabs: List<LeaderboardTab> = emptyList(),
    val selectedSlug: String? = null,
    val list: LoadState<List<EntryDto>> = LoadState.Loading,
    /** Pull-to-refresh in progress; the current list stays visible meanwhile. */
    val refreshing: Boolean = false,
    /** Set when opened right after saving a score: the "Top 10'dasın" card on top. */
    val mine: FinishDto? = null,
)

class LeaderboardViewModel(
    private val repository: QuizRepository,
    initialCategory: String?,
    /** The /finish/ response when opened with `mine = true` (its category is the initial tab). */
    mine: FinishDto? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(LeaderboardUiState(selectedSlug = initialCategory, mine = mine))

    /** The player's own row from /finish/, used to highlight it again in lists loaded later. */
    private val myEntry: EntryDto? = mine?.leaderboard?.firstOrNull { it.isYou }
    val state: StateFlow<LeaderboardUiState> = _state.asStateFlow()

    private var listJob: Job? = null

    init {
        loadTabs()
        if (mine != null && mine.category == initialCategory) {
            // The finish response already holds this category's Top 10: no extra request (CLAUDE.md §5.3-6).
            _state.update { it.copy(list = LoadState.Content(mine.leaderboard)) }
        } else {
            loadList(showLoading = true)
        }
    }

    fun select(slug: String?) {
        if (slug == _state.value.selectedSlug) return
        _state.update { it.copy(selectedSlug = slug) }
        loadList(showLoading = true)
    }

    fun retry() {
        if (_state.value.categoryTabs.isEmpty()) loadTabs()
        loadList(showLoading = true)
    }

    fun refresh() {
        if (_state.value.categoryTabs.isEmpty()) loadTabs()
        loadList(showLoading = false)
    }

    /** Tabs are optional: if categories fail, only "Tümü" (and the selected category) is shown. */
    private fun loadTabs() {
        viewModelScope.launch {
            repository.categories().onSuccess { categories ->
                _state.update { state ->
                    state.copy(categoryTabs = categories.map { LeaderboardTab(it.slug, it.name) })
                }
            }
        }
    }

    private fun loadList(showLoading: Boolean) {
        listJob?.cancel()
        val slug = _state.value.selectedSlug
        _state.update {
            if (showLoading) it.copy(list = LoadState.Loading, refreshing = false) else it.copy(refreshing = true)
        }
        listJob = viewModelScope.launch {
            val result = repository.leaderboard(slug).map { it.leaderboard.markYou() }
            _state.update { it.copy(list = result.toLoadState(), refreshing = false) }
        }
    }

    /** /leaderboard/ has no `is_you`: find the saved row again by name, score and finish time. */
    private fun List<EntryDto>.markYou(): List<EntryDto> {
        val me = myEntry ?: return this
        return map {
            if (it.playerName == me.playerName && it.score == me.score && it.finishedAt == me.finishedAt) {
                it.copy(isYou = true)
            } else {
                it
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val route = createSavedStateHandle().toRoute<Leaderboard>()
                val container = (this[APPLICATION_KEY] as RapidQuizApp).container
                LeaderboardViewModel(
                    repository = container.repository,
                    initialCategory = route.category,
                    mine = if (route.mine) container.lastFinish.value?.takeIf { it.category == route.category } else null,
                )
            }
        }
    }
}
