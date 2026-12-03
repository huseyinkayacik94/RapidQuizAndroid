package com.huseyink.rapidquiz.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.huseyink.rapidquiz.RapidQuizApp
import com.huseyink.rapidquiz.data.CategoryDto
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.ui.components.LoadState
import com.huseyink.rapidquiz.ui.components.toLoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CategoriesViewModel(private val repository: QuizRepository) : ViewModel() {

    private val _state = MutableStateFlow<LoadState<List<CategoryDto>>>(LoadState.Loading)
    val state: StateFlow<LoadState<List<CategoryDto>>> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Loads the categories in the order the server sends them. Also used by "Tekrar dene". */
    fun load() {
        loadJob?.cancel()
        _state.value = LoadState.Loading
        loadJob = viewModelScope.launch {
            _state.value = repository.categories().toLoadState()
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                CategoriesViewModel((this[APPLICATION_KEY] as RapidQuizApp).container.repository)
            }
        }
    }
}
