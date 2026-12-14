package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.CaptchaChallengeData
import com.example.trifhop.data.repository.CaptchaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CaptchaUiState(
    val challenge: CaptchaChallengeData? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class CaptchaViewModel(
    private val repository: CaptchaRepository = CaptchaRepository()
) : ViewModel() {
    private val _state = MutableStateFlow(CaptchaUiState(isLoading = true))
    val state: StateFlow<CaptchaUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.fetch()
                .onSuccess { challenge ->
                    _state.value = CaptchaUiState(challenge = challenge, isLoading = false)
                }
                .onFailure { error ->
                    _state.value = CaptchaUiState(
                        challenge = null,
                        isLoading = false,
                        error = error.message ?: "Gagal memuat captcha."
                    )
                }
        }
    }
}
