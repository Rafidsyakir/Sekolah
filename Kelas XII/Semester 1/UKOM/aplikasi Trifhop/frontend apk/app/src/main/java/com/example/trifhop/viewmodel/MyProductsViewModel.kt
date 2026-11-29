package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MyProductsUiState(
    val isLoading: Boolean = false,
    val products: List<Product> = emptyList(),
    val error: String? = null
)

class MyProductsViewModel : ViewModel() {
    private val repository = ProductRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(MyProductsUiState())
    val state: StateFlow<MyProductsUiState> = _state.asStateFlow()

    fun load(token: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            repository.getMyProducts(token)
                .onSuccess { products ->
                    _state.value = MyProductsUiState(products = products)
                }
                .onFailure { error ->
                    _state.value = MyProductsUiState(
                        error = error.message ?: "Gagal memuat produk saya"
                    )
                }
        }
    }
}
