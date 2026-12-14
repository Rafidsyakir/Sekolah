package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.ProductRepository
import com.example.trifhop.utils.ApiErrorParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

data class MyProductsUiState(
    val isLoading: Boolean = false,
    val products: List<Product> = emptyList(),
    val error: String? = null,
    val isSubmitting: Boolean = false,
    val submitMessage: String? = null,
    val submitError: String? = null
)

class MyProductsViewModel : ViewModel() {
    private val repository = ProductRepository(RetrofitClient.apiService)

    private val _state = MutableStateFlow(MyProductsUiState())
    val state: StateFlow<MyProductsUiState> = _state.asStateFlow()

    fun load(token: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.getMyProducts(token)
                .onSuccess { products ->
                    _state.update { it.copy(isLoading = false, products = products, error = null) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isLoading = false, error = error.message ?: "Gagal memuat produk saya")
                    }
                }
        }
    }

    /**
     * Kirim ulang produk yang ditolak. Foto lama dipertahankan server; seller
     * cukup memperbaiki teks/harga/stok/berat. Setelah sukses status kembali
     * pending_review sehingga admin menerima notifikasi moderasi.
     */
    fun resubmit(
        token: String,
        productId: Int,
        fields: Map<String, String>,
        imagePart: MultipartBody.Part? = null
    ) {
        if (_state.value.isSubmitting) return

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, submitError = null, submitMessage = null) }
            val body = fields.mapValues { (_, value) ->
                value.toRequestBody("text/plain".toMediaTypeOrNull())
            }

            val result = runCatching {
                RetrofitClient.apiService.resubmitProduct(
                    token = "Bearer $token",
                    productId = productId,
                    image = imagePart,
                    additionalImages = emptyList(),
                    fields = body
                )
            }

            val response = result.getOrNull()
            val bodyResponse = response?.body()
            if (response?.isSuccessful == true && bodyResponse?.success == true) {
                _state.update {
                    it.copy(
                        isSubmitting = false,
                        submitMessage = bodyResponse.message.ifBlank {
                            "Perbaikan terkirim dan menunggu moderasi ulang."
                        },
                        submitError = null
                    )
                }
                load(token)
            } else {
                val message = if (response != null) {
                    ApiErrorParser.parse(response, "Gagal mengirim ulang produk.").message
                } else {
                    result.exceptionOrNull()?.localizedMessage ?: "Koneksi ke server gagal."
                }
                _state.update { it.copy(isSubmitting = false, submitError = message) }
            }
        }
    }

    fun clearSubmitState() {
        _state.update { it.copy(submitError = null, submitMessage = null) }
    }
}
