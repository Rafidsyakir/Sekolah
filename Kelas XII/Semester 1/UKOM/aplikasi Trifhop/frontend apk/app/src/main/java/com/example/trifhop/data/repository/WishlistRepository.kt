package com.example.trifhop.data.repository

import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.network.WishlistRequest
import com.example.trifhop.data.network.WishlistSyncRequest

class WishlistRepository(private val apiService: ApiService) {
    suspend fun get(token: String): Result<List<Product>> = runCatching {
        val response = apiService.getWishlist("Bearer $token")
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data ?: emptyList()
        } else {
            error(response.body()?.message ?: "Gagal memuat wishlist")
        }
    }

    suspend fun sync(token: String, productIds: List<Int>): Result<List<Product>> = runCatching {
        val response = apiService.syncWishlist(
            "Bearer $token",
            WishlistSyncRequest(productIds)
        )
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data ?: emptyList()
        } else {
            error(response.body()?.message ?: "Gagal sinkronisasi wishlist")
        }
    }

    suspend fun add(token: String, productId: Int): Result<Unit> = runCatching {
        val response = apiService.addWishlist("Bearer $token", WishlistRequest(productId))
        if (!response.isSuccessful || response.body()?.success != true) {
            error(response.body()?.message ?: "Gagal menambahkan wishlist")
        }
    }

    suspend fun remove(token: String, productId: Int): Result<Unit> = runCatching {
        val response = apiService.removeWishlist("Bearer $token", productId)
        if (!response.isSuccessful || response.body()?.success != true) {
            error(response.body()?.message ?: "Gagal menghapus wishlist")
        }
    }
}