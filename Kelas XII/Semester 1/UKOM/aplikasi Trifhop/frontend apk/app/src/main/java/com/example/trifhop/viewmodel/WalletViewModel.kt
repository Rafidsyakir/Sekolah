package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.Wallet
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WalletUiState(
    val isLoading: Boolean = false,
    val isWithdrawing: Boolean = false,
    val wallet: Wallet? = null,
    val error: String? = null,
    val withdrawSuccess: String? = null
)

class WalletViewModel : ViewModel() {
    private val repository = WalletRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(WalletUiState())
    val state: StateFlow<WalletUiState> = _state.asStateFlow()

    fun load(token: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getWallet(token)
                .onSuccess { wallet ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        wallet = wallet,
                        error = null
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat dompet"
                    )
                }
        }
    }

    fun withdraw(
        token: String,
        amount: Double,
        bankName: String,
        accountNumber: String,
        accountName: String
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isWithdrawing = true, error = null, withdrawSuccess = null)
            repository.withdraw(token, amount, bankName, accountNumber, accountName)
                .onSuccess { response ->
                    val updatedWallet = response.data?.wallet
                    _state.value = _state.value.copy(
                        isWithdrawing = false,
                        wallet = updatedWallet ?: _state.value.wallet,
                        withdrawSuccess = response.message.ifBlank { "Penarikan berhasil diproses." }
                    )
                    // Refresh ledger so the new debit entry appears immediately.
                    load(token)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isWithdrawing = false,
                        error = error.message ?: "Penarikan gagal diproses"
                    )
                }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(error = null, withdrawSuccess = null)
    }
}
