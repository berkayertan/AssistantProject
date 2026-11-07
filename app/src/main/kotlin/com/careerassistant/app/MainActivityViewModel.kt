package com.careerassistant.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.usecase.ObserveUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    observeUserPreferences: ObserveUserPreferencesUseCase,
) : ViewModel() {

    val uiState: StateFlow<MainActivityUiState> = observeUserPreferences()
        .map { MainActivityUiState.Ready(themePreference = it.themePreference) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainActivityUiState.Loading,
        )
}

sealed interface MainActivityUiState {
    /** Preferences are not read yet; the splash screen stays up to avoid a theme flash. */
    data object Loading : MainActivityUiState

    data class Ready(val themePreference: ThemePreference) : MainActivityUiState
}

/** Resolves the effective dark-theme flag for the current preference. */
fun MainActivityUiState.shouldUseDarkTheme(isSystemDark: Boolean): Boolean = when (this) {
    MainActivityUiState.Loading -> isSystemDark
    is MainActivityUiState.Ready -> when (themePreference) {
        ThemePreference.System -> isSystemDark
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
}
