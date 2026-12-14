package com.example.trifhop.data.repository

import com.example.trifhop.data.model.CaptchaChallengeData
import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.utils.ApiErrorParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CaptchaRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    suspend fun fetch(): Result<CaptchaChallengeData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getCaptcha()
            val body = response.body()
            val data = body?.data

            if (response.isSuccessful && body?.success == true && data != null) {
                Result.success(data)
            } else {
                val message = if (response.isSuccessful) {
                    body?.message ?: "Gagal memuat captcha."
                } else {
                    ApiErrorParser.parse(response, "Gagal memuat captcha.").message
                }
                Result.failure(IllegalStateException(message))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Tidak dapat memuat captcha. Periksa koneksi."))
        }
    }
}
