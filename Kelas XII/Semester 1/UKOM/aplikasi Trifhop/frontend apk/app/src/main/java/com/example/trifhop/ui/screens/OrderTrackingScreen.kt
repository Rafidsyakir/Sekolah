package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Order
import com.example.trifhop.data.model.paymentCountdownText
import com.example.trifhop.data.model.paymentDeadlineMillis
import com.example.trifhop.data.model.paymentRemainingAt
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.repository.OrderRepository
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    navController: NavController,
    orderRepository: OrderRepository,
    userPreferences: UserPreferences,
    orderId: Int
) {
    var order by remember { mutableStateOf<Order?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var needsLogin by remember { mutableStateOf(false) }
    var isConfirming by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")).apply { maximumFractionDigits = 0 } }

    suspend fun loadOrder() {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            needsLogin = true
            errorMessage = "Masuk dulu untuk melihat detail pesanan."
            isLoading = false
            return
        }
        needsLogin = false
        try {
            val result = orderRepository.getOrderById(token, orderId)
            if (result.isSuccess) {
                order = result.getOrNull()
                errorMessage = null
            } else if (order == null) {
                errorMessage = "Gagal memuat pesanan. Periksa koneksi internetmu."
            }
        } catch (e: Exception) {
            if (order == null) {
                errorMessage = "Gagal memuat pesanan. Periksa koneksi internetmu."
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(orderId) {
        isLoading = true
        loadOrder()
    }

    LaunchedEffect(orderId) {
        while (true) {
            delay(10_000)
            loadOrder()
        }
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TrifhopTopBar(
                title = { Text("Detail Pesanan", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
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
            errorMessage != null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    if (needsLogin) "Masuk diperlukan" else "Gagal memuat pesanan",
                    color = Charcoal,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    errorMessage ?: "Periksa koneksi internetmu lalu coba lagi.",
                    color = MutedSlate,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (needsLogin) navController.navigate(Screen.Login.route)
                        else {
                            isLoading = true
                            scope.launch { loadOrder() }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) { Text(if (needsLogin) "Masuk" else "Coba lagi") }
            }
            order != null -> {
                val current = order!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Nomor invoice", color = MutedSlate, fontSize = 11.sp)
                                        Text("#${current.invoiceCode}", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OrderStatusBadge(current.status)
                                }
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = CardBorder)
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total pembayaran", color = MutedSlate, fontSize = 12.sp)
                                    Text("Rp ${formatter.format(current.totalPrice.toLong())}", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (current.status.lowercase() == "pending" &&
                        current.paymentStatus?.uppercase() !in setOf("PAID", "SETTLEMENT", "CAPTURE")
                    ) {
                        item { PaymentDeadlineCard(current) }
                    }

                    item {
                        TrackingCard(title = "Status Pengiriman", icon = Icons.Filled.LocalShipping) {
                            val steps = listOf(
                                Triple("pending", "Pesanan dibuat", "Pesanan diterima"),
                                Triple("packed", "Dikemas", "Penjual menyiapkan barang"),
                                Triple("sent", "Dikirim", "Paket dalam perjalanan"),
                                Triple("finished", "Selesai", "Pesanan telah diterima")
                            )
                            val rank = mapOf("pending" to 0, "packed" to 1, "sent" to 2, "finished" to 3)
                            val isCancelled = current.status.lowercase() == "cancelled"
                            val currentRank = rank[current.status.lowercase()] ?: 0
                            if (isCancelled) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ErrorRed.copy(alpha = 0.10f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = ErrorRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Pesanan dibatalkan dan tidak diproses lebih lanjut.",
                                            color = ErrorRed,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            steps.forEachIndexed { index, step ->
                                val active = !isCancelled && index <= currentRank
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(28.dp).background(if (active) IndigoPrimary else InputFill, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) Icon(Icons.Filled.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                        Text(step.second, color = if (active) Charcoal else MutedSlate, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                        Text(step.third, color = MutedSlate, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TrackingCard(title = "Informasi Pengiriman", icon = Icons.Filled.LocalShipping) {
                            Text(current.customerName, color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(current.customerPhone, color = MutedSlate, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(current.shippingAddress, color = Charcoal, fontSize = 13.sp, lineHeight = 19.sp)

                            if (!current.trackingNumber.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(shape = RoundedCornerShape(10.dp), color = IndigoPrimary.copy(alpha = 0.10f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${current.courier ?: "Kurir"}${if (current.courierService.isNullOrBlank()) "" else " • " + current.courierService}", color = IndigoPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Nomor resi: ${current.trackingNumber}", color = IndigoPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(current.trackingNumber.orEmpty()))
                                            scope.launch { snackbarHostState.showSnackbar("Nomor resi disalin") }
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin nomor resi", tint = IndigoPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        TrackingCard(title = "Produk Pesanan", icon = Icons.Filled.Payments) {
                            current.details?.forEach { detail ->
                                val product = detail.product
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = product?.getFullImageUrl(ApiConfig.BASE_URL),
                                        contentDescription = product?.name,
                                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(InputFill),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(product?.name ?: "Produk", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(if (detail.variant.isNullOrBlank()) "Jumlah: ${detail.quantity}" else "Jumlah: ${detail.quantity} • Varian ${detail.variant}", color = MutedSlate, fontSize = 11.sp)
                                    }
                                    Text("Rp ${formatter.format(detail.priceAtPurchase.toLong())}", color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (current.status.lowercase() in listOf("sent", "packed")) {
                        item {
                            val payment = current.paymentStatus?.uppercase(Locale.ROOT)
                            val paid = payment == "PAID" || payment == "SUCCESS" || payment == "SETTLEMENT" || payment == "CAPTURE"
                            if (paid) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = SuccessGreen.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = .25f))
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("Konfirmasi penerimaan", color = SuccessGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        Text("Konfirmasi setelah barang diterima agar saldo penjual masuk ke dompet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        Spacer(Modifier.height(12.dp))
                                        Button(
                                            onClick = { showConfirmDialog = true },
                                            enabled = !isConfirming,
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                        ) {
                                            if (isConfirming) CircularProgressIndicator(Modifier.size(18.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                                            else Text("Konfirmasi barang diterima", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isConfirming) showConfirmDialog = false },
            icon = {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Barang sudah diterima?") },
            text = {
                Text("Dengan mengonfirmasi, pesanan akan diselesaikan dan saldo diteruskan ke penjual. Pastikan barang sudah kamu terima dengan baik.")
            },
            confirmButton = {
                TextButton(
                    enabled = !isConfirming,
                    onClick = {
                        showConfirmDialog = false
                        scope.launch {
                            isConfirming = true
                            try {
                                val token = userPreferences.getToken()
                                if (token.isNullOrBlank()) {
                                    snackbarHostState.showSnackbar("Masuk dulu untuk mengonfirmasi pesanan.")
                                } else {
                                    val result = orderRepository.confirmReceived(token, orderId)
                                    if (result.isSuccess) {
                                        loadOrder()
                                        snackbarHostState.showSnackbar("Pesanan selesai. Terima kasih sudah berbelanja!")
                                    } else {
                                        snackbarHostState.showSnackbar("Gagal mengonfirmasi. Periksa koneksi lalu coba lagi.")
                                    }
                                }
                            } finally {
                                isConfirming = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (isConfirming) "Memproses..." else "Ya, sudah diterima",
                        color = SuccessGreen
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isConfirming,
                    onClick = { showConfirmDialog = false }
                ) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PaymentDeadlineCard(order: Order) {
    val deadline = order.paymentDeadlineMillis() ?: return
    var now by remember(order.id, deadline) { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(deadline) {
        while (System.currentTimeMillis() < deadline) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }

    val remaining = order.paymentRemainingAt(now)
    val expired = remaining <= 0
    TrackingCard(title = "Batas Pembayaran", icon = Icons.Filled.Payments) {
        Text(
            text = if (expired) "Batas pembayaran terlewat" else "Selesaikan pembayaran dalam " + order.paymentCountdownText(now),
            color = if (expired) ErrorRed else WarningOrange,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Pesanan otomatis dibatalkan dan stok dikembalikan jika belum dibayar 24 jam setelah dibuat.",
            color = MutedSlate,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun TrackingCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceWhite, border = BorderStroke(1.dp, CardBorder)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun OrderStatusBadge(status: String) {
    val (bg, fg, label) = when (status.lowercase()) {
        "pending" -> Triple(WarningOrange.copy(alpha = 0.15f), WarningOrange, "Menunggu")
        "packed" -> Triple(InfoBlue.copy(alpha = 0.14f), InfoBlue, "Dikemas")
        "sent" -> Triple(IndigoPrimary.copy(alpha = 0.14f), IndigoPrimary, "Dikirim")
        "finished" -> Triple(SuccessGreen.copy(alpha = 0.14f), SuccessGreen, "Selesai")
        "cancelled" -> Triple(ErrorRed.copy(alpha = 0.12f), ErrorRed, "Dibatalkan")
        else -> Triple(InputFill, MutedSlate, status)
    }
    Text(label, modifier = Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 6.dp), color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
}
