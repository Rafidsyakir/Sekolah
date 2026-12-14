package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.trifhop.data.model.ForgotPasswordRequest
import com.example.trifhop.data.model.ResetPasswordRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.SliderPuzzleCaptchaCard
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.utils.ApiErrorParser
import com.example.trifhop.utils.AuthInputValidator
import com.example.trifhop.viewmodel.CaptchaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(navController: NavController) {
    var step by remember { mutableStateOf(1) }
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmationVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var resendCooldown by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var passwordConfirmationError by remember { mutableStateOf<String?>(null) }
    var captchaSlider by rememberSaveable { mutableStateOf(0f) }
    var turnstileToken by remember { mutableStateOf<String?>(null) }
    val captchaViewModel: CaptchaViewModel = viewModel()
    val captchaState by captchaViewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(resendCooldown) {
        while (resendCooldown > 0) {
            delay(1000)
            resendCooldown -= 1
        }
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TrifhopTopBar(
                title = { Text("Lupa Kata Sandi", fontWeight = FontWeight.Bold, color = Charcoal) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step > 1) step -= 1 else navController.popBackStack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftNeutral)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(2) { index ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .background(if (index + 1 <= step) IndigoPrimary else CardBorder, RoundedCornerShape(50))
                            )
                        }
                    }

                    Text(
                        text = if (step == 1) "Pulihkan akunmu" else "Verifikasi & kata sandi baru",
                        color = Charcoal,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (step == 1)
                            "Masukkan email terdaftar. Kami akan mengirim kode OTP 6 digit."
                        else
                            "Masukkan OTP yang dikirim ke $email, lalu buat kata sandi baru.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    if (step == 1) {
                        TrifhopTextField(
                            value = email,
                            onValueChange = { email = it.trim(); emailError = null; errorMessage = null; successMessage = null },
                            label = "Email",
                            placeholder = "nama@email.com",
                            leadingIcon = Icons.Filled.Email,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            isError = emailError != null,
                            supportingText = emailError
                        )

                        SliderPuzzleCaptchaCard(
                            state = captchaState,
                            sliderRatio = captchaSlider,
                            onSliderChange = { captchaSlider = it; errorMessage = null },
                            onRefresh = {
                                captchaViewModel.refresh()
                                captchaSlider = 0f
                                turnstileToken = null
                            },
                            turnstileToken = turnstileToken,
                            onTurnstileToken = { turnstileToken = it; errorMessage = null },
                            onTurnstileError = { turnstileToken = null; errorMessage = it },
                            onTurnstileExpired = {
                                turnstileToken = null
                                errorMessage = "Verifikasi Turnstile kedaluwarsa. Selesaikan ulang."
                            }
                        )

                        TrifhopPrimaryButton(
                            text = "Kirim Kode OTP",
                            loading = isLoading,
                            onClick = {
                                emailError = AuthInputValidator.emailError(email)
                                errorMessage = null
                                if (emailError != null) return@TrifhopPrimaryButton

                                val challenge = captchaState.challenge
                                if (challenge == null || captchaState.isLoading) {
                                    errorMessage = "Captcha belum siap. Tunggu sebentar atau muat ulang."
                                    if (!captchaState.isLoading) captchaViewModel.refresh()
                                    return@TrifhopPrimaryButton
                                }
                                if (challenge.requiresTurnstile && turnstileToken.isNullOrBlank()) {
                                    errorMessage = "Selesaikan verifikasi Turnstile terlebih dahulu."
                                    return@TrifhopPrimaryButton
                                }
                                if (challenge.requiresSlider && captchaSlider <= 0.02f) {
                                    errorMessage = "Geser slider sampai potongan masuk ke celah captcha."
                                    return@TrifhopPrimaryButton
                                }

                                scope.launch {
                                    isLoading = true
                                    try {
                                        val response = RetrofitClient.apiService.requestPasswordReset(
                                            ForgotPasswordRequest(
                                                email = email,
                                                captchaId = challenge.captchaId,
                                                sliderRatio = if (challenge.requiresSlider) captchaSlider else null,
                                                turnstileToken = turnstileToken
                                            )
                                        )
                                        val body = response.body()
                                        if (response.isSuccessful && body?.success == true) {
                                            resendCooldown = body.data?.resendCooldownSeconds ?: 60
                                            step = 2
                                            successMessage = body.message ?: "Kode OTP telah dikirim."
                                        } else {
                                            if (response.isSuccessful) {
                                                errorMessage = body?.message ?: "Gagal mengirim kode OTP."
                                            } else {
                                                val parsed = ApiErrorParser.parse(response, "Gagal mengirim kode OTP.")
                                                emailError = parsed.fieldErrors["email"]
                                                if (parsed.fieldErrors.containsKey("captcha_id") ||
                                                    parsed.fieldErrors.containsKey("slider_ratio") ||
                                                    parsed.fieldErrors.containsKey("turnstile_token")
                                                ) {
                                                    captchaViewModel.refresh()
                                                    captchaSlider = 0f
                                                    turnstileToken = null
                                                }
                                                errorMessage = parsed.message
                                            }
                                        }
                                    } catch (e: Exception) {
                                        errorMessage = "Tidak dapat terhubung ke server: ${e.localizedMessage}"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        )
                    } else {
                        OutlinedTextField(
                            value = otp,
                            onValueChange = { otp = it.filter(Char::isDigit).take(6); errorMessage = null },
                            label = { Text("Kode OTP") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = IndigoPrimary) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Charcoal,
                                textAlign = TextAlign.Center,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 8.sp
                            )
                        )

                        TrifhopTextField(
                            value = password,
                            onValueChange = { password = it; passwordError = null; errorMessage = null },
                            label = "Kata Sandi Baru",
                            placeholder = "Min. 8 karakter",
                            leadingIcon = Icons.Filled.Lock,
                            isError = passwordError != null,
                            supportingText = passwordError ?: "Gunakan huruf, angka, dan simbol.",
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi")
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )

                        TrifhopTextField(
                            value = passwordConfirmation,
                            onValueChange = { passwordConfirmation = it; passwordConfirmationError = null; errorMessage = null },
                            label = "Konfirmasi Kata Sandi Baru",
                            placeholder = "Ulangi kata sandi baru",
                            leadingIcon = Icons.Filled.Lock,
                            isError = passwordConfirmationError != null,
                            supportingText = passwordConfirmationError,
                            trailingIcon = {
                                IconButton(onClick = { confirmationVisible = !confirmationVisible }) {
                                    Icon(if (confirmationVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, contentDescription = if (confirmationVisible) "Sembunyikan konfirmasi kata sandi" else "Tampilkan konfirmasi kata sandi")
                                }
                            },
                            visualTransformation = if (confirmationVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )

                        TrifhopPrimaryButton(
                            text = "Simpan Kata Sandi Baru",
                            loading = isLoading,
                            enabled = otp.length == 6 && password.length >= 8,
                            onClick = {
                                passwordError = AuthInputValidator.passwordError(password)
                                passwordConfirmationError = if (password != passwordConfirmation) {
                                    "Konfirmasi kata sandi tidak cocok."
                                } else {
                                    null
                                }
                                errorMessage = null

                                if (passwordError != null || passwordConfirmationError != null) {
                                    return@TrifhopPrimaryButton
                                }

                                scope.launch {
                                    isLoading = true
                                    try {
                                        val response = RetrofitClient.apiService.resetPasswordWithOtp(
                                            ResetPasswordRequest(email, otp, password, passwordConfirmation)
                                        )
                                        val body = response.body()
                                        if (response.isSuccessful && body?.success == true) {
                                            successMessage = body.message ?: "Kata sandi berhasil diperbarui."
                                            navController.navigate("login") {
                                                popUpTo("forgot_password") { inclusive = true }
                                            }
                                        } else {
                                            if (response.isSuccessful) {
                                                errorMessage = body?.message ?: "Gagal memperbarui kata sandi."
                                            } else {
                                                val parsed = ApiErrorParser.parse(response, "Gagal memperbarui kata sandi.")
                                                passwordError = parsed.fieldErrors["password"]
                                                passwordConfirmationError = parsed.fieldErrors["password_confirmation"]
                                                errorMessage = parsed.message
                                            }
                                        }
                                    } catch (e: Exception) {
                                        errorMessage = "Tidak dapat terhubung ke server: ${e.localizedMessage}"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            TextButton(
                                enabled = resendCooldown == 0 && !isResending,
                                onClick = {
                                    scope.launch {
                                        isResending = true
                                        errorMessage = null
                                        try {
                                            val response = RetrofitClient.apiService.resendPasswordReset(ForgotPasswordRequest(email))
                                            val body = response.body()
                                            if (response.isSuccessful && body?.success == true) {
                                                resendCooldown = body.data?.resendCooldownSeconds ?: 60
                                                otp = ""
                                                successMessage = body.message ?: "Kode OTP baru telah dikirim."
                                            } else {
                                                errorMessage = body?.message ?: "Gagal mengirim ulang OTP."
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = "Tidak dapat terhubung ke server: ${e.localizedMessage}"
                                        } finally {
                                            isResending = false
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    if (isResending) "Mengirim..." else if (resendCooldown > 0) "Kirim ulang (${resendCooldown}s)" else "Kirim ulang kode OTP",
                                    color = if (resendCooldown == 0 && !isResending) IndigoPrimary else MutedSlate,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    successMessage?.let {
                        Text(it, color = SuccessGreen, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
                    }
                    errorMessage?.let {
                        Text(it, color = ErrorRed, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
