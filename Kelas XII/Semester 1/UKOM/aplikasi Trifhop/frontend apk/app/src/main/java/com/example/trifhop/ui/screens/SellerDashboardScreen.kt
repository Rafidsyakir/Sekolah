package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.network.SellerStatsData
import com.example.trifhop.data.model.WalletTransaction
import com.example.trifhop.data.network.SellerOrder
import com.example.trifhop.data.network.SellerOrderItem
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.network.SellerShippingRequest
import com.example.trifhop.data.network.SellerStatsResponse
import com.example.trifhop.data.network.SellerEarningsResponse
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.SellerDashboardViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerDashboardScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val viewModel: SellerDashboardViewModel = viewModel()
    val uiState by viewModel.state.collectAsState()
    val token = userPreferences.getToken()

    LaunchedEffect(token) {
        if (!token.isNullOrBlank()) {
            viewModel.loadStats(token)
            viewModel.loadProducts(token)
            viewModel.loadOrders(token)
            viewModel.loadEarnings(token)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        "Dasbor Penjual",
                        fontWeight = FontWeight.Bold,
                        color = Charcoal,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.SellItem.route) }) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Tambah Produk",
                            tint = Charcoal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Tab Row
            val tabs = listOf("Ringkasan", "Produk", "Pesanan", "Pendapatan")
            var selectedTab by remember { mutableStateOf(0) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val active = selectedTab == index
                    val pillColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (active) MaterialTheme.colorScheme.primary
                                      else MaterialTheme.colorScheme.surface,
                        animationSpec = androidx.compose.animation.core.tween(220),
                        label = "seller_tab_bg"
                    )
                    val contentColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (active) MaterialTheme.colorScheme.onPrimary
                                      else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = androidx.compose.animation.core.tween(220),
                        label = "seller_tab_content"
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillColor)
                            .border(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                selectedTab = index
                                viewModel.setSelectedTab(index)
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (index) {
                                0 -> Icons.Outlined.Dashboard
                                1 -> Icons.Outlined.Inventory2
                                2 -> Icons.Outlined.ShoppingBag
                                else -> Icons.Outlined.AccountBalanceWallet
                            },
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }
            }

            // Content
            when (selectedTab) {
                0 -> OverviewTab(
                    stats = uiState.stats?.data,
                    error = uiState.error,
                    onRefresh = { token?.let { viewModel.loadStats(it) } },
                    onAddProduct = { navController.navigate(Screen.SellItem.route) },
                    onSeeOrders = { selectedTab = 2; viewModel.setSelectedTab(2) },
                    onWithdraw = { navController.navigate(Screen.Wallet.route) },
                    onSeeReport = { selectedTab = 3; viewModel.setSelectedTab(3) }
                )
                1 -> ProductsTab(
                    viewModel = viewModel,
                    error = uiState.error,
                    onAddProduct = { navController.navigate(Screen.SellItem.route) },
                    onRetry = { token?.let { viewModel.loadProducts(it) } }
                )
                2 -> OrdersTab(
                    viewModel = viewModel,
                    error = uiState.error,
                    onRetry = { token?.let { viewModel.loadOrders(it) } }
                )
                3 -> EarningsTab(
                    viewModel = viewModel,
                    error = uiState.error,
                    onWithdraw = { navController.navigate(Screen.Wallet.route) },
                    onRetry = { token?.let { viewModel.loadEarnings(it) } }
                )
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════════
//   TAB: OVERVIEW
// ════════════════════════════════════════════════════════════════════════════════
@Composable
fun OverviewTab(
    stats: SellerStatsData?,
    error: String?,
    onRefresh: () -> Unit,
    onAddProduct: () -> Unit,
    onSeeOrders: () -> Unit,
    onWithdraw: () -> Unit,
    onSeeReport: () -> Unit
) {
    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    fun formatRupiah(amount: Double) = "Rp ${formatter.format(amount.toLong())}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (stats == null) {
                if (error != null) {
                    DashboardError(message = error, onRetry = onRefresh)
                } else {
                    CircularProgressIndicator(color = TrifhopBlue, modifier = Modifier.fillMaxWidth().wrapContentHeight().padding(top = 100.dp).align(Alignment.CenterHorizontally))
                }
                return@Box
            }

            // Welcome hero — stays obsidian in both themes, like the admin studio.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = TrifhopForest,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shadowElevation = 0.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 30.dp, y = (-42).dp)
                            .size(130.dp)
                            .background(StudioLavenderOnDark.copy(alpha = 0.12f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-18).dp, y = 38.dp)
                            .size(84.dp)
                            .background(StudioMintOnDark.copy(alpha = 0.08f), CircleShape)
                    )
                    Column(modifier = Modifier.padding(22.dp)) {
                        StudioEyebrow("Ruang penjual", color = StudioMintOnDark)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            "Selamat datang kembali",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = OnDark
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Kelola stok, pesanan, dan pendapatan tokomu dari satu tempat.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = Color.White.copy(alpha = 0.66f)
                        )
                    }
                }
            }

            // Stats Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(title = "Total Produk", value = "${stats.products.total}", subtitle = "Aktif: ${stats.products.active}", icon = Icons.Outlined.Inventory2, color = TrifhopBlue, modifier = Modifier.weight(1f))
                StatCard(title = "Pesanan Baru", value = "${stats.orders.pending}", subtitle = "Diproses: ${stats.orders.processing}", icon = Icons.Outlined.ShoppingBag, color = WarningOrange, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(title = "Saldo Tersedia", value = formatRupiah(stats.earnings.availableBalance), subtitle = "Total: ${formatRupiah(stats.earnings.totalEarnings)}", icon = Icons.Outlined.AccountBalanceWallet, color = SuccessGreen, modifier = Modifier.weight(1f))
                StatCard(title = "Perlu Tinjauan", value = "${stats.products.pending_review}", subtitle = "Ditolak: ${stats.products.rejected}", icon = Icons.Outlined.RateReview, color = InfoBlue, modifier = Modifier.weight(1f))
            }

            // Quick Actions
            Spacer(Modifier.height(18.dp))
            StudioEyebrow("Alat penjual", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Aksi Cepat",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = Charcoal
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(title = "Tambah Produk", subtitle = "Jual barang baru", icon = Icons.Outlined.Add, color = TrifhopBlue, modifier = Modifier.weight(1f), onClick = onAddProduct)
                QuickActionCard(title = "Lihat Pesanan", subtitle = "Kelola pengiriman", icon = Icons.Outlined.LocalShipping, color = WarningOrange, modifier = Modifier.weight(1f), onClick = onSeeOrders)
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(title = "Tarik Saldo", subtitle = "Ambil dana tersedia", icon = Icons.Outlined.Payments, color = SuccessGreen, modifier = Modifier.weight(1f), onClick = onWithdraw)
                QuickActionCard(title = "Laporan Penjualan", subtitle = "Analisis performa", icon = Icons.Outlined.BarChart, color = InfoBlue, modifier = Modifier.weight(1f), onClick = onSeeReport)
            }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════════
