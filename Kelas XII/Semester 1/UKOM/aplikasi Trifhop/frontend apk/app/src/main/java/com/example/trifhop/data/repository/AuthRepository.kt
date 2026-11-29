package com.example.trifhop.data.repository

import com.example.trifhop.data.local.SharedPrefsManager
import com.example.trifhop.data.model.*
import com.example.trifhop.data.network.ApiService
import com.example.trifhop.utils.ApiErrorParser
import com.example.trifhop.utils.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository untuk handle autentikasi
 * - Login
 * - Registrasi dengan verifikasi OTP (email)
 * - Logout
 */
class AuthRepository(
    private val apiService: ApiService,
    private val prefsManager: SharedPrefsManager
) {

    /**
     * Langkah 1 registrasi: minta kode OTP dikirim ke email.
     * Belum ada user/token yang dibuat pada tahap ini.
     */
    suspend fun requestRegistrationOtp(
        name: String,
        email: String,
        password: String,
        phone: String? = null,
        address: String? = null
    ): Resource<RegisterData> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.register(
                    RegisterRequest(
                        name = name.trim(),
                        email = email.trim(),
                        password = password,
                        phone = phone,
                        address = address
                    )
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true && body.data != null) {
                    Resource.Success(body.data)
                } else {
                    val message = if (response.isSuccessful) {
                        body?.message ?: "Gagal mengirim kode OTP"
                    } else {
                        ApiErrorParser.parse(response, "Gagal mengirim kode OTP").message
                    }
                    Resource.Error(message)
                }
            } catch (e: Exception) {
                Resource.Error("Tidak dapat terhubung ke server: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Langkah 2 registrasi: verifikasi kode OTP.
     * Bila berhasil, token & data user langsung disimpan (auto-login).
     */
    suspend fun verifyRegistrationOtp(
        email: String,
        otp: String
    ): Resource<LoginResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.verifyRegistrationOtp(
                    VerifyOtpRequest(email = email.trim(), otp = otp.trim())
                )
                val body = response.body()
                val data = body?.data

                if (response.isSuccessful && body?.success == true && data != null) {
                    prefsManager.saveAuthToken(data.token)
                    prefsManager.saveUser(data.user)
                    Resource.Success(body)
                } else {
                    val message = if (response.isSuccessful) {
                        body?.message ?: "Verifikasi OTP gagal"
                    } else {
                        ApiErrorParser.parse(response, "Verifikasi OTP gagal").message
                    }
                    Resource.Error(message)
                }
            } catch (e: Exception) {
                Resource.Error("Tidak dapat terhubung ke server: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Kirim ulang kode OTP registrasi.
     */
    suspend fun resendRegistrationOtp(email: String): Resource<RegisterData> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.resendRegistrationOtp(
                    ResendOtpRequest(email = email.trim())
                )
                val body = response.body()

                if (response.isSuccessful && body?.success == true && body.data != null) {
                    Resource.Success(body.data)
                } else {
                    val message = if (response.isSuccessful) {
                        body?.message ?: "Gagal mengirim ulang kode OTP"
                    } else {
                        ApiErrorParser.parse(response, "Gagal mengirim ulang kode OTP").message
                    }
                    Resource.Error(message)
                }
            } catch (e: Exception) {
                Resource.Error("Tidak dapat terhubung ke server: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Login user
     */
    suspend fun login(email: String, password: String): Resource<LoginResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val request = LoginRequest(email, password)
                val response = apiService.login(request)

                // Check if response is successful
                if (response.success) {
                    // Save token dan user data
                    prefsManager.saveAuthToken(response.data.token)
                    prefsManager.saveUser(response.data.user)
                    Resource.Success(response)
                } else {
                    Resource.Error(response.message ?: "Login failed")
                }
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Login failed")
            }
        }
    }

    /**
     * Logout user
     */
    suspend fun logout(): Resource<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val token = prefsManager.getAuthTokenWithBearer()
                if (token != null) {
                    apiService.logout(token)
                }

                // Clear semua data lokal
                prefsManager.clearAll()

                Resource.Success(Unit)
            } catch (e: Exception) {
                // Tetap clear data lokal meskipun API call gagal
                prefsManager.clearAll()
                Resource.Success(Unit)
            }
        }
    }

    /**
     * Check if user is logged in
     */
    fun isLoggedIn(): Boolean {
        return prefsManager.isLoggedIn()
    }

    /**
     * Get current user
     */
    fun getCurrentUser(): User? {
        return prefsManager.getUser()
    }
}
