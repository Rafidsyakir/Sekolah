package com.example.trifhop.utils

/**
 * Validasi input auth yang sama dengan aturan Laravel agar pesan muncul
 * langsung di field sebelum request dikirim.
 */
object AuthInputValidator {
    private val nameRegex = Regex("^[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$")
    private val emailRegex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun nameError(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isBlank() -> "Nama wajib diisi."
            trimmed.length < 2 -> "Nama minimal 2 karakter."
            trimmed.length > 255 -> "Nama maksimal 255 karakter."
            !nameRegex.matches(trimmed) ->
                "Nama hanya boleh berisi huruf, spasi, tanda hubung, dan apostrof."
            else -> null
        }
    }

    fun emailError(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isBlank() -> "Email wajib diisi."
            trimmed.length > 255 -> "Email maksimal 255 karakter."
            !emailRegex.matches(trimmed) -> "Format email tidak valid."
            else -> null
        }
    }

    fun passwordError(value: String): String? = when {
        value.isBlank() -> "Kata sandi wajib diisi."
        value.length < 8 -> "Kata sandi minimal 8 karakter."
        value.none { it.isLetter() } -> "Kata sandi harus mengandung huruf."
        value.none { it.isDigit() } -> "Kata sandi harus mengandung angka."
        value.none { !it.isLetterOrDigit() } -> "Kata sandi harus mengandung simbol."
        else -> null
    }
}
