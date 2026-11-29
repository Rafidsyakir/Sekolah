package com.example.trifhop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    userPreferences: UserPreferences,
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {}
) {
    var showLogout by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Akun", color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Person, "Profil & Informasi Akun", "Perbarui data akun") { navController.navigate(Screen.Profile.route) }
                    HorizontalDivider(color = CardBorder)
                    SettingsRow(Icons.Filled.Lock, "Lupa atau Ubah Password", "Reset password melalui kode OTP") { navController.navigate(Screen.ForgotPassword.route) }
                }
            }
            item { Text("Tampilan", color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = IndigoPrimary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Mode Gelap", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (darkTheme) "Tema gelap aktif" else "Gunakan tema terang",
                                color = MutedSlate,
                                fontSize = 11.sp
                            )
                        }
                        Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange)
                    }
                }
            }
            item { Text("Informasi", color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Help, "Bantuan & FAQ", "Panduan penggunaan aplikasi") { showFaq = true }
                    HorizontalDivider(color = CardBorder)
                    SettingsRow(Icons.Filled.Info, "Tentang Trifhop", "Versi 1.0.0") {}
                }
            }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Logout, "Keluar", "Akhiri sesi pada perangkat ini", tint = ErrorRed) { showLogout = true }
                }
            }
        }
    }

    if (showFaq) {
        AlertDialog(
            onDismissRequest = { showFaq = false },
            title = { Text("Bantuan & FAQ", fontWeight = FontWeight.Bold, color = Charcoal) },
            text = { Text("Untuk pembayaran, pesanan, konsinyasi, atau penarikan saldo, hubungi admin melalui layanan bantuan Trifhop.", color = MutedSlate, fontSize = 13.sp) },
            confirmButton = { TextButton(onClick = { showFaq = false }) { Text("Tutup", color = IndigoPrimary) } },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("Keluar dari akun?", fontWeight = FontWeight.Bold, color = Charcoal) },
            text = { Text("Sesi login akan dihapus dari perangkat ini.", color = MutedSlate, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        userPreferences.clearUser()
                        showLogout = false
                        navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                    }
                }) { Text("Keluar", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("Batal", color = MutedSlate) } },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceWhite, border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp), content = content)
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, tint: Color = IndigoPrimary, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = if (tint == ErrorRed) ErrorRed else Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = MutedSlate, fontSize = 11.sp)
            }
        }
    }
}
