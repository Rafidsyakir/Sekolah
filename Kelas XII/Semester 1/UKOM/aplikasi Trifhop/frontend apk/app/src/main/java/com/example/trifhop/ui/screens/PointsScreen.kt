package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.ReferralData
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.formatApiDate
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointsScreen(navController: NavController, userPreferences: UserPreferences) {
    var data by remember { mutableStateOf<ReferralData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var needsLogin by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(refreshKey) {
        isLoading = true
        error = null
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            needsLogin = true
            isLoading = false
            return@LaunchedEffect
        }
        needsLogin = false
        runCatching { RetrofitClient.apiService.getReferral("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    data = body.data
                } else {
                    error = "Gagal memuat poin. Periksa koneksi internetmu."
                }
            }
            .onFailure { error = "Gagal memuat poin. Periksa koneksi internetmu." }
        isLoading = false
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TrifhopTopBar(
                title = { Text("Poin & referral", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = IndigoPrimary)
            }
            needsLogin -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.Star, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("Masuk diperlukan", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Masuk untuk melihat poin dan kode referralmu.",
                    color = MutedSlate,
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { navController.navigate(Screen.Login.route) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) { Text("Masuk") }
            }
            data == null && error != null -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.Star, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("Gagal memuat poin", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    error ?: "Periksa koneksi internetmu lalu coba lagi.",
                    color = MutedSlate,
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { refreshKey++ },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) { Text("Coba lagi") }
            }
            else -> LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            error?.let {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                it,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp
                            )
                            TextButton(onClick = { refreshKey++ }) {
                                Text(
                                    "Coba lagi",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TrifhopForest),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 30.dp, y = (-38).dp)
                                .size(126.dp)
                                .background(StudioMintOnDark.copy(alpha = 0.10f), CircleShape)
                        )
                        Column(Modifier.fillMaxWidth().padding(20.dp)) {
                            StudioEyebrow("Poin reward", color = StudioMintOnDark)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (data?.points ?: 0).toString() + " poin",
                                color = OnDark,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp
                            )
                            Spacer(Modifier.height(7.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    "1 poin = Rp 500 saat checkout",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Kode referral kamu", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = InputFill,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    data?.referralCode ?: "-",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    color = Charcoal,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                enabled = !data?.referralCode.isNullOrBlank(),
                                onClick = {
                                    data?.referralCode?.let {
                                        clipboard.setText(AnnotatedString(it))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Kode referral disalin.")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Salin", color = IndigoPrimary, fontSize = 12.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Bagikan kode ini. Kamu dapat ${data?.rules?.referralBonus ?: "50 poin"} saat teman menyelesaikan pesanan pertamanya.",
                            color = MutedSlate,
                            fontSize = 11.sp
                        )
                        if ((data?.referredCount ?: 0) > 0) {
                            Spacer(Modifier.height(6.dp))
                            Text("${data?.referredCount} teman sudah bergabung", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Cara kerja", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("• ${data?.rules?.earnPerOrder ?: "1 poin tiap Rp 10.000 pesanan selesai"}", color = MutedSlate, fontSize = 11.sp)
                        Text("• ${data?.rules?.referralBonus ?: "Bonus 50 poin dari referral"}", color = MutedSlate, fontSize = 11.sp)
                        Text("• ${data?.rules?.redeemRate ?: "1 poin = Rp 500, maksimal 50% subtotal"}", color = MutedSlate, fontSize = 11.sp)
                    }
                }
            }

            item {
                Text("Riwayat poin", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (data?.history.isNullOrEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceWhite, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = MutedSlate.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Belum ada riwayat poin",
                            color = Charcoal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Poin dari pesanan selesai dan referral akan tampil di sini.",
                            color = MutedSlate,
                            fontSize = 11.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(data?.history.orEmpty()) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(SurfaceWhite, RoundedCornerShape(12.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.description ?: "Poin", color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(formatApiDate(entry.createdAt, ""), color = MutedSlate, fontSize = 10.sp)
                        }
                        Text(
                            (if (entry.points > 0) "+" else "") + entry.points,
                            color = if (entry.points > 0) SuccessGreen else ErrorRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        }
    }
}
