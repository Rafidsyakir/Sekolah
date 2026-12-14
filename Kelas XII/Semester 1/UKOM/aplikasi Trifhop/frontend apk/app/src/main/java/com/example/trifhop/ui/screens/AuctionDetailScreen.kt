package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Auction
import com.example.trifhop.data.model.AuctionBid
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.repository.OrderRepository
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.AuctionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionDetailScreen(
    navController: NavController,
    userPreferences: UserPreferences,
    orderRepository: OrderRepository,
    auctionId: Int
) {
    val viewModel: AuctionViewModel = viewModel()
    val state by viewModel.detailState.collectAsState()
    val auction = state.auction
    val token = userPreferences.getToken()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var remaining by remember { mutableLongStateOf(0L) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showBidDialog by remember { mutableStateOf(false) }
    var showBuyoutDialog by remember { mutableStateOf(false) }
    var showAddressDialog by remember { mutableStateOf(false) }
    var selectedAddressId by remember { mutableIntStateOf(0) }
    var endRefreshDone by remember(auctionId) { mutableStateOf(false) }
    var paymentUrl by remember { mutableStateOf<String?>(null) }
    var isCreatingPayment by remember { mutableStateOf(false) }
    var isCheckingPayment by remember { mutableStateOf(false) }

    LaunchedEffect(auctionId, token) {
        viewModel.loadDetail(auctionId, token)
    }

    LaunchedEffect(auction?.id) {
        remaining = auction?.remainingSeconds ?: 0L
    }

    LaunchedEffect(auction?.id) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    LaunchedEffect(auction?.id, auction?.remainingSeconds) {
        remaining = auction?.remainingSeconds ?: 0L
        while (remaining > 0) {
            delay(1000)
            remaining -= 1
        }
    }

    LaunchedEffect(remaining, auction?.status) {
        if (remaining <= 0 && auction?.status == "active" && !endRefreshDone) {
            endRefreshDone = true
            delay(1500)
            viewModel.loadDetail(auctionId, token, showLoading = false)
        }
    }

    LaunchedEffect(showAddressDialog, state.addresses) {
        if (showAddressDialog && selectedAddressId == 0) {
            selectedAddressId = state.addresses.firstOrNull { it.isDefault }?.id
                ?: state.addresses.firstOrNull()?.id
                ?: 0
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearDetailMessage()
    }

    LaunchedEffect(auctionId, token) {
        while (true) {
            delay(20000)
            val current = viewModel.detailState.value
            if (current.auction?.status == "active" && !current.isSubmitting) {
                viewModel.loadDetail(auctionId, token, showLoading = false)
            }
        }
    }

    fun openAddressDialog() {
        val currentToken = token
        if (currentToken.isNullOrBlank()) {
            navController.navigate(Screen.Login.route)
            return
        }
        selectedAddressId = 0
        showAddressDialog = true
        viewModel.loadAddresses(currentToken)
    }

    fun startPayment(orderId: Int?) {
        if (orderId == null) return
        val currentToken = token
        if (currentToken.isNullOrBlank()) {
            navController.navigate(Screen.Login.route)
            return
        }
        if (isCreatingPayment) return
        scope.launch {
            isCreatingPayment = true
            val result = orderRepository.createCheckoutInvoice(currentToken, orderId)
            isCreatingPayment = false
            val url = result.getOrNull()?.paymentUrlOrInvoiceUrl
            if (result.isSuccess && !url.isNullOrBlank()) {
                paymentUrl = url
            } else {
                snackbarHostState.showSnackbar(result.exceptionOrNull()?.message ?: "Gagal membuat pembayaran.")
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TrifhopTopBar(
                title = { Text("Detail Lelang", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                actions = {
                    if (auction != null && auction.status == "active") {
                        IconButton(onClick = {
                            val currentToken = token
                            if (currentToken.isNullOrBlank()) navController.navigate(Screen.Login.route)
                            else viewModel.toggleWatch(currentToken, auction.id)
                        }) {
                            Icon(
                                imageVector = if (auction.isWatching) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Pantau lelang",
                                tint = if (auction.isWatching) ErrorRed else Charcoal
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (auction != null) {
                AuctionDetailBottomBar(
                    auction = auction,
                    remaining = remaining,
                    isSubmitting = state.isSubmitting || isCreatingPayment,
                    isLoggedIn = userPreferences.isLoggedIn() && auction.viewerId != null,
                    onBid = {
                        if (userPreferences.isLoggedIn()) showBidDialog = true
                        else navController.navigate(Screen.Login.route)
                    },
                    onBuyout = {
                        if (userPreferences.isLoggedIn()) showBuyoutDialog = true
                        else navController.navigate(Screen.Login.route)
                    },
                    onManage = { navController.navigate(Screen.MyAuctions.route) },
                    onPay = { startPayment(auction.orderId) },
                    onRelist = {
                        val currentToken = token
                        if (currentToken.isNullOrBlank()) navController.navigate(Screen.Login.route)
                        else viewModel.relistFromDetail(currentToken, auction.id)
                    },
                    onEdit = { navController.navigate(Screen.EditAuction.createRoute(auction.id)) },
                    onViewOrder = {
                        val orderId = auction.orderId
                        if (orderId != null) navController.navigate(Screen.OrderTracking.createRoute(orderId))
                    },
                    onLogin = { navController.navigate(Screen.Login.route) }
                )
            }
        }
    ) { padding ->
        when {
            state.isLoading && auction == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            }
            auction == null -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Lelang tidak bisa dibuka", color = Charcoal, fontWeight = FontWeight.Bold)
                        Text(state.error ?: "Periksa koneksi internetmu lalu coba lagi.", color = MutedSlate, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { viewModel.loadDetail(auctionId, token) }, colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)) {
                            Text("Coba lagi")
                        }
                    }
                }
            }
            else -> {
                AuctionDetailContent(
                    auction = auction,
                    remaining = remaining,
                    nowMillis = nowMillis,
                    modifier = Modifier.fillMaxSize().padding(padding),
                    onSellerClick = { navController.navigate(Screen.Store.createRoute(auction.sellerId)) },
                    onProductClick = { auction.product?.let { navController.navigate(Screen.ProductDetail.createRoute(it.id)) } },
                    onChangeAddress = { openAddressDialog() }
                )
            }
        }
    }

    if (showBidDialog && auction != null) {
        AuctionBidDialog(
            auction = auction,
            isSubmitting = state.isSubmitting,
            onDismiss = { showBidDialog = false },
            onSubmit = { amount ->
                val currentToken = token
                if (currentToken.isNullOrBlank()) {
                    showBidDialog = false
                    navController.navigate(Screen.Login.route)
                } else {
                    showBidDialog = false
                    viewModel.placeBid(currentToken, auction.id, amount)
                }
            }
        )
    }

    if (showAddressDialog && auction != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) showAddressDialog = false },
            icon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = IndigoPrimary) },
            title = { Text("Alamat pengiriman", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Pilih alamat tujuan untuk pesanan lelang ini. Alamat dapat diubah sebelum pembayaran.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.isLoadingAddresses) {
                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(28.dp))
                        }
                    } else if (state.addresses.isEmpty()) {
                        Surface(color = InputFill, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                "Belum ada alamat tersimpan. Tambahkan alamat pengiriman terlebih dahulu.",
                                color = MutedSlate,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                            state.addresses.forEach { address ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable { selectedAddressId = address.id },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedAddressId == address.id) IndigoPrimary.copy(alpha = 0.07f) else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedAddressId == address.id) IndigoPrimary.copy(alpha = 0.45f) else CardBorder
                                    )
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                        RadioButton(
                                            selected = selectedAddressId == address.id,
                                            onClick = { selectedAddressId = address.id }
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                (address.label?.takeIf { it.isNotBlank() } ?: "Alamat") + " - " + address.recipientName,
                                                color = Charcoal,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(address.phone, color = MutedSlate, fontSize = 10.sp)
                                            Text(address.fullAddress, color = MutedSlate, fontSize = 10.sp, lineHeight = 15.sp)
                                            if (address.isDefault) {
                                                Text("Alamat utama", color = SuccessGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (state.addresses.isEmpty() && !state.isLoadingAddresses) {
                    Button(
                        onClick = {
                            showAddressDialog = false
                            navController.navigate(Screen.Address.route)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) { Text("Tambah alamat") }
                } else {
                    Button(
                        onClick = {
                            val currentToken = token
                            if (currentToken.isNullOrBlank()) {
                                showAddressDialog = false
                                navController.navigate(Screen.Login.route)
                            } else if (selectedAddressId != 0) {
                                viewModel.updateShippingAddress(currentToken, auction.id, selectedAddressId)
                                showAddressDialog = false
                            }
                        },
                        enabled = selectedAddressId != 0 && !state.isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Simpan alamat")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddressDialog = false }, enabled = !state.isSubmitting) { Text("Batal") }
            }
        )
    }

    if (showBuyoutDialog && auction != null) {
        AlertDialog(
            onDismissRequest = { showBuyoutDialog = false },
            icon = { Icon(Icons.Filled.FlashOn, contentDescription = null, tint = WarningOrange) },
            title = { Text("Beli langsung sekarang?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Kamu akan membeli barang ini seharga " + (auction.formattedBuyout() ?: "-") +
                        " tanpa menunggu lelang berakhir. Pesanan langsung dibuat untukmu.",
                    color = MutedSlate,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBuyoutDialog = false
                        val currentToken = token
                        if (currentToken.isNullOrBlank()) navController.navigate(Screen.Login.route)
                        else viewModel.buyout(currentToken, auction.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) { Text("Ya, beli langsung") }
            },
            dismissButton = { TextButton(onClick = { showBuyoutDialog = false }) { Text("Batal") } }
        )
    }

    val currentPaymentUrl = paymentUrl
    if (currentPaymentUrl != null) {
        MidtransPaymentDialog(
            paymentUrl = currentPaymentUrl,
            isChecking = isCheckingPayment,
            onClose = { paymentUrl = null },
            onCheckStatus = {
                val currentToken = token
                val orderId = auction?.orderId
                if (currentToken.isNullOrBlank() || orderId == null) {
                    paymentUrl = null
                } else {
                    scope.launch {
                        isCheckingPayment = true
                        orderRepository.checkPaymentStatus(currentToken, orderId)
                        isCheckingPayment = false
                        paymentUrl = null
                        viewModel.loadDetail(auctionId, currentToken, showLoading = false)
                        navController.navigate(Screen.OrderTracking.createRoute(orderId))
                    }
                }
            }
        )
    }
}

@Composable
private fun AuctionDetailContent(
    auction: Auction,
    remaining: Long,
    nowMillis: Long,
    modifier: Modifier = Modifier,
    onSellerClick: () -> Unit,
    onProductClick: () -> Unit,
    onChangeAddress: () -> Unit
) {
    val product = auction.product
    Column(modifier.verticalScroll(rememberScrollState())) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.08f)
                .background(InputFill)
        ) {
            if (product != null) {
                AsyncImage(
                    model = product.getFullImageUrl(ApiConfig.getBaseUrl()),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                color = Color(auction.statusColor()),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (auction.isLive()) "LIVE AUCTION" else auction.statusLabel.uppercase(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (auction.extensionCount > 0) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                    color = Color(0xCC0B1F3A),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Diperpanjang", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (auction.bidsCount == 0) "Harga awal" else "Tawaran tertinggi", color = MutedSlate, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(auction.formattedPrice(), color = IndigoPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = if (auction.isLive()) WarningOrange.copy(alpha = 0.12f) else InputFill, shape = RoundedCornerShape(8.dp)) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = if (auction.isLive()) WarningOrange else MutedSlate, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (auction.isLive()) "Berakhir dalam " + formatCountdown(remaining) else auction.statusLabel,
                                    color = if (auction.isLive()) WarningOrange else MutedSlate,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(auction.bidsCount.toString() + " penawaran", color = MutedSlate, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("Bid minimum berikutnya", color = MutedSlate, fontSize = 10.sp)
                            Text(auction.formattedMinNextBid(), color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Kelipatan bid", color = MutedSlate, fontSize = 10.sp)
                            Text(formatRupiah(auction.minIncrement), color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onProductClick),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(product?.name ?: "Barang lelang", color = Charcoal, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniInfoChip(conditionLabel(product?.condition))
                        if (!product?.size.isNullOrBlank()) MiniInfoChip("Ukuran " + product?.size)
                        MiniInfoChip("1 barang")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        product?.description?.takeIf { it.isNotBlank() } ?: "Penjual belum menambahkan deskripsi.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onSellerClick),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).background(IndigoPrimary.copy(alpha = 0.10f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, tint = IndigoPrimary)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(auction.seller?.name ?: "Penjual", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text((auction.seller?.badge ?: "Penjual Trifhop"), color = MutedSlate, fontSize = 10.sp)
                    }
                    Text("Kunjungi toko", color = IndigoPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(18.dp))
                }
            }

            if (auction.buyoutPrice != null && auction.status == "active") {
                Spacer(Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = IndigoPrimary.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.22f))
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FlashOn, contentDescription = null, tint = IndigoPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Beli langsung", color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Lewati lelang dengan " + auction.formattedBuyout(), color = IndigoPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("Tanpa menunggu", color = MutedSlate, fontSize = 9.sp)
                    }
                }
            }

            if (auction.status == "rejected" && !auction.rejectionReason.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                AuctionReasonCard(
                    title = "Lelang ditolak admin",
                    reason = auction.rejectionReason,
                    hint = "Perbaiki lelang lalu kirim ulang untuk review."
                )
            }

            if (auction.status == "cancelled" && !auction.cancellationReason.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                AuctionReasonCard(
                    title = "Lelang dibatalkan",
                    reason = auction.cancellationReason,
                    hint = "Kamu dapat menayangkan ulang lelang ini dari menu Lelang Saya."
                )
            }

            if ((auction.isEnded() && auction.status != "cancelled") || auction.winner != null) {
                Spacer(Modifier.height(12.dp))
                AuctionResultCard(auction, nowMillis = nowMillis, onChangeAddress = onChangeAddress)
            }

            Spacer(Modifier.height(16.dp))
            Text("Riwayat Penawaran", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (auction.bids.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(24.dp))
                        Text("Belum ada bid. Jadilah penawar pertama!", color = MutedSlate, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column {
                        auction.bids.take(10).forEachIndexed { index, bid ->
                            AuctionBidRow(bid = bid, isTop = index == 0 && auction.status == "active")
                            if (index < auction.bids.take(10).lastIndex) HorizontalDivider(color = CardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                InfoFooter(Icons.Outlined.LocalShipping, "Ongkir estimasi " + auction.formattedShipping(), Modifier.weight(1f))
                InfoFooter(Icons.Outlined.Payments, "Pembayaran aman", Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AuctionResultCard(auction: Auction, nowMillis: Long, onChangeAddress: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (auction.isWinner) SuccessGreen.copy(alpha = 0.07f) else SurfaceWhite,
        border = BorderStroke(1.dp, if (auction.isWinner) SuccessGreen.copy(alpha = 0.35f) else CardBorder)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (auction.isWinner) Icons.Filled.EmojiEvents else Icons.Filled.Flag,
                    contentDescription = null,
                    tint = if (auction.isWinner) SuccessGreen else IndigoPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (auction.isWinner) "Kamu memenangkan lelang ini!" else "Lelang sudah selesai",
                    color = Charcoal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = auction.winner?.let { "Pemenang: " + it.name + " · " + auction.formattedPrice() }
                    ?: "Belum ada pemenang untuk lelang ini.",
                color = MutedSlate,
                fontSize = 12.sp
            )
            if (auction.isSeller && auction.winner != null) {
                Spacer(Modifier.height(8.dp))
                val paid = auction.isPaid()
                Text(
                    if (paid) "Pembayaran pemenang sudah lunas." else "Menunggu pembayaran pemenang.",
                    color = if (paid) SuccessGreen else WarningOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val sellerDeadline = auction.paymentDeadlineText()
                if (!paid && sellerDeadline != null) {
                    Text(
                        "Batas bayar " + sellerDeadline + " · sisa " + auction.paymentCountdownText(nowMillis),
                        color = MutedSlate,
                        fontSize = 10.sp
                    )
                }
            }

            if (auction.isWinner) {
                Spacer(Modifier.height(8.dp))
                val paid = auction.isPaid()
                val deadlineText = auction.paymentDeadlineText()
                Text(
                    when {
                        paid -> "Pembayaran diterima. Pesananmu akan segera diproses penjual."
                        deadlineText != null -> "Bayar sebelum " + deadlineText + " · sisa " + auction.paymentCountdownText(nowMillis)
                        else -> "Selesaikan pembayaran sebelum batas waktu agar pesanan tidak dibatalkan."
                    },
                    color = when {
                        paid -> SuccessGreen
                        auction.paymentRemainingAt(nowMillis) <= 0 -> ErrorRed
                        else -> WarningOrange
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Alamat pengiriman", color = Charcoal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        if (!auction.shippingAddress.isNullOrBlank()) {
                            Text(
                                auction.shippingRecipient ?: "Penerima",
                                color = Charcoal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(auction.shippingAddress, color = MutedSlate, fontSize = 10.sp, lineHeight = 15.sp)
                        } else {
                            Text(
                                "Alamat belum tersedia. Pilih alamat pengiriman agar pesanan dapat diproses.",
                                color = WarningOrange,
                                fontSize = 10.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Text(
                            "Ongkir estimasi " + auction.formattedShipping(),
                            color = MutedSlate,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        val paymentStatus = auction.orderPaymentStatus?.lowercase()
                        val canChangeAddress = auction.orderId != null &&
                            paymentStatus !in listOf("paid", "settlement", "capture", "success", "refunded")
                        if (canChangeAddress) {
                            TextButton(
                                onClick = onChangeAddress,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(Icons.Filled.EditLocationAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ubah alamat", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuctionReasonCard(title: String, reason: String, hint: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ErrorRed.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(5.dp))
            Text(reason, color = Charcoal, fontSize = 11.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(hint, color = MutedSlate, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun AuctionBidRow(bid: AuctionBid, isTop: Boolean) {
    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(30.dp).background(if (isTop) IndigoPrimary.copy(alpha = 0.12f) else InputFill, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text((bid.userName.take(1).ifBlank { "P" }).uppercase(), color = if (isTop) IndigoPrimary else MutedSlate, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(bid.userName.ifBlank { "Pembeli" }, color = Charcoal, fontSize = 12.sp, fontWeight = if (isTop) FontWeight.Bold else FontWeight.Medium)
            Text(if (bid.isBuyout) "Beli langsung" else "Bid", color = MutedSlate, fontSize = 9.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(formatRupiah(bid.amount), color = if (isTop) IndigoPrimary else Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (isTop) Text("Tertinggi", color = SuccessGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun conditionLabel(value: String?): String {
    return when (value?.lowercase()) {
        "new" -> "Baru"
        "like-new", "like_new", "like new" -> "Seperti baru"
        "good" -> "Baik"
        "used" -> "Bekas"
        "worn" -> "Layak pakai"
        null, "" -> "Kondisi tidak dicantumkan"
        else -> value.replace("-", " ").replaceFirstChar { it.uppercase() }
    }
}

@Composable
private fun MiniInfoChip(text: String) {
    Surface(color = InputFill, shape = RoundedCornerShape(6.dp)) {
        Text(text, color = MutedSlate, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun InfoFooter(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = MutedSlate, fontSize = 9.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun AuctionDetailBottomBar(
    auction: Auction,
    remaining: Long,
    isSubmitting: Boolean,
    isLoggedIn: Boolean,
    onBid: () -> Unit,
    onBuyout: () -> Unit,
    onManage: () -> Unit,
    onPay: () -> Unit,
    onRelist: () -> Unit,
    onEdit: () -> Unit,
    onViewOrder: () -> Unit,
    onLogin: () -> Unit
) {
    Surface(color = SurfaceWhite, shadowElevation = 10.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                auction.isSeller -> {
                    when {
                        auction.canRelistNow() -> {
                            Button(
                                onClick = onRelist,
                                enabled = !isSubmitting,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lelang Lagi", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onManage,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IndigoPrimary)
                            ) { Text("Kelola", color = IndigoPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        auction.status == "rejected" -> {
                            Button(
                                onClick = onEdit,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Perbaiki Lelang", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onManage,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, IndigoPrimary)
                            ) { Text("Kelola", color = IndigoPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                        else -> {
                            Button(
                                onClick = onManage,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                            ) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kelola lelang saya", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                auction.status == "active" && remaining > 0 && (!isLoggedIn || auction.canBid) -> {
                    Button(
                        onClick = if (isLoggedIn) onBid else onLogin,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isLoggedIn) "Tawar Sekarang" else "Masuk untuk Menawar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    if (auction.buyoutPrice != null) {
                        OutlinedButton(
                            onClick = onBuyout,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, IndigoPrimary)
                        ) {
                            Text("Beli Langsung", color = IndigoPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                auction.status == "active" && remaining > 0 && auction.isLeading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = SuccessGreen.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Kamu penawar tertinggi. Pantau terus sampai lelang berakhir.", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                auction.isWinner && auction.orderId != null && auction.isPaid() -> {
                    OutlinedButton(
                        onClick = onViewOrder,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SuccessGreen)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = SuccessGreen)
                        Spacer(Modifier.width(6.dp))
                        Text("Pesanan Sudah Dibayar · Lihat Pesanan", color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                auction.isWinner && auction.orderId != null -> {
                    Button(
                        onClick = onPay,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bayar Pesanan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                auction.status == "active" && remaining <= 0 -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = WarningOrange.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Waktu lelang habis. Menunggu hasil dari server...",
                            modifier = Modifier.padding(14.dp),
                            color = WarningOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = InputFill,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = when (auction.status) {
                                "pending_review" -> "Lelang menunggu review admin"
                                "rejected" -> "Lelang ditolak admin"
                                "active" -> "Lelang sedang berlangsung"
                                else -> "Lelang sudah berakhir"
                            },
                            modifier = Modifier.padding(14.dp),
                            color = MutedSlate,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuctionBidDialog(
    auction: Auction,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Long) -> Unit
) {
    var amountText by remember(auction.id, auction.minNextBid) { mutableStateOf(auction.minNextBid.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val amount = amountText.filter { it.isDigit() }.toLongOrNull()

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = { Icon(Icons.Filled.Gavel, contentDescription = null, tint = IndigoPrimary) },
        title = { Text("Pasang tawaran", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Bid minimum " + auction.formattedMinNextBid() + ". Tawaran tidak bisa dibatalkan setelah dipasang.",
                    color = MutedSlate,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { value ->
                        amountText = value.filter { it.isDigit() }.take(12)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nominal bid") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        if (error != null) {
                            Text(error.orEmpty(), color = ErrorRed)
                        } else {
                            Text("Kelipatan " + formatRupiah(auction.minIncrement), color = MutedSlate)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = Charcoal,
                        unfocusedTextColor = Charcoal,
                        cursorColor = IndigoPrimary
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Saldo tidak dipotong saat menawar. Pembayaran dilakukan hanya jika kamu menang.",
                    color = MutedSlate,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount
                    when {
                        value == null -> error = "Masukkan nominal bid."
                        value < auction.minNextBid -> error = "Bid minimal " + formatRupiah(auction.minNextBid) + "."
                        else -> onSubmit(value)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Pasang Bid", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        }
    )
}

private fun formatRupiah(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "Rp " + formatter.format(value)
}

private fun formatCountdown(seconds: Long): String {
    if (seconds <= 0) return "00:00:00"
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (days > 0) {
        "${days} hari ${hours} jam"
    } else {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
    }
}