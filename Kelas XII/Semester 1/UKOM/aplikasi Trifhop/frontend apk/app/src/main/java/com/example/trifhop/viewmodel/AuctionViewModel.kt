package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.network.Address
import com.example.trifhop.data.model.Auction
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.AuctionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuctionListUiState(
    val auctions: List<Auction> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedStatus: String = "active"
)

data class AuctionDetailUiState(
    val auction: Auction? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isLoadingAddresses: Boolean = false,
    val addresses: List<Address> = emptyList(),
    val error: String? = null,
    val message: String? = null
)

data class MyAuctionsUiState(
    val myAuctions: List<Auction> = emptyList(),
    val myBids: List<Auction> = emptyList(),
    val watchedAuctions: List<Auction> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val cancellingId: Int? = null,
    val relistingId: Int? = null,
    val message: String? = null
)

class AuctionViewModel : ViewModel() {
    private val repository = AuctionRepository(RetrofitClient.apiService)

    private val _listState = MutableStateFlow(AuctionListUiState())
    val listState: StateFlow<AuctionListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(AuctionDetailUiState())
    val detailState: StateFlow<AuctionDetailUiState> = _detailState.asStateFlow()

    private val _myState = MutableStateFlow(MyAuctionsUiState())
    val myState: StateFlow<MyAuctionsUiState> = _myState.asStateFlow()

    fun loadAuctions(
        status: String = "active",
        categoryId: Int? = null,
        search: String? = null,
        token: String? = null,
        force: Boolean = false
    ) {
        if (_listState.value.isLoading && !force) return
        viewModelScope.launch {
            _listState.value = _listState.value.copy(isLoading = true, error = null, selectedStatus = status)
            repository.getAuctions(
                status = status,
                categoryId = categoryId,
                search = search?.takeIf { it.isNotBlank() },
                token = token
            ).onSuccess { auctions ->
                _listState.value = AuctionListUiState(
                    auctions = auctions,
                    isLoading = false,
                    selectedStatus = status
                )
            }.onFailure { error ->
                _listState.value = _listState.value.copy(
                    isLoading = false,
                    error = error.message ?: "Gagal memuat lelang."
                )
            }
        }
    }

