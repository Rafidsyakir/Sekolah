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
import okhttp3.MultipartBody
import okhttp3.RequestBody

data class SellItemUiState(
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val submittedProduct: Product? = null
)

class SellItemViewModel : ViewModel() {
    private val repository = ProductRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(SellItemUiState())
    val state: StateFlow<SellItemUiState> = _state.asStateFlow()

    fun submit(
        token: String,
        image: MultipartBody.Part,
        fields: Map<String, RequestBody>
    ) {
        viewModelScope.launch {
            _state.value = SellItemUiState(isSubmitting = true)
            repository.submitProduct(token, image, fields)
                .onSuccess { product ->
                    _state.value = SellItemUiState(submittedProduct = product)
                }
                .onFailure { error ->
                    _state.value = SellItemUiState(
                        error = error.message ?: "Produk gagal dikirim. Silakan coba lagi."
                    )
                }
        }
    }

    fun submitWithImages(
        token: String,
        mainImage: MultipartBody.Part,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ) {
        viewModelScope.launch {
            _state.value = SellItemUiState(isSubmitting = true)
            repository.submitProductWithImages(token, mainImage, additionalImages, fields)
                .onSuccess { product ->
                    _state.value = SellItemUiState(submittedProduct = product)
                }
                .onFailure { error ->
                    _state.value = SellItemUiState(
                        error = error.message ?: "Produk gagal dikirim. Silakan coba lagi."
                    )
                }
        }
    }

    fun reset() {
        _state.value = SellItemUiState()
    }
}
