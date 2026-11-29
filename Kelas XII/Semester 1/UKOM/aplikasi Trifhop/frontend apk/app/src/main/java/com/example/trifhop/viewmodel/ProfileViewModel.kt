package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.User
import com.example.trifhop.data.model.Wallet
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.ProfileRepository
import com.example.trifhop.data.repository.WalletRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val wallet: Wallet? = null,
    val error: String? = null
)

class ProfileViewModel : ViewModel() {
    private val profileRepository = ProfileRepository(RetrofitClient.apiService)
    private val walletRepository = WalletRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun load(token: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            val profileDeferred = async { profileRepository.getProfile(token) }
            val walletDeferred = async { walletRepository.getWallet(token) }

            val profileResult = profileDeferred.await()
            val walletResult = walletDeferred.await()

            val user = profileResult.getOrNull()
            val wallet = walletResult.getOrNull()

            if (user == null && wallet == null) {
                _state.value = ProfileUiState(
                    isLoading = false,
                    error = profileResult.exceptionOrNull()?.message
                        ?: walletResult.exceptionOrNull()?.message
                        ?: "Gagal memuat profil"
                )
                return@launch
            }

            _state.value = ProfileUiState(
                isLoading = false,
                user = user,
                wallet = wallet,
                error = null
            )
        }
    }
}
