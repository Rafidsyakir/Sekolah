package com.example.trifhop.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.trifhop.data.local.SharedPrefsManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.RegisterRequest
import com.example.trifhop.data.model.ResendOtpRequest
import com.example.trifhop.data.model.VerifyOtpRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.SliderPuzzleCaptchaCard
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.theme.*
import com.example.trifhop.utils.ApiErrorParser
import com.example.trifhop.utils.AuthInputValidator
import com.example.trifhop.viewmodel.CaptchaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val OTP_LENGTH = 6

/**
 * Layar registrasi 2 langkah:
 *  1. Isi data diri -> kode OTP dikirim ke email
 *  2. Masukkan kode OTP -> akun dibuat & langsung login
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    // 1 = form registrasi, 2 = verifikasi OTP
    var step by rememberSaveable { mutableStateOf(1) }

    // Data form
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var referralCodeInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    // Error per field + captcha
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var passwordConfirmationError by remember { mutableStateOf<String?>(null) }
    var captchaSlider by rememberSaveable { mutableStateOf(0f) }
    var turnstileToken by remember { mutableStateOf<String?>(null) }
    val captchaViewModel: CaptchaViewModel = viewModel()
    val captchaState by captchaViewModel.state.collectAsState()

    // Data verifikasi OTP
    var pendingEmail by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var resendCooldown by rememberSaveable { mutableStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val sharedPrefs = remember { SharedPrefsManager.getInstance(context) }

    // Tombol back sistem: kembali ke langkah form saat di layar OTP.
    BackHandler(enabled = step == 2) {
        step = 1
        otp = ""
        errorMessage = null
        infoMessage = null
        captchaViewModel.refresh()
        captchaSlider = 0f
        turnstileToken = null
    }

    // Hitung mundur untuk tombol "kirim ulang kode".
    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    fun backToForm() {
        step = 1
        otp = ""
        errorMessage = null
        infoMessage = null
        captchaViewModel.refresh()
        captchaSlider = 0f
        turnstileToken = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftNeutral)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Back button row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (step == 2) {
                        backToForm()
                    } else {
                        navController.popBackStack()
                    }
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                }
                Text(
                    if (step == 1) "Kembali ke Login" else "Kembali ke form",
                    color = MutedSlate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Logo
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                    .padding(4.dp)
                    .background(
                        Brush.linearGradient(listOf(TrifhopForest, ObsidianPanel3)),
                        CircleShape
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (step == 1) Icons.Default.PersonAdd else Icons.Default.MarkEmailRead,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            StudioEyebrow(if (step == 1) "Pendaftaran" else "Verifikasi")
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (step == 1) "Buat Akun" else "Verifikasi Email",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = Charcoal
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (step == 1) {
                    "Daftar untuk mulai thrift di Trifhop."
                } else {
                    "Masukkan kode verifikasi yang dikirim ke emailmu."
                },
                fontSize = 13.sp,
                color = MutedSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Form / OTP Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step == 1) {
                        // ================= LANGKAH 1: FORM =================

                        TrifhopTextField(
                            value = name,
                            onValueChange = { name = it; nameError = null; errorMessage = null },
                            label = "Nama Lengkap",
                            placeholder = "Nama kamu",
                            leadingIcon = Icons.Default.Person,
                            isError = nameError != null,
                            supportingText = nameError
                        )

                        TrifhopTextField(
                            value = email,
                            onValueChange = { email = it; emailError = null; errorMessage = null },
                            label = "Email",
                            placeholder = "nama@email.com",
                            leadingIcon = Icons.Default.Email,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            isError = emailError != null,
                            supportingText = emailError
                        )

                        TrifhopTextField(
                            value = referralCodeInput,
                            onValueChange = { referralCodeInput = it.uppercase(); errorMessage = null },
                            label = "Kode Referral (opsional)",
                            placeholder = "Contoh: SQCZFS8J"
                        )

                        TrifhopTextField(
                            value = password,
                            onValueChange = { password = it; passwordError = null; errorMessage = null },
                            label = "Kata Sandi",
                            placeholder = "Min. 8 karakter",
                            leadingIcon = Icons.Default.Lock,
                            isError = passwordError != null,
                            supportingText = passwordError ?: "Gunakan huruf, angka, dan simbol.",
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                        tint = MutedSlate
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )

                        TrifhopTextField(
                            value = passwordConfirmation,
                            onValueChange = { passwordConfirmation = it; passwordConfirmationError = null; errorMessage = null },
                            label = "Konfirmasi Kata Sandi",
                            placeholder = "Ulangi kata sandi",
                            leadingIcon = Icons.Default.Lock,
                            isError = passwordConfirmationError != null,
                            supportingText = passwordConfirmationError,
                            trailingIcon = {
                                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                    Icon(
                                        if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (confirmPasswordVisible) "Sembunyikan konfirmasi kata sandi" else "Tampilkan konfirmasi kata sandi",
                                        tint = MutedSlate
                                    )
                                }
                            },
                            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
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

                        // Error Message
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = ErrorRed,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Register Button -> kirim OTP
                        TrifhopPrimaryButton(
                            text = "Buat Akun & Kirim OTP",
                            loading = isLoading,
                            onClick = {
                                val trimmedName = name.trim()
                                val trimmedEmail = email.trim()

                                nameError = AuthInputValidator.nameError(trimmedName)
                                emailError = AuthInputValidator.emailError(trimmedEmail)
                                passwordError = AuthInputValidator.passwordError(password)
                                passwordConfirmationError = if (password != passwordConfirmation) {
                                    "Konfirmasi kata sandi tidak cocok."
                                } else {
                                    null
                                }
                                errorMessage = null

                                if (nameError != null || emailError != null ||
                                    passwordError != null || passwordConfirmationError != null
                                ) {
                                    return@TrifhopPrimaryButton
                                }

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

                                isLoading = true
                                infoMessage = null

                                scope.launch {
                                    try {
                                        val response = RetrofitClient.apiService.register(
                                            RegisterRequest(
                                                name = trimmedName,
                                                email = trimmedEmail,
                                                password = password,
                                                passwordConfirmation = passwordConfirmation,
                                                referralCode = referralCodeInput.trim().ifBlank { null },
                                                captchaId = challenge.captchaId,
                                                sliderRatio = if (challenge.requiresSlider) captchaSlider else null,
                                                turnstileToken = turnstileToken
                                            )
                                        )
                                        val body = response.body()
                                        val data = body?.data

                                        if (response.isSuccessful && body?.success == true && data != null) {
                                            pendingEmail = data.email.ifBlank { trimmedEmail }
                                            otp = ""
                                            resendCooldown = data.resendCooldownSeconds.coerceAtLeast(0)
                                            step = 2
                                            infoMessage = body.message.ifBlank { null }
                                        } else {
                                            if (response.isSuccessful) {
                                                errorMessage = body?.message ?: "Gagal mengirim kode OTP"
                                            } else {
                                                val parsed = ApiErrorParser.parse(response, "Gagal mengirim kode OTP")
                                                nameError = parsed.fieldErrors["name"]
                                                emailError = parsed.fieldErrors["email"]
                                                passwordError = parsed.fieldErrors["password"]
                                                passwordConfirmationError = parsed.fieldErrors["password_confirmation"]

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
                        // ================= LANGKAH 2: OTP =================

                        Text(
                            text = "Kode verifikasi dikirim ke",
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                        Text(
                            text = pendingEmail,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Charcoal
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // OTP Field
                        OutlinedTextField(
                            value = otp,
                            onValueChange = { input ->
                                otp = input.filter { it.isDigit() }.take(OTP_LENGTH)
                                errorMessage = null
                            },
                            label = { Text("Kode OTP", color = MutedSlate) },
                            leadingIcon = {
                                Icon(Icons.Default.Password, contentDescription = null, tint = Emerald)
                            },
                            textStyle = TextStyle(
                                color = Charcoal,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 8.sp,
                                textAlign = TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = InputFill,
                                unfocusedContainerColor = InputFill,
                                focusedTextColor = Charcoal,
                                unfocusedTextColor = Charcoal,
                                focusedBorderColor = Emerald,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = Emerald
                            )
                        )

                        Text(
                            text = "Kode berlaku 10 menit. Cek juga folder spam bila tidak menemukan email.",
                            fontSize = 11.sp,
                            color = MutedSlate
                        )

                        // Info Message
                        if (infoMessage != null) {
                            Text(
                                text = infoMessage!!,
                                color = Emerald,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Error Message
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = ErrorRed,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Verify Button
                        TrifhopPrimaryButton(
                            text = "Verifikasi & Buat Akun",
                            loading = isLoading,
                            enabled = otp.length == OTP_LENGTH,
                            onClick = {
                                if (otp.length != OTP_LENGTH) {
                                    errorMessage = "Masukkan $OTP_LENGTH digit kode OTP"
                                    return@TrifhopPrimaryButton
                                }

                                isLoading = true
                                errorMessage = null
                                infoMessage = null

                                scope.launch {
                                    try {
                                        val response = RetrofitClient.apiService.verifyRegistrationOtp(
                                            VerifyOtpRequest(email = pendingEmail, otp = otp)
                                        )
                                        val body = response.body()
                                        val data = body?.data

                                        if (response.isSuccessful && body?.success == true && data != null) {
                                            userPreferences.saveUser(data.user, data.token)
                                            sharedPrefs.saveAuthToken(data.token)
                                            sharedPrefs.saveUser(data.user)
                                            navController.navigate("home") {
                                                popUpTo("login") { inclusive = true }
                                            }
                                        } else {
                                            errorMessage = if (response.isSuccessful) {
                                                body?.message ?: "Verifikasi gagal"
                                            } else {
                                                ApiErrorParser.parse(response, "Verifikasi gagal").message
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

                        // Resend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Belum menerima kode? ",
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                            TextButton(
                                onClick = {
                                    if (resendCooldown > 0 || isResending) return@TextButton

                                    isResending = true
                                    errorMessage = null
                                    infoMessage = null

                                    scope.launch {
                                        try {
                                            val response = RetrofitClient.apiService.resendRegistrationOtp(
                                                ResendOtpRequest(email = pendingEmail)
                                            )
                                            val body = response.body()

                                            if (response.isSuccessful && body?.success == true) {
                                                infoMessage = body.message.ifBlank { "Kode OTP baru telah dikirim." }
                                                resendCooldown = body.data?.resendCooldownSeconds ?: 60
                                                otp = ""
                                            } else {
                                                val parsed = if (response.isSuccessful) {
                                                    null
                                                } else {
                                                    ApiErrorParser.parse(response, "Gagal mengirim ulang kode")
                                                }
                                                errorMessage = parsed?.message
                                                    ?: body?.message
                                                    ?: "Gagal mengirim ulang kode OTP"

                                                val retryAfter = parsed?.retryAfterSeconds ?: 0
                                                if (retryAfter > 0) {
                                                    resendCooldown = retryAfter
                                                }
                                            }
                                        } catch (e: Exception) {
                                            errorMessage = "Tidak dapat terhubung ke server: ${e.localizedMessage}"
                                        } finally {
                                            isResending = false
                                        }
                                    }
                                },
                                enabled = resendCooldown == 0 && !isResending && !isLoading
                            ) {
                                Text(
                                    text = when {
                                        isResending -> "Mengirim..."
                                        resendCooldown > 0 -> "Kirim ulang (${resendCooldown}s)"
                                        else -> "Kirim ulang kode"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (resendCooldown == 0 && !isResending) Emerald else MutedSlate
                                )
                            }
                        }

                        // Change email
                        TextButton(
                            onClick = { backToForm() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ganti email / ubah data",
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Login Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sudah punya akun? ",
                            fontSize = 13.sp,
                            color = MutedSlate
                        )
                        Text(
                            text = "Masuk",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Emerald,
                            modifier = Modifier.clickable {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
