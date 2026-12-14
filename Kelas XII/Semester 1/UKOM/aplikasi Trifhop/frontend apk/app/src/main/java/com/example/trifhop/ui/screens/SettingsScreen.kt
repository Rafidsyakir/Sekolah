package com.example.trifhop.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    userPreferences: UserPreferences,
    darkTheme: Boolean = true,
    onDarkThemeChange: (Boolean) -> Unit = {}
) {
    var showLogout by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }

    val themeRotation by animateFloatAsState(
        targetValue = if (darkTheme) 0f else 180f,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "settings_theme_rotation"
    )

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftNeutral)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(SurfaceWhite)
                            .border(1.dp, CardBorder.copy(alpha = 0.8f), androidx.compose.foundation.shape.CircleShape)
                            .clickable { navController.popBackStack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Charcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        StudioEyebrow("Konfigurasi", color = IndigoPrimary)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Pengaturan",
                            color = Charcoal,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SettingsSectionLabel("Akun") }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Person, "Profil & Informasi Akun", "Lihat data akun dan aktivitasmu") {
                        if (!navController.popBackStack(Screen.Profile.route, false)) {
                            navController.navigate(Screen.Profile.route)
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingsRow(Icons.Filled.Lock, "Lupa atau Ubah Kata Sandi", "Atur ulang kata sandi lewat kode OTP") { navController.navigate(Screen.ForgotPassword.route) }
                }
            }
            item { SettingsSectionLabel("Tampilan") }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = darkTheme,
                                role = Role.Switch,
                                onValueChange = onDarkThemeChange
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = themeRotation }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tema antarmuka", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (darkTheme) "Obsidian · gelap" else "Studio · terang",
                                color = MutedSlate,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
            item { SettingsSectionLabel("Informasi") }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Help, "Bantuan & FAQ", "Panduan penggunaan aplikasi") { showFaq = true }
                    HorizontalDivider(color = CardBorder)
                    SettingsRow(Icons.Filled.Info, "Tentang Trifhop", "Versi $versionName") { showAbout = true }
                }
            }
            item {
                SettingsCard {
                    SettingsRow(Icons.Filled.Logout, "Keluar", "Akhiri sesi pada perangkat ini", tint = ErrorRed, showChevron = false) { showLogout = true }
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

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(SoftNeutral, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.ShoppingBag,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = { Text("Trifhop", fontWeight = FontWeight.Bold, color = Charcoal) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Versi $versionName", color = MutedSlate, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Marketplace thrift untuk membeli dan menjual barang layak pakai dengan aman.",
                        color = MutedSlate,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Pembayaran ditahan hingga barang diterima, sehingga pembeli dan penjual sama-sama terlindungi.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text("Tutup", color = IndigoPrimary, fontWeight = FontWeight.Bold)
                }
            },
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
private fun SettingsSectionLabel(text: String) {
    StudioEyebrow(
        text = text,
        modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 1.dp),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp), content = content)
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = IndigoPrimary,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (tint == ErrorRed) ErrorRed.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = if (tint == ErrorRed) ErrorRed else Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = MutedSlate, fontSize = 11.sp)
            }
            if (showChevron) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MutedSlate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
