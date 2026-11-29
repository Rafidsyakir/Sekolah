package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.ReferralData
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointsScreen(navController: NavController, userPreferences: UserPreferences) {
    var data by remember { mutableStateOf<ReferralData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            error = "Silakan login terlebih dahulu."
            isLoading = false
            return@LaunchedEffect
        }
        runCatching { RetrofitClient.apiService.getReferral("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    data = body.data
                } else {
                    error = body?.message ?: "Gagal memuat poin."
                }
            }
            .onFailure { error = it.localizedMessage }
        isLoading = false
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TopAppBar(
                title = { Text("Poin & Referral", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = IndigoPrimary)
            }
            return@Scaffold
        }

        LazyColumn(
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
                        Text(
                            it,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = IndigoPrimary)
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text("Saldo Poin", color = SurfaceWhite.copy(alpha = 0.8f), fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("${data?.points ?: 0} poin", color = SurfaceWhite, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(6.dp))
                        Text("1 poin = Rp 500 saat checkout", color = SurfaceWhite.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Kode Referral Kamu", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                                onClick = {
                                    data?.referralCode?.let { clipboard.setText(AnnotatedString(it)) }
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
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Cara Kerja", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("• ${data?.rules?.earnPerOrder ?: "1 poin tiap Rp 10.000 pesanan selesai"}", color = MutedSlate, fontSize = 11.sp)
                        Text("• ${data?.rules?.referralBonus ?: "Bonus 50 poin dari referral"}", color = MutedSlate, fontSize = 11.sp)
                        Text("• ${data?.rules?.redeemRate ?: "1 poin = Rp 500, maksimal 50% subtotal"}", color = MutedSlate, fontSize = 11.sp)
                    }
                }
            }

            item {
                Text("Riwayat Poin", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (data?.history.isNullOrEmpty()) {
                item {
                    Text("Belum ada riwayat poin.", color = MutedSlate, fontSize = 12.sp)
                }
            } else {
                items(data?.history.orEmpty()) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(SurfaceWhite, RoundedCornerShape(12.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.description ?: "Poin", color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(entry.createdAt?.take(10) ?: "", color = MutedSlate, fontSize = 10.sp)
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
