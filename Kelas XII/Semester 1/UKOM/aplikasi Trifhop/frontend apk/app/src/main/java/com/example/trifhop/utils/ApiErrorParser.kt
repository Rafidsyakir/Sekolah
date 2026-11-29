package com.example.trifhop.utils

import com.example.trifhop.data.model.ErrorResponse
import com.google.gson.Gson
import retrofit2.Response

/**
 * Hasil parsing pesan error dari response API Laravel.
 *
 * @param message pesan yang siap ditampilkan ke user
 * @param retryAfterSeconds detik tunggu (dari field `retry_after`) bila ada,
 *        misalnya pada response 429 (rate limit / cooldown kirim ulang OTP).
 */
data class ParsedApiError(
    val message: String,
    val retryAfterSeconds: Int? = null
)

/**
 * Helper untuk menampilkan pesan error API dengan rapi.
 *
 * Response error Laravel umumnya berbentuk:
 * { "success": false, "message": "...", "errors": { "email": ["..."] } }
 */
object ApiErrorParser {

    private val gson = Gson()

    fun parse(response: Response<*>, fallback: String): ParsedApiError {
        val rawBody = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }

        var message: String? = null
        var retryAfter: Int? = null

        if (!rawBody.isNullOrBlank()) {
            try {
                val error = gson.fromJson(rawBody, ErrorResponse::class.java)
                val firstFieldError = error?.errors?.values?.firstOrNull()?.firstOrNull()
                message = firstFieldError ?: error?.message
                retryAfter = error?.retryAfter
            } catch (_: Exception) {
                // Biarkan memakai pesan fallback di bawah.
            }
        }

        if (message.isNullOrBlank()) {
            message = when (response.code()) {
                401 -> "Email atau kata sandi tidak sesuai."
                403 -> "Akses ditolak."
                404 -> "Data tidak ditemukan."
                422 -> fallback
                429 -> "Terlalu banyak permintaan. Silakan coba lagi sebentar lagi."
                in 500..599 -> "Terjadi masalah pada server. Silakan coba lagi."
                else -> "$fallback (kode ${response.code()})"
            }
        }

        return ParsedApiError(message = message, retryAfterSeconds = retryAfter)
    }
}
