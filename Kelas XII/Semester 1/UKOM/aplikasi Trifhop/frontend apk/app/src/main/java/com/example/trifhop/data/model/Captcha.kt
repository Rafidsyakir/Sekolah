package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName

data class CaptchaResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: CaptchaChallengeData? = null
)

/**
 * Payload captcha. Rasio target tidak pernah dikirim server; posisi celah
 * hanya terlihat dari gambar latar.
 */
data class CaptchaChallengeData(
    @SerializedName("captcha_id") val captchaId: String = "",
    @SerializedName("mode") val mode: String = "slider_puzzle",
    @SerializedName("provider") val provider: String = "slider_puzzle",
    @SerializedName("turnstile_site_key") val turnstileSiteKey: String? = null,
    @SerializedName("turnstile_origin") val turnstileOrigin: String = "https://trifhop.app",
    @SerializedName("turnstile_enabled") val turnstileEnabled: Boolean = false,
    @SerializedName("slider_enabled") val sliderEnabled: Boolean = true,
    @SerializedName("background") val background: String = "",
    @SerializedName("piece") val piece: String = "",
    @SerializedName("piece_y") val pieceY: Int = 0,
    @SerializedName("width") val width: Int = 440,
    @SerializedName("height") val height: Int = 220,
    @SerializedName("piece_size") val pieceSize: Int = 64,
    @SerializedName("expires_in_seconds") val expiresInSeconds: Int = 180,
    @SerializedName("max_attempts") val maxAttempts: Int = 5
) {
    val requiresTurnstile: Boolean
        get() = turnstileEnabled || mode == "turnstile" || mode == "hybrid"

    val requiresSlider: Boolean
        get() = sliderEnabled || mode == "slider_puzzle" || mode == "hybrid"
}