    fun loadDetail(auctionId: Int, token: String?, showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading) {
                _detailState.value = _detailState.value.copy(isLoading = true, error = null)
            }
            repository.getAuctionDetail(auctionId, token)
                .onSuccess { auction ->
                    _detailState.value = _detailState.value.copy(
                        auction = auction,
                        isLoading = false,
                        error = null
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Gagal memuat detail lelang."
                    )
                }
        }
    }


    fun loadAddresses(token: String) {
        if (_detailState.value.isLoadingAddresses) return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isLoadingAddresses = true)
            repository.getAddresses(token)
                .onSuccess { addresses ->
                    _detailState.value = _detailState.value.copy(
                        addresses = addresses,
                        isLoadingAddresses = false
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isLoadingAddresses = false,
                        message = error.message ?: "Gagal memuat alamat."
                    )
                }
        }
    }

    fun updateShippingAddress(token: String, auctionId: Int, addressId: Int) {
        if (_detailState.value.isSubmitting) return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isSubmitting = true, message = null)
            repository.updateShippingAddress(token, auctionId, addressId)
                .onSuccess { auction ->
                    _detailState.value = _detailState.value.copy(
                        auction = auction,
                        isSubmitting = false,
                        message = "Alamat pengiriman lelang berhasil diperbarui."
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isSubmitting = false,
                        message = error.message ?: "Gagal memperbarui alamat."
                    )
                }
        }
    }

    fun placeBid(token: String, auctionId: Int, amount: Long) {
        if (_detailState.value.isSubmitting) return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isSubmitting = true, message = null)
            repository.placeBid(token, auctionId, amount)
                .onSuccess { auction ->
                    _detailState.value = _detailState.value.copy(
                        auction = auction,
                        isSubmitting = false,
                        message = "Bid kamu berhasil dipasang."
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isSubmitting = false,
                        message = error.message ?: "Bid gagal dipasang."
                    )
                }
        }
    }

    fun buyout(token: String, auctionId: Int) {
        if (_detailState.value.isSubmitting) return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isSubmitting = true, message = null)
            repository.buyout(token, auctionId)
                .onSuccess { auction ->
                    _detailState.value = _detailState.value.copy(
                        auction = auction,
                        isSubmitting = false,
                        message = "Beli langsung berhasil. Pesananmu sudah dibuat."
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isSubmitting = false,
                        message = error.message ?: "Beli langsung gagal."
                    )
                }
        }
    }

    fun toggleWatch(token: String, auctionId: Int) {
        viewModelScope.launch {
            repository.toggleWatch(token, auctionId)
                .onSuccess { watching ->
                    val current = _detailState.value.auction
                    _detailState.value = _detailState.value.copy(
                        auction = current?.copy(isWatching = watching),
                        message = if (watching) "Lelang ditambahkan ke pantauan." else "Pemantauan dilepas."
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        message = error.message ?: "Gagal memperbarui pantauan."
                    )
                }
        }
    }

    fun relistFromDetail(token: String, auctionId: Int) {
        if (_detailState.value.isSubmitting) return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(isSubmitting = true, message = null)
            repository.relistAuction(token, auctionId)
                .onSuccess { auction ->
                    _detailState.value = _detailState.value.copy(
                        auction = auction,
                        isSubmitting = false,
                        message = "Lelang berhasil ditayangkan ulang."
                    )
                }
                .onFailure { error ->
                    _detailState.value = _detailState.value.copy(
                        isSubmitting = false,
                        message = error.message ?: "Lelang gagal ditayangkan ulang."
                    )
                }
        }
    }

    fun loadMyAuctions(token: String) {
        viewModelScope.launch {
            _myState.value = _myState.value.copy(isLoading = true, error = null)
            val myAuctions = repository.getMyAuctions(token)
            val myBids = repository.getMyBids(token)
            val watched = repository.getMyWatchedAuctions(token)
            if (myAuctions.isFailure && myBids.isFailure && watched.isFailure) {
                _myState.value = _myState.value.copy(
                    isLoading = false,
                    error = myAuctions.exceptionOrNull()?.message ?: "Gagal memuat lelang."
                )
            } else {
                _myState.value = MyAuctionsUiState(
                    myAuctions = myAuctions.getOrDefault(emptyList()),
                    myBids = myBids.getOrDefault(emptyList()),
                    watchedAuctions = watched.getOrDefault(emptyList()),
                    isLoading = false
                )
            }
        }
    }

    fun cancelAuction(token: String, auctionId: Int) {
        if (_myState.value.cancellingId != null) return
        viewModelScope.launch {
            _myState.value = _myState.value.copy(cancellingId = auctionId, message = null)
            repository.cancelAuction(token, auctionId)
                .onSuccess {
                    _myState.value = _myState.value.copy(
                        myAuctions = _myState.value.myAuctions.filterNot { it.id == auctionId },
                        cancellingId = null,
                        message = "Lelang dibatalkan."
                    )
                }
                .onFailure { error ->
                    _myState.value = _myState.value.copy(
                        cancellingId = null,
                        message = error.message ?: "Lelang gagal dibatalkan."
                    )
                }
        }
    }

    fun relistAuction(token: String, auctionId: Int) {
        if (_myState.value.relistingId != null) return
        viewModelScope.launch {
            _myState.value = _myState.value.copy(relistingId = auctionId, message = null)
            repository.relistAuction(token, auctionId)
                .onSuccess { auction ->
                    _myState.value = _myState.value.copy(
                        myAuctions = _myState.value.myAuctions.map { if (it.id == auction.id) auction else it },
                        relistingId = null,
                        message = "Lelang berhasil ditayangkan ulang."
                    )
                }
                .onFailure { error ->
                    _myState.value = _myState.value.copy(
                        relistingId = null,
                        message = error.message ?: "Lelang gagal ditayangkan ulang."
                    )
                }
        }
    }

    fun clearMyMessage() {
        _myState.value = _myState.value.copy(message = null)
    }

    fun clearDetailMessage() {
        _detailState.value = _detailState.value.copy(message = null)
    }

    fun clearDetail() {
        _detailState.value = AuctionDetailUiState()
    }
}