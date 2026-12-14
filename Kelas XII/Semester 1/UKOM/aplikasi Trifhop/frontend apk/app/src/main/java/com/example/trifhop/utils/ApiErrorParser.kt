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
 * @param fieldErrors pesan pertama per field agar form bisa menandai input.
 */
data class ParsedApiError(
    val message: String,
    val retryAfterSeconds: Int? = null,
    val fieldErrors: Map<String, String> = emptyMap()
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
        var fieldErrors: Map<String, String> = emptyMap()

        if (!rawBody.isNullOrBlank()) {
            try {
                val error = gson.fromJson(rawBody, ErrorResponse::class.java)
                fieldErrors = error?.errors.orEmpty()
                    .mapValues { (_, messages) -> messages.firstOrNull().orEmpty() }
                    .filterValues { it.isNotBlank() }
                val firstFieldError = fieldErrors.values.firstOrNull()
                message = firstFieldError ?: error?.message
                retryAfter = error?.retryAfter
            } catch (_: Exception) {
                // Biarkan memakai pesan fallback di bawah.
            }
        }

        if (message.isNullOrBlank()) {
            message = when (response.code()) {
                401 -> "Sesi kamu berakhir. Silakan masuk kembali."
                403 -> "Akses ditolak."
                404 -> "Data tidak ditemukan."
                422 -> fallback
                429 -> "Terlalu banyak permintaan. Silakan coba lagi sebentar lagi."
                in 500..599 -> "Terjadi masalah pada server. Silakan coba lagi."
                else -> "$fallback (kode ${response.code()})"
            }
        }

        return ParsedApiError(
            message = message,
            retryAfterSeconds = retryAfter,
            fieldErrors = fieldErrors
        )
    }
}
