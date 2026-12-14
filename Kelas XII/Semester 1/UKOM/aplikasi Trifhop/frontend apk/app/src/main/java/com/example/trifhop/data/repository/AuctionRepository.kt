package com.example.trifhop.data.repository

import com.example.trifhop.data.network.Address
import com.example.trifhop.data.model.Auction
import com.example.trifhop.data.model.AuctionAddressRequest
import com.example.trifhop.data.model.AuctionBidRequest
import com.example.trifhop.data.network.ApiService
import kotlinx.coroutines.delay
import okhttp3.MultipartBody
import okhttp3.RequestBody

class AuctionRepository(private val apiService: ApiService) {

    suspend fun getAuctions(
        status: String? = null,
        categoryId: Int? = null,
        sellerId: Int? = null,
        search: String? = null,
        token: String? = null
    ): Result<List<Auction>> {
        var lastError: Exception? = null
        // Respons JSON bisa terpotong saat koneksi tidak stabil. Ulangi sekali
        // sebelum menampilkan error agar daftar lelang tidak gagal permanen.
        repeat(2) { attempt ->
            try {
                val response = apiService.getAuctions(
                    status = status,
                    categoryId = categoryId,
                    sellerId = sellerId,
                    search = search,
                    token = bearer(token)
                )
                val body = response.body()
                if (response.isSuccessful && body != null && body.success) {
                    return Result.success(body.data)
                }
                return Result.failure(
                    Exception(
                        body?.message?.takeIf { it.isNotBlank() }
                            ?: parseError(response.code(), response.errorBody()?.string())
                    )
                )
            } catch (e: Exception) {
                lastError = e
                if (attempt == 0) delay(350)
            }
        }
        val message = lastError?.message.orEmpty()
        val friendly = if (message.contains("End of input") || lastError is com.google.gson.JsonSyntaxException) {
            "Koneksi ke server terputus. Periksa jaringan lalu coba lagi."
        } else {
            message.ifBlank { "Gagal memuat daftar lelang." }
        }
        return Result.failure(Exception(friendly))
    }

    suspend fun getAuctionDetail(auctionId: Int, token: String? = null): Result<Auction> = try {
        val response = apiService.getAuctionDetail(auctionId, bearer(token))
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getAddresses(token: String): Result<List<Address>> = try {
        val response = apiService.getAddresses(bearer(token)!!)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateShippingAddress(token: String, auctionId: Int, addressId: Int): Result<Auction> = try {
        val response = apiService.updateAuctionShippingAddress(bearer(token)!!, auctionId, AuctionAddressRequest(addressId))
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun placeBid(token: String, auctionId: Int, amount: Long): Result<Auction> = try {
        val response = apiService.placeBid(bearer(token)!!, auctionId, AuctionBidRequest(amount))
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun buyout(token: String, auctionId: Int): Result<Auction> = try {
        val response = apiService.buyoutAuction(bearer(token)!!, auctionId)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleWatch(token: String, auctionId: Int): Result<Boolean> = try {
        val response = apiService.toggleAuctionWatch(bearer(token)!!, auctionId)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(body.data?.isWatching == true)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getMyAuctions(token: String): Result<List<Auction>> = try {
        val response = apiService.getMyAuctions(bearer(token)!!)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getMyBids(token: String): Result<List<Auction>> = try {
        val response = apiService.getMyAuctionBids(bearer(token)!!)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun cancelAuction(token: String, auctionId: Int): Result<Unit> = try {
        val response = apiService.cancelAuction(bearer(token)!!, auctionId)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(Unit)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getMyWatchedAuctions(token: String): Result<List<Auction>> = try {
        val response = apiService.getMyWatchedAuctions(bearer(token)!!)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun relistAuction(token: String, auctionId: Int): Result<Auction> = try {
        val response = apiService.relistAuction(bearer(token)!!, auctionId)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun resubmitAuction(
        token: String,
        auctionId: Int,
        mainImage: MultipartBody.Part?,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ): Result<Auction> = try {
        val response = apiService.resubmitAuction(bearer(token)!!, auctionId, mainImage, additionalImages, fields)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createAuction(
        token: String,
        mainImage: MultipartBody.Part,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ): Result<Auction> = try {
        val response = apiService.createAuction(bearer(token)!!, mainImage, additionalImages, fields)
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            Result.success(body.data)
        } else {
            Result.failure(Exception(body?.message?.takeIf { it.isNotBlank() } ?: parseError(response.code(), response.errorBody()?.string())))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun bearer(token: String?): String? = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }

    private fun parseError(statusCode: Int, errorBody: String?): String {
        if (errorBody.isNullOrBlank()) {
            return when (statusCode) {
                401 -> "Sesi login habis. Silakan login ulang."
                422 -> "Data belum lengkap atau tidak valid."
                500 -> "Terjadi kesalahan di server. Silakan coba lagi."
                else -> "Gagal memproses permintaan (HTTP $statusCode)."
            }
        }
        return try {
            val json = org.json.JSONObject(errorBody)
            when {
                json.has("errors") && !json.isNull("errors") -> {
                    val errors = json.getJSONObject("errors")
                    val messages = mutableListOf<String>()
                    val keys = errors.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = errors.get(key)
                        val text = when (value) {
                            is org.json.JSONArray -> if (value.length() > 0) value.getString(0) else ""
                            else -> value.toString()
                        }
                        if (text.isNotBlank()) messages.add(text)
                    }
                    messages.firstOrNull() ?: json.optString("message", "Validasi gagal.")
                }
                json.has("message") && !json.isNull("message") -> json.getString("message")
                else -> "Gagal memproses permintaan (HTTP $statusCode)."
            }
        } catch (_: Exception) {
            "Gagal memproses permintaan (HTTP $statusCode)."
        }
    }
}