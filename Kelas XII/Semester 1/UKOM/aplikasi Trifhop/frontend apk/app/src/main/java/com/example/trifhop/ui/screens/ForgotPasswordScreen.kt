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
import androidx.navigation.NavController
import com.example.trifhop.data.model.ForgotPasswordRequest
import com.example.trifhop.data.model.ResetPasswordRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.theme.*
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
            TopAppBar(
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
                            onValueChange = { email = it.trim(); errorMessage = null; successMessage = null },
                            label = "Email",
                            placeholder = "nama@email.com",
                            leadingIcon = Icons.Filled.Email,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )

                        TrifhopPrimaryButton(
                            text = "Kirim Kode OTP",
                            loading = isLoading,
                            onClick = {
                                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                    errorMessage = "Masukkan alamat email yang valid."
                                    return@TrifhopPrimaryButton
                                }
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    try {
                                        val response = RetrofitClient.apiService.requestPasswordReset(ForgotPasswordRequest(email))
                                        val body = response.body()
                                        if (response.isSuccessful && body?.success == true) {
                                            resendCooldown = body.data?.resendCooldownSeconds ?: 60
                                            step = 2
                                            successMessage = body.message ?: "Kode OTP telah dikirim."
                                        } else {
                                            errorMessage = body?.message ?: "Gagal mengirim kode OTP."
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
                            onValueChange = { password = it; errorMessage = null },
                            label = "Kata Sandi Baru",
                            placeholder = "Minimal 6 karakter",
                            leadingIcon = Icons.Filled.Lock,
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
                            onValueChange = { passwordConfirmation = it; errorMessage = null },
                            label = "Konfirmasi Kata Sandi Baru",
                            placeholder = "Ulangi kata sandi baru",
                            leadingIcon = Icons.Filled.Lock,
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
                            enabled = otp.length == 6 && password.length >= 6,
                            onClick = {
                                if (password != passwordConfirmation) {
                                    errorMessage = "Konfirmasi kata sandi tidak cocok."
                                    return@TrifhopPrimaryButton
                                }
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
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
                                            errorMessage = body?.message ?: "Gagal memperbarui kata sandi."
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