//   TAB: PRODUK
// ════════════════════════════════════════════════════════════════════════════════
@Composable
fun ProductsTab(
    viewModel: SellerDashboardViewModel,
    error: String?,
    onAddProduct: () -> Unit,
    onRetry: () -> Unit
) {
    val uiState by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (uiState.products == null) {
            if (error != null) {
                DashboardError(message = error, onRetry = onRetry)
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TrifhopBlue) }
            }
        } else {
            val products = uiState.products?.data ?: emptyList()
            if (products.isEmpty()) {
                EmptyState(icon = Icons.Outlined.Inventory2, title = "Belum ada produk", subtitle = "Mulai jual barang pertamamu", actionText = "Tambah Produk", onActionClick = onAddProduct)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(products) { product -> SellerProductCard(product = product) }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════════
//   TAB: PESANAN
// ═══════════════════════════════════════════════════════════════════════════════
@Composable
fun OrdersTab(
    viewModel: SellerDashboardViewModel,
    error: String?,
    onRetry: () -> Unit
) {
    val uiState by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (uiState.orders == null) {
            if (error != null) {
                DashboardError(message = error, onRetry = onRetry)
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TrifhopBlue) }
            }
        } else {
            val orders = uiState.orders?.data ?: emptyList()
            if (orders.isEmpty()) {
                EmptyState(icon = Icons.Outlined.ShoppingBag, title = "Belum ada pesanan", subtitle = "Pesanan masuk akan tampil di sini", actionText = null, onActionClick = null)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(orders) { order ->
                        SellerOrderCard(
                            order = order,
                            onUpdated = {
                                UserPreferences(context).getToken()?.let { viewModel.loadOrders(it) }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
//   TAB: PENDAPATAN
// ═══════════════════════════════════════════════════════════════════════════════
@Composable
fun EarningsTab(
    viewModel: SellerDashboardViewModel,
    error: String?,
    onWithdraw: () -> Unit,
    onRetry: () -> Unit
) {
    val uiState by viewModel.state.collectAsState()

    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    fun formatRupiah(amount: Double) = "Rp ${formatter.format(amount.toLong())}"

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (uiState.earnings == null) {
            if (error != null) {
                DashboardError(message = error, onRetry = onRetry)
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TrifhopBlue) }
            }
        } else {
            val earnings = uiState.earnings?.data ?: emptyList()
            val summary = uiState.earnings?.summary

            // Balance Card
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = SuccessGreen, shadowElevation = 8.dp) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Saldo Tersedia", color = SurfaceWhite.copy(alpha = 0.9f), fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(formatRupiah(summary?.availableBalance ?: 0.0), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                    Spacer(Modifier.height(8.dp))
                    Text("Total Terkredit: ${formatRupiah(summary?.totalCredited ?: 0.0)}", color = SurfaceWhite.copy(alpha = 0.8f), fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Withdraw Button
            Button(
                onClick = onWithdraw,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
            ) {
                Icon(Icons.Outlined.Payments, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("Tarik Saldo", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
            }

            Spacer(Modifier.height(24.dp))

            // Transaction History
            Text("Riwayat Transaksi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Charcoal)
            Spacer(Modifier.height(12.dp))

            if (uiState.earnings?.data?.isEmpty() != false) {
                EmptyState(icon = Icons.Outlined.ReceiptLong, title = "Belum ada transaksi", subtitle = "Pendapatan akan muncul setelah pesanan selesai", actionText = null, onActionClick = null)
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(earnings) { transaction -> EarningsTransactionCard(transaction = transaction) }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════════
//   COMPONENTS
// ═══════════════════════════════════════════════════════════════════════════════
@Composable
fun DashboardError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(56.dp))
        Text("Gagal memuat data", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(message, color = MutedSlate, fontSize = 12.sp, textAlign = TextAlign.Center)
        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, TrifhopBlue)) {
            Text("Coba Lagi", color = TrifhopBlue, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(15.dp), contentAlignment = Alignment.CenterStart) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(color.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    title.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    color = MutedSlate
                )
                Spacer(Modifier.height(2.dp))
                Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Charcoal)
                Text(subtitle, fontSize = 10.sp, color = MutedSlate)
            }
        }
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 118.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Charcoal, textAlign = TextAlign.Center)
            Text(subtitle, fontSize = 10.sp, color = MutedSlate, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SellerProductCard(product: Product) {
    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).apply { maximumFractionDigits = 0 }
    val statusColor = when (product.reviewStatus) { "approved" -> SuccessGreen; "pending_review" -> WarningOrange; "rejected" -> ErrorRed; else -> MutedSlate }
    val statusText = when (product.reviewStatus) { "approved" -> "Aktif"; "pending_review" -> "Menunggu Tinjauan"; "rejected" -> "Ditolak"; else -> product.reviewStatus }

    Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(16.dp), color = SurfaceWhite, border = BorderStroke(1.dp, CardBorder)) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(painter = coil.compose.rememberAsyncImagePainter(model = product.getFullImageUrl(ApiConfig.getBaseUrl())), contentDescription = product.name, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(product.getFormattedPrice(), color = TrifhopBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.12f)) {
                        Text(text = statusText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
                    }
                    Text("Stok: ${product.stock}", color = MutedSlate, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun SellerOrderCard(order: SellerOrder, onUpdated: () -> Unit = {}) {
    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).apply { maximumFractionDigits = 0 }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var showResiDialog by remember { mutableStateOf(false) }
    var courierInput by remember { mutableStateOf(order.courier ?: "JNE") }
    var trackingInput by remember { mutableStateOf(order.trackingNumber ?: "") }
    var isSaving by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    if (showResiDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showResiDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Input Nomor Resi", color = Charcoal, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = courierInput, onValueChange = { courierInput = it.uppercase() }, label = { Text("Kurir (JNE / J&T / SiCepat)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = trackingInput, onValueChange = { trackingInput = it.trim() }, label = { Text("Nomor resi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Pembeli otomatis mendapat notifikasi berisi nomor resi.", color = MutedSlate, fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val token = UserPreferences(context).getToken()
                        if (token.isNullOrBlank() || courierInput.isBlank() || trackingInput.isBlank()) {
                            actionMessage = "Lengkapi kurir dan nomor resi"
                            return@Button
                        }
                        scope.launch {
                            isSaving = true
                            val result = runCatching {
                                RetrofitClient.apiService.setOrderShipping(
                                    "Bearer $token",
                                    order.id,
                                    SellerShippingRequest(courier = courierInput.trim(), courierService = order.courierService, trackingNumber = trackingInput.trim())
                                )
                            }.getOrNull()
                            isSaving = false
                            if (result?.isSuccessful == true && result.body()?.success == true) {
                                showResiDialog = false
                                actionMessage = null
                                onUpdated()
                            } else {
                                actionMessage = result?.body()?.message ?: "Gagal menyimpan resi"
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                ) { Text(if (isSaving) "Menyimpan..." else "Simpan") }
            },
            dismissButton = { TextButton(onClick = { if (!isSaving) showResiDialog = false }) { Text("Batal", color = MutedSlate) } }
        )
    }

    val statusColor = when (order.status) { "pending" -> WarningOrange; "packed" -> InfoBlue; "sent" -> TrifhopBlue; "finished" -> SuccessGreen; else -> MutedSlate }
    val statusText = when (order.status) { "pending" -> "Menunggu"; "packed" -> "Dikemas"; "sent" -> "Dikirim"; "finished" -> "Selesai"; else -> order.status }
    val isPaid = order.paymentStatus?.uppercase() in setOf("PAID", "SETTLEMENT", "CAPTURE", "SUCCESS", "SETTLED")
    val awaitingPayment = order.status == "pending" && !isPaid

    Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(16.dp), color = SurfaceWhite, border = BorderStroke(1.dp, CardBorder)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Invoice: ${order.invoiceCode}", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.12f)) {
                    Text(text = statusText, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column { Text("Pembeli", color = MutedSlate, fontSize = 10.sp); Text(order.customerName, color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                Column { Text("Total", color = MutedSlate, fontSize = 10.sp); Text("Rp ${formatter.format(order.sellerSubtotal.toLong())}", color = TrifhopBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Column { Text("Tanggal", color = MutedSlate, fontSize = 10.sp); Text(order.orderedAt.take(10), color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            }

            if (!order.trackingNumber.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("${order.courier ?: "Kurir"} • Resi ${order.trackingNumber}", color = InfoBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            actionMessage?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = ErrorRed, fontSize = 11.sp)
            }

            if (awaitingPayment) {
                Spacer(Modifier.height(8.dp))
                Text("Menunggu pembayaran pembeli. Pesanan akan otomatis dibatalkan setelah 24 jam.", color = WarningOrange, fontSize = 11.sp)
            }

            if (isPaid && (order.status == "pending" || order.status == "packed")) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.status == "pending") {
                        OutlinedButton(
                            onClick = {
                                val token = UserPreferences(context).getToken() ?: return@OutlinedButton
                                scope.launch {
                                    val result = runCatching { RetrofitClient.apiService.markOrderPacked("Bearer $token", order.id) }.getOrNull()
                                    if (result?.isSuccessful == true && result.body()?.success == true) {
                                        onUpdated()
                                    } else {
                                        actionMessage = result?.body()?.message ?: "Gagal menandai pesanan"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TrifhopBlue)
                        ) { Text("Tandai Dikemas", color = TrifhopBlue, fontSize = 11.sp) }
                    }
                    Button(
                        onClick = { actionMessage = null; showResiDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                    ) { Text(if (order.trackingNumber.isNullOrBlank()) "Input Resi" else "Ubah Resi", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
fun EarningsTransactionCard(transaction: WalletTransaction) {
    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).apply { maximumFractionDigits = 0 }
    val isCredit = transaction.type == "credit"
    val statusColor = when (transaction.status) { "completed" -> SuccessGreen; "pending" -> WarningOrange; "failed" -> ErrorRed; else -> MutedSlate }
    val statusText = when (transaction.status) { "completed" -> "Selesai"; "pending" -> "Menunggu"; "failed" -> "Gagal"; else -> transaction.status }

    Surface(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp), color = SurfaceWhite, border = BorderStroke(1.dp, CardBorder)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(transaction.description ?: "Transaksi", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Text(transaction.createdAt?.substring(0, 10) ?: "-", color = MutedSlate, fontSize = 11.sp) }
            Column(horizontalAlignment = Alignment.End) {
                Text("${if (isCredit) "+" else "-"}Rp ${formatter.format(transaction.amount.toLong())}", color = if (isCredit) SuccessGreen else ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.12f)) {
                    Text(text = statusText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = statusColor)
                }
            }
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, actionText: String?, onActionClick: (() -> Unit)?) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(icon, contentDescription = null, tint = MutedSlate.copy(alpha = 0.5f), modifier = Modifier.size(64.dp))
            Text(title, color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MutedSlate, fontSize = 13.sp, textAlign = TextAlign.Center)
            actionText?.let { text ->
                OutlinedButton(onClick = onActionClick!!, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, TrifhopBlue), colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(text, color = TrifhopBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
