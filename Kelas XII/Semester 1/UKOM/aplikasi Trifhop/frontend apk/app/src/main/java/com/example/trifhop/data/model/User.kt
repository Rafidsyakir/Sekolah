package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName

data class User(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("role")
    val role: String = "customer",
    
    @SerializedName("phone")
    val phone: String? = null,
    
    @SerializedName("address")
    val address: String? = null,

    @SerializedName("wallet_balance")
    val walletBalance: Double = 0.0,

    @SerializedName("created_at")
    val createdAt: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class GoogleLoginRequest(
    @SerializedName("id_token")
    val idToken: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation")
    val passwordConfirmation: String = password,
    val phone: String? = null,
    val address: String? = null,
    @SerializedName("referral_code")
    val referralCode: String? = null,
    @SerializedName("captcha_id")
    val captchaId: String? = null,
    @SerializedName("slider_ratio")
    val sliderRatio: Float? = null,
    @SerializedName("turnstile_token")
    val turnstileToken: String? = null
)

/**
 * Request verifikasi kode OTP registrasi.
 */
data class VerifyOtpRequest(
    val email: String,
    val otp: String
)

/**
 * Request kirim ulang kode OTP registrasi.
 */
data class ResendOtpRequest(
    val email: String
)

data class ForgotPasswordRequest(
    val email: String,
    @SerializedName("captcha_id")
    val captchaId: String? = null,
    @SerializedName("slider_ratio")
    val sliderRatio: Float? = null,
    @SerializedName("turnstile_token")
    val turnstileToken: String? = null
)

data class ResetPasswordRequest(
    val email: String,
    val otp: String,
    @SerializedName("password")
    val password: String,
    @SerializedName("password_confirmation")
    val passwordConfirmation: String
)

/**
 * Response langkah pertama registrasi (permintaan OTP).
 */
data class RegisterResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: String = "",

    @SerializedName("data")
    val data: RegisterData? = null
)

data class RegisterData(
    @SerializedName("email")
    val email: String = "",

    @SerializedName("requires_verification")
    val requiresVerification: Boolean = true,

    @SerializedName("expires_in_seconds")
    val expiresInSeconds: Int = 600,

    @SerializedName("resend_cooldown_seconds")
    val resendCooldownSeconds: Int = 60
)

// Updated LoginResponse untuk match dengan backend baru
data class LoginResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("data")
    val data: LoginData
)

data class LoginData(
    @SerializedName("user")
    val user: User,
    
    @SerializedName("token")
    val token: String
)

data class ApiResponse<T>(
    @SerializedName("success")
    val success: Boolean = true,
    
    @SerializedName("message")
    val message: String? = null,
    
    @SerializedName("data")
    val data: T? = null
)

data class ErrorResponse(
    @SerializedName("success")
    val success: Boolean = false,
    
    @SerializedName("message")
    val message: String? = null,
    
    @SerializedName("errors")
    val errors: Map<String, List<String>>? = null,
    
    @SerializedName("error")
    val error: String? = null,

    @SerializedName("retry_after")
    val retryAfter: Int? = null
)

data class UserProfile(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("phone")
    val phone: String? = null,
    
    @SerializedName("address")
    val address: String? = null
)
