package com.huseyink.rapidquiz.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.huseyink.rapidquiz.BuildConfig
import com.huseyink.rapidquiz.RapidQuizApp
import com.huseyink.rapidquiz.data.QuizRepository
import com.huseyink.rapidquiz.util.VersionStatus
import com.huseyink.rapidquiz.util.versionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Calls GET /config/ once at start-up (CLAUDE.md §9.1). Any failure is ignored silently:
 * the version check must never block playing.
 */
class VersionCheckViewModel(
    private val repository: QuizRepository,
    private val installedVersion: String,
) : ViewModel() {

    private val _status = MutableStateFlow(VersionStatus.UpToDate)
    val status: StateFlow<VersionStatus> = _status.asStateFlow()

    init {
        viewModelScope.launch {
            repository.config().onSuccess { config ->
                _status.value = versionStatus(installedVersion, config)
            }
        }
    }

    /** The "new version available" snackbar was shown; don't show it again. */
    fun availableNoticeShown() {
        if (_status.value == VersionStatus.UpdateAvailable) _status.value = VersionStatus.UpToDate
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                VersionCheckViewModel(
                    repository = (this[APPLICATION_KEY] as RapidQuizApp).container.repository,
                    installedVersion = BuildConfig.VERSION_NAME,
                )
            }
        }
    }
}
