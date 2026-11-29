package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.AppNotification
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(navController: NavController, userPreferences: UserPreferences) {
    var selectedTab by remember { mutableStateOf(0) }
    var notifications by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var unreadCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            notifications = emptyList()
            unreadCount = 0
            isLoading = false
            return
        }
        isLoading = true
        runCatching { RetrofitClient.apiService.getNotifications("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    notifications = body.data
                    unreadCount = body.unreadCount
                    error = null
                } else {
                    error = body?.message ?: "Gagal memuat notifikasi"
                }
            }
            .onFailure { error = it.localizedMessage }
        isLoading = false
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TopAppBar(
                title = { Text("Notifikasi", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal) } },
                actions = {
                    if (unreadCount > 0) {
                        TextButton(onClick = {
                            scope.launch {
                                val token = userPreferences.getToken() ?: return@launch
                                runCatching { RetrofitClient.apiService.markAllNotificationsRead("Bearer $token") }
                                load()
                            }
                        }) { Text("Baca semua", color = IndigoPrimary, fontSize = 12.sp) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = SurfaceWhite, contentColor = IndigoPrimary) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pesanan", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Lainnya", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) })
            }

            val visible = notifications.filter {
                if (selectedTab == 0) it.type.startsWith("order") else !it.type.startsWith("order")
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = IndigoPrimary) }
                error != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(error ?: "Terjadi kesalahan", color = MutedSlate, fontSize = 13.sp)
                        OutlinedButton(onClick = { scope.launch { load() } }, shape = RoundedCornerShape(10.dp)) { Text("Coba lagi", color = IndigoPrimary) }
                    }
                }
                visible.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MutedSlate.copy(alpha = 0.5f), modifier = Modifier.size(56.dp))
                        Text(if (selectedTab == 0) "Belum ada aktivitas pesanan" else "Belum ada pesan atau promo", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (selectedTab == 0) "Update pesanan dan pengiriman akan tampil di sini." else "Pesan chat, promo, dan pengumuman akan tampil di sini.",
                            color = MutedSlate, fontSize = 12.sp
                        )
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visible, key = { it.id }) { notification ->
                        NotificationCard(notification) {
                            if (notification.readAt == null) {
                                scope.launch {
                                    val token = userPreferences.getToken() ?: return@launch
                                    runCatching { RetrofitClient.apiService.markNotificationRead("Bearer $token", notification.id) }
                                    load()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun notificationIcon(type: String): ImageVector = when {
    type.contains("shipped") -> Icons.Filled.LocalShipping
    type.contains("order") -> Icons.Filled.ShoppingBag
    type.contains("payment") -> Icons.Filled.Payments
    else -> Icons.Filled.Notifications
}

private fun notificationLabel(type: String): String = when {
    type.contains("shipped") -> "Pengiriman"
    type.contains("packed") -> "Dikemas"
    type.contains("order") -> "Pesanan"
    type.contains("payment") -> "Pembayaran"
    else -> "Info"
}

@Composable
private fun NotificationCard(notification: AppNotification, onClick: () -> Unit) {
    val unread = notification.readAt == null
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (unread) Color(0xFFF6F8FF) else SurfaceWhite,
        border = BorderStroke(1.dp, if (unread) IndigoPrimary.copy(alpha = 0.35f) else CardBorder)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(Color(0xFFEEF2FF), CircleShape), contentAlignment = Alignment.Center) {
                Icon(notificationIcon(notification.type), contentDescription = null, tint = IndigoPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(notification.title, color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Text(notification.body ?: "", color = MutedSlate, fontSize = 11.sp, lineHeight = 16.sp)
                notification.createdAt?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it.take(16).replace('T', ' '), color = MutedSlate, fontSize = 10.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(notificationLabel(notification.type), color = IndigoPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (unread) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.size(8.dp).background(IndigoPrimary, CircleShape))
                }
            }
        }
    }
}
