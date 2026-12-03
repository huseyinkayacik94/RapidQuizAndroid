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
)

class LeaderboardViewModel(
    private val repository: QuizRepository,
    initialCategory: String?,
) : ViewModel() {

    private val _state = MutableStateFlow(LeaderboardUiState(selectedSlug = initialCategory))
    val state: StateFlow<LeaderboardUiState> = _state.asStateFlow()

    private var listJob: Job? = null

    init {
        loadTabs()
        loadList(showLoading = true)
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
            val result = repository.leaderboard(slug).map { it.leaderboard }
            _state.update { it.copy(list = result.toLoadState(), refreshing = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val route = createSavedStateHandle().toRoute<Leaderboard>()
                LeaderboardViewModel(
                    repository = (this[APPLICATION_KEY] as RapidQuizApp).container.repository,
                    initialCategory = route.category,
                )
            }
        }
    }
}
