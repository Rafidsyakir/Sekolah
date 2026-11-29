package com.example.trifhop.data.repository

import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.network.SellerStatsResponse
import com.example.trifhop.data.network.SellerProductsResponse
import com.example.trifhop.data.network.SellerOrdersResponse
import com.example.trifhop.data.network.SellerEarningsResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody

class SellerRepository(private val apiService: ApiService) {

    suspend fun getSellerStats(token: String): Result<com.example.trifhop.data.network.SellerStatsResponse> {
        return try {
            val response = apiService.getSellerStats(token = "Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Result.success(body)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Gagal memuat statistik" }))
                }
            } else {
                Result.failure(Exception("Gagal memuat statistik"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSellerProducts(
        token: String,
        status: String? = null,
        search: String? = null,
        page: Int = 1
    ): Result<com.example.trifhop.data.network.SellerProductsResponse> {
        return try {
            val response = apiService.getSellerProducts(
                token = "Bearer $token",
                status = status,
                search = search,
                page = page
            )
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Result.success(body)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Gagal memuat produk" }))
                }
            } else {
                Result.failure(Exception("Gagal memuat produk"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSellerOrders(
        token: String,
        status: String? = null,
        page: Int = 1
    ): Result<com.example.trifhop.data.network.SellerOrdersResponse> {
        return try {
            val response = apiService.getSellerOrders(
                token = "Bearer $token",
                status = status,
                page = page
            )
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Result.success(body)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Gagal memuat pesanan" }))
                }
            } else {
                Result.failure(Exception("Gagal memuat pesanan"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSellerEarnings(
        token: String,
        status: String? = null,
        page: Int = 1
    ): Result<com.example.trifhop.data.network.SellerEarningsResponse> {
        return try {
            val response = apiService.getSellerEarnings(
                token = "Bearer $token",
                status = status,
                page = page
            )
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Result.success(body)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Gagal memuat pendapatan" }))
                }
            } else {
                Result.failure(Exception("Gagal memuat pendapatan"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}