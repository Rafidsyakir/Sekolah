package com.example.trifhop.ui.screens

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.SharedPrefsManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.GoogleLoginRequest
import com.example.trifhop.data.model.LoginRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.theme.*
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch

// Web Client ID dari Google Cloud Console (OAuth 2.0 → Web application)
private const val GOOGLE_WEB_CLIENT_ID = "663024475354-vh4ib3j8l6bbl7omlcp7ocv6rvvbufo1.apps.googleusercontent.com"
private const val TAG = "LoginScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sharedPrefs = remember { SharedPrefsManager.getInstance(context) }

    fun persistSession(user: com.example.trifhop.data.model.User, token: String) {
        userPreferences.saveUser(user, token)
        sharedPrefs.saveAuthToken(token)
        sharedPrefs.saveUser(user)
    }

    val googleSignInClient = remember {
        runCatching {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(GOOGLE_WEB_CLIENT_ID)
                .requestEmail()
                .build()
            GoogleSignIn.getClient(context, gso)
        }.getOrNull()
    }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isGoogleLoading = false
        if (result.resultCode == Activity.RESULT_OK) {
            runCatching {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                val account = task.getResult(ApiException::class.java)
                val idToken = account?.idToken

                if (idToken != null) {
                    isGoogleLoading = true
                    errorMessage = null
                    scope.launch {
                        try {
                            val response = RetrofitClient.apiService.googleLogin(
                                GoogleLoginRequest(idToken)
                            )
                            if (response.success && response.data != null) {
                                persistSession(response.data.user, response.data.token)
                                navController.navigate("home") {
                                    popUpTo("login") { inclusive = true }
                                }
                            } else {
                                errorMessage = response.message ?: "Google login gagal"
                                googleSignInClient?.signOut()
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Google network error", e)
                            errorMessage = "Gagal menghubungi server: ${e.localizedMessage}"
                            googleSignInClient?.signOut()
                        } finally {
                            isGoogleLoading = false
                        }
                    }
                } else {
                    errorMessage = "Gagal mendapatkan token Google. Pastikan koneksi internet aktif."
                }
            }.onFailure { e ->
                Log.e(TAG, "Google Sign-In failed", e)
                if (e is ApiException) {
                    val msg = when (e.statusCode) {
                        GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> "Login Google dibatalkan"
                        GoogleSignInStatusCodes.NETWORK_ERROR -> "Tidak ada koneksi internet"
                        10 -> "Konfigurasi Google belum diatur (DEVELOPER_ERROR). Gunakan login email."
                        else -> "Google Sign-In gagal (kode: ${e.statusCode})"
                    }
                    errorMessage = msg
                } else {
                    errorMessage = "Terjadi kesalahan saat login Google"
                }
                googleSignInClient?.signOut()
            }
        } else {
            if (result.resultCode != Activity.RESULT_CANCELED) {
                errorMessage = "Google Sign-In tidak berhasil"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftNeutral)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(
                        Brush.linearGradient(listOf(Emerald, EmeraldDark)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ShoppingBag,
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                    tint = SurfaceWhite
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Trifhop",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Charcoal
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Thrift premium, harga bersahabat.",
                fontSize = 13.sp,
                color = MutedSlate
            )

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Masuk ke akunmu",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Charcoal
                    )
                    Text(
                        text = "Gunakan email dan kata sandi yang terdaftar.",
                        fontSize = 12.sp,
                        color = MutedSlate
                    )

                    TrifhopTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        label = "Email",
                        placeholder = "nama@email.com",
                        leadingIcon = Icons.Default.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    TrifhopTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        label = "Kata Sandi",
                        placeholder = "Masukkan kata sandi",
                        leadingIcon = Icons.Default.Lock,
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility
                                    else Icons.Default.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Sembunyikan kata sandi" else "Tampilkan kata sandi",
                                    tint = MutedSlate
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = ErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Lupa kata sandi?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Emerald,
                            modifier = Modifier.clickable {
                                navController.navigate(com.example.trifhop.ui.navigation.Screen.ForgotPassword.route)
                            }
                        )
                    }

                    TrifhopPrimaryButton(
                        text = "Masuk",
                        loading = isLoading,
                        onClick = {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = "Email dan kata sandi wajib diisi."
                                return@TrifhopPrimaryButton
                            }

                            isLoading = true
                            errorMessage = null

                            scope.launch {
                                try {
                                    val response = RetrofitClient.apiService.login(
                                        LoginRequest(email.trim(), password)
                                    )

                                    if (response.success && response.data != null) {
                                        persistSession(response.data.user, response.data.token)
                                        navController.navigate("home") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    } else {
                                        errorMessage = response.message ?: "Login gagal"
                                    }
                                } catch (e: Exception) {
                                    errorMessage = "Tidak bisa terhubung ke server: ${e.localizedMessage}"
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belum punya akun? ",
                            fontSize = 13.sp,
                            color = MutedSlate
                        )
                        Text(
                            text = "Daftar",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Emerald,
                            modifier = Modifier.clickable {
                                navController.navigate("register")
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorder)
                        Text("ATAU", fontSize = 11.sp, color = MutedSlate, fontWeight = FontWeight.Medium)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorder)
                    }

                    OutlinedButton(
                        onClick = {
                            if (googleSignInClient == null) {
                                errorMessage = "Masuk dengan Google tidak tersedia di perangkat ini"
                                return@OutlinedButton
                            }
                            isGoogleLoading = true
                            errorMessage = null
                            googleSignInClient.signOut().addOnCompleteListener {
                                runCatching {
                                    googleLauncher.launch(googleSignInClient.signInIntent)
                                }.onFailure { e ->
                                    isGoogleLoading = false
                                    errorMessage = "Tidak dapat membuka Google Sign-In: ${e.localizedMessage}"
                                    Log.e(TAG, "Launch failed", e)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceWhite),
                        enabled = !isGoogleLoading && !isLoading
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Emerald,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("G", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF4285F4))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Lanjutkan dengan Google",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Charcoal
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            navController.navigate("home") {
                                popUpTo("login") { inclusive = true }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Lanjut sebagai tamu",
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Dengan masuk, kamu menyetujui ketentuan layanan Trifhop.",
                fontSize = 10.sp,
                color = MutedSlate,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
