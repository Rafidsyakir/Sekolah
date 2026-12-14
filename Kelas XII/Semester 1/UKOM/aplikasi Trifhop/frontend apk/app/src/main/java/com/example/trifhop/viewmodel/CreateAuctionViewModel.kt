package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.Auction
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.AuctionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import okhttp3.RequestBody

data class CreateAuctionUiState(
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val createdAuction: Auction? = null
)

class CreateAuctionViewModel : ViewModel() {
    private val repository = AuctionRepository(RetrofitClient.apiService)
    private val _state = MutableStateFlow(CreateAuctionUiState())
    val state: StateFlow<CreateAuctionUiState> = _state.asStateFlow()

    fun submit(
        token: String,
        mainImage: MultipartBody.Part,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ) {
        if (_state.value.isSubmitting) return
        viewModelScope.launch {
            _state.value = CreateAuctionUiState(isSubmitting = true)
            repository.createAuction(token, mainImage, additionalImages, fields)
                .onSuccess { auction ->
                    _state.value = CreateAuctionUiState(createdAuction = auction)
                }
                .onFailure { error ->
                    _state.value = CreateAuctionUiState(
                        error = error.message ?: "Lelang gagal dikirim. Silakan coba lagi."
                    )
                }
        }
    }

    fun update(
        token: String,
        auctionId: Int,
        mainImage: MultipartBody.Part?,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ) {
        if (_state.value.isSubmitting) return
        viewModelScope.launch {
            _state.value = CreateAuctionUiState(isSubmitting = true)
            repository.resubmitAuction(token, auctionId, mainImage, additionalImages, fields)
                .onSuccess { auction ->
                    _state.value = CreateAuctionUiState(createdAuction = auction)
                }
                .onFailure { error ->
                    _state.value = CreateAuctionUiState(
                        error = error.message ?: "Perbaikan lelang gagal dikirim. Silakan coba lagi."
                    )
                }
        }
    }

    fun reset() {
        _state.value = CreateAuctionUiState()
    }
}