package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.network.SellerStatsResponse
import com.example.trifhop.data.network.SellerProductsResponse
import com.example.trifhop.data.network.SellerOrdersResponse
import com.example.trifhop.data.network.SellerEarningsResponse
import com.example.trifhop.data.repository.SellerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.trifhop.data.network.RetrofitClient

data class SellerDashboardUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val stats: SellerStatsResponse? = null,
    val products: SellerProductsResponse? = null,
    val orders: SellerOrdersResponse? = null,
    val earnings: SellerEarningsResponse? = null,
    val selectedTab: Int = 0 // 0=Overview, 1=Produk, 2=Pesanan, 3=Pendapatan
)

class SellerDashboardViewModel : ViewModel() {
    private val repository = SellerRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(SellerDashboardUiState())
    val state: StateFlow<SellerDashboardUiState> = _state.asStateFlow()

    fun loadStats(token: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getSellerStats(token)
                .onSuccess { response ->
                    _state.value = _state.value.copy(isLoading = false, stats = response)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat statistik"
                    )
                }
        }
    }

    fun loadProducts(token: String, status: String? = null, search: String? = null, page: Int = 1) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getSellerProducts(token, status, search, page)
                .onSuccess { response ->
                    _state.value = _state.value.copy(isLoading = false, products = response)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat produk"
                    )
                }
        }
    }

    fun loadOrders(token: String, status: String? = null, page: Int = 1) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getSellerOrders(token, status, page)
                .onSuccess { response ->
                    _state.value = _state.value.copy(isLoading = false, orders = response)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat pesanan"
                    )
                }
        }
    }

    fun loadEarnings(token: String, status: String? = null, page: Int = 1) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getSellerEarnings(token, status, page)
                .onSuccess { response ->
                    _state.value = _state.value.copy(isLoading = false, earnings = response)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat pendapatan"
                    )
                }
        }
    }

    fun setSelectedTab(tab: Int) {
        _state.value = _state.value.copy(selectedTab = tab)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}