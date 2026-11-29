package com.example.trifhop.data.repository

import com.example.trifhop.data.model.Wallet
import com.example.trifhop.data.model.WithdrawRequest
import com.example.trifhop.data.model.WithdrawResponse
import com.example.trifhop.data.network.ApiService

class WalletRepository(private val apiService: ApiService) {

    suspend fun getWallet(token: String): Result<Wallet> {
        return try {
            val response = apiService.getWallet("Bearer $token")
            if (response.isSuccessful && response.body()?.success == true) {
                val wallet = response.body()?.data
                if (wallet != null) {
                    Result.success(wallet)
                } else {
                    Result.failure(Exception("Data dompet kosong"))
                }
            } else {
                Result.failure(Exception(parseError(response.code(), response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun withdraw(
        token: String,
        amount: Double,
        bankName: String,
        accountNumber: String,
        accountName: String
    ): Result<WithdrawResponse> {
        return try {
            val response = apiService.withdrawWallet(
                token = "Bearer $token",
                request = WithdrawRequest(
                    amount = amount,
                    bankName = bankName,
                    accountNumber = accountNumber,
                    accountName = accountName
                )
            )

            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()!!)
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
                422 -> "Data penarikan tidak valid."
                500 -> "Terjadi kesalahan di server. Silakan coba lagi."
                else -> "Gagal memproses permintaan (HTTP $statusCode)."
            }
        }

        return try {
            val json = org.json.JSONObject(errorBody)
            when {
                json.has("message") && !json.isNull("message") -> json.getString("message")
                json.has("errors") && !json.isNull("errors") -> {
                    val errors = json.getJSONObject("errors")
                    val keys = errors.keys()
                    if (keys.hasNext()) {
                        val key = keys.next()
                        val value = errors.get(key)
                        if (value is org.json.JSONArray && value.length() > 0) {
                            value.getString(0)
                        } else {
                            value.toString()
                        }
                    } else {
                        "Data penarikan tidak valid."
                    }
                }
                else -> "Gagal memproses permintaan (HTTP $statusCode)."
            }
        } catch (_: Exception) {
            "Gagal memproses permintaan (HTTP $statusCode)."
        }
    }
}
