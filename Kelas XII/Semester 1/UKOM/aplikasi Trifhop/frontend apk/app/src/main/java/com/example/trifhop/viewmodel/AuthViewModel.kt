package com.example.trifhop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trifhop.data.model.LoginResponse
import com.example.trifhop.data.model.RegisterData
import com.example.trifhop.data.repository.AuthRepository
import com.example.trifhop.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel untuk Login dan Registrasi (dengan verifikasi OTP)
 */
class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    
    // Login State
    private val _loginState = MutableStateFlow<Resource<LoginResponse>?>(null)
    val loginState: StateFlow<Resource<LoginResponse>?> = _loginState
    
    // State permintaan OTP registrasi (langkah 1)
    private val _registerOtpState = MutableStateFlow<Resource<RegisterData>?>(null)
    val registerOtpState: StateFlow<Resource<RegisterData>?> = _registerOtpState

    // State verifikasi OTP (langkah 2)
    private val _verifyOtpState = MutableStateFlow<Resource<LoginResponse>?>(null)
    val verifyOtpState: StateFlow<Resource<LoginResponse>?> = _verifyOtpState

    // State kirim ulang OTP
    private val _resendOtpState = MutableStateFlow<Resource<RegisterData>?>(null)
    val resendOtpState: StateFlow<Resource<RegisterData>?> = _resendOtpState
    
    // Logout State
    private val _logoutState = MutableStateFlow<Resource<Unit>?>(null)
    val logoutState: StateFlow<Resource<Unit>?> = _logoutState
    
    /**
     * Login user
     */
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = Resource.Loading()
            val result = authRepository.login(email, password)
            _loginState.value = result
        }
    }
    
    /**
     * Langkah 1 registrasi: minta kode OTP dikirim ke email
     */
    fun requestRegistrationOtp(
        name: String,
        email: String,
        password: String,
        phone: String? = null,
        address: String? = null
    ) {
        viewModelScope.launch {
            _registerOtpState.value = Resource.Loading()
            val result = authRepository.requestRegistrationOtp(name, email, password, phone, address)
            _registerOtpState.value = result
        }
    }

    /**
     * Langkah 2 registrasi: verifikasi kode OTP
     */
    fun verifyRegistrationOtp(email: String, otp: String) {
        viewModelScope.launch {
            _verifyOtpState.value = Resource.Loading()
            val result = authRepository.verifyRegistrationOtp(email, otp)
            _verifyOtpState.value = result
        }
    }

    /**
     * Kirim ulang kode OTP registrasi
     */
    fun resendRegistrationOtp(email: String) {
        viewModelScope.launch {
            _resendOtpState.value = Resource.Loading()
            val result = authRepository.resendRegistrationOtp(email)
            _resendOtpState.value = result
        }
    }
    
    /**
     * Logout user
     */
    fun logout() {
        viewModelScope.launch {
            _logoutState.value = Resource.Loading()
            val result = authRepository.logout()
            _logoutState.value = result
        }
    }
    
    /**
     * Check if user is logged in
     */
    fun isLoggedIn(): Boolean {
        return authRepository.isLoggedIn()
    }
    
    /**
     * Reset login state
     */
    fun resetLoginState() {
        _loginState.value = null
    }
    
    /**
     * Reset state registrasi
     */
    fun resetRegisterState() {
        _registerOtpState.value = null
        _verifyOtpState.value = null
        _resendOtpState.value = null
    }
}
