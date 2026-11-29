package com.example.trifhop.data.repository

import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.model.Category
import com.example.trifhop.data.model.Product
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ProductRepository(private val apiService: ApiService) {
    
    suspend fun getProducts(): Result<List<Product>> {
        return try {
            val response = apiService.getProducts()
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body.message ?: "Failed to load products"))
                }
            } else {
                Result.failure(Exception("Failed to load products"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getCategories(): Result<List<Category>> {
        return try {
            val response = apiService.getCategories()
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body.message ?: "Failed to load categories"))
                }
            } else {
                Result.failure(Exception("Failed to load categories"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Produk konsinyasi milik user yang login (termasuk yang masih pending).
     */
    suspend fun getMyProducts(token: String): Result<List<Product>> {
        return try {
            val response = apiService.getMyProducts("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Gagal memuat produk saya" }))
                }
            } else {
                Result.failure(Exception(parseError(response.code(), response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Kirim produk baru untuk dimoderasi admin.
     */
    suspend fun submitProduct(
        token: String,
        image: MultipartBody.Part,
        fields: Map<String, RequestBody>
    ): Result<Product> {
        return try {
            val response = apiService.submitProduct(
                token = "Bearer $token",
                image = image,
                fields = fields
            )

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Produk gagal dikirim" }))
                }
            } else {
                Result.failure(Exception(parseError(response.code(), response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Submit produk dengan multiple additional images
     */
    suspend fun submitProductWithImages(
        token: String,
        mainImage: MultipartBody.Part,
        additionalImages: List<MultipartBody.Part>,
        fields: Map<String, RequestBody>
    ): Result<Product> {
        return try {
            val response = apiService.submitProductWithImages(
                token = "Bearer $token",
                image = mainImage,
                additionalImages = additionalImages,
                fields = fields
            )

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.failure(Exception(body.message.ifBlank { "Produk gagal dikirim" }))
                }
            } else {
                Result.failure(Exception(parseError(response.code(), response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseError(statusCode: Int, errorBody: String?): String {
        if (errorBody.isNullOrBlank()) {
            return when (statusCode) {
                401 -> "Sesi login habis. Silakan login ulang."
                422 -> "Data produk belum lengkap atau tidak valid."
                413 -> "Ukuran foto terlalu besar. Maksimal 5 MB."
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
                        if (text.isNotBlank()) messages.add("• $key: $text")
                    }
                    if (messages.isNotEmpty()) messages.joinToString("\n") else "Validasi gagal."
                }
                json.has("message") && !json.isNull("message") -> json.getString("message")
                else -> "Gagal memproses permintaan (HTTP $statusCode)."
            }
        } catch (_: Exception) {
            "Gagal memproses permintaan (HTTP $statusCode)."
        }
    }
}
