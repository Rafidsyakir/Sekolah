package com.example.trifhop.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.Discount
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.CartManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.OrderProduct
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.CouponRepository
import com.example.trifhop.data.repository.OrderRepository
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    navController: NavController,
    cartManager: CartManager,
    orderRepository: OrderRepository,
    userPreferences: UserPreferences,
    buyNowProductId: Int? = null,
    buyNowQuantity: Int = 1,
    buyNowVariant: String? = null
) {
    val isBuyNow = buyNowProductId != null
    var cartItems by remember(buyNowProductId) {
        mutableStateOf(
            if (buyNowProductId == null) cartManager.getCartItems()
            else emptyList()
        )
    }
    var isLoadingBuyNow by remember(buyNowProductId) { mutableStateOf(buyNowProductId != null) }
    var buyNowError by remember(buyNowProductId) { mutableStateOf<String?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var shippingAddress by remember { mutableStateOf("") }
    var selectedAddress by remember { mutableStateOf<com.example.trifhop.data.network.Address?>(null) }
    var isLoadingAddress by remember { mutableStateOf(true) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var addressRefresh by remember { mutableStateOf(0) }
    var shippingOptions by remember { mutableStateOf<List<com.example.trifhop.data.network.ShippingCostOption>>(emptyList()) }
    var selectedShipping by remember { mutableStateOf<com.example.trifhop.data.network.ShippingCostOption?>(null) }
    var isLoadingShipping by remember { mutableStateOf(false) }
    var couponCode by remember { mutableStateOf("") }
    var couponDiscount by remember { mutableStateOf(0.0) }
    var appliedCouponCode by remember { mutableStateOf<String?>(null) }
    var couponMessage by remember { mutableStateOf<String?>(null) }
    var isApplyingCoupon by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var paymentUrl by remember { mutableStateOf<String?>(null) }
    var createdOrderId by remember { mutableStateOf<Int?>(null) }
    var showPayment by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }
    var isCheckingPayment by remember { mutableStateOf(false) }
    var negoPrices by remember { mutableStateOf<Map<Int, Double>>(emptyMap()) }
    var pointsAvailable by remember { mutableStateOf(0) }
    var usePoints by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val couponRepository = remember { CouponRepository(RetrofitClient.apiService) }
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")).apply { maximumFractionDigits = 0 } }
    fun formatRupiah(amount: Double) = "Rp ${formatter.format(amount.toLong())}"

    // Beli langsung: ambil data produk terbaru tanpa menyentuh keranjang pengguna.
    LaunchedEffect(buyNowProductId, buyNowQuantity, buyNowVariant) {
        val id = buyNowProductId ?: return@LaunchedEffect
        isLoadingBuyNow = true
        buyNowError = null
        val token = userPreferences.getToken()
            ?.takeIf { it.isNotBlank() }
            ?.let { "Bearer $it" }
        val response = runCatching {
            RetrofitClient.apiService.getProductDetail(token, id)
        }.getOrNull()
        val detail = response?.body()?.data

        if (response?.isSuccessful == true && detail != null) {
            if (!detail.isAvailable()) {
                buyNowError = "Produk ini sudah tidak tersedia untuk dibeli. Silakan pilih produk lain."
            } else {
                val quantity = buyNowQuantity.coerceIn(1, detail.stock)
                val variant = buyNowVariant
                    ?.takeIf { it.isNotBlank() }
                    ?: detail.size?.takeIf { it.isNotBlank() }
                cartItems = listOf(CartManager.CartItem(detail, quantity, variant))
            }
        } else {
            buyNowError = response?.body()?.message
                ?: "Gagal memuat produk untuk checkout. Periksa koneksi lalu coba lagi."
        }
        isLoadingBuyNow = false
    }

    // Harga nego yang sudah diterima penjual otomatis dipakai saat checkout.
    LaunchedEffect(Unit) {
        val token = userPreferences.getToken() ?: return@LaunchedEffect
        runCatching { RetrofitClient.apiService.getMyOffers("Bearer $token") }.onSuccess { response ->
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                negoPrices = body.data
                    .filter { it.status == "accepted" }
                    .associate { it.productId to it.amount }
            }
        }
    }

    LaunchedEffect(Unit) {
        val token = userPreferences.getToken() ?: return@LaunchedEffect
        runCatching { RetrofitClient.apiService.getReferral("Bearer $token") }.onSuccess { response ->
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                pointsAvailable = body.data?.points ?: 0
            }
        }
    }

    val subtotal = cartItems.sumOf { item ->
        (negoPrices[item.product.id] ?: item.product.price) * item.quantity
    }
    val shippingFee = selectedShipping?.cost?.toDouble() ?: 0.0
    val maxRedeemablePoints = minOf(pointsAvailable, (subtotal * 0.5 / 500).toInt())
    val pointsUsed = if (usePoints) maxRedeemablePoints else 0
    val pointsDiscount = pointsUsed * 500.0
    val total = (subtotal + shippingFee - couponDiscount - pointsDiscount).coerceAtLeast(0.0)

    LaunchedEffect(isBuyNow, cartItems.isEmpty(), isLoadingBuyNow, buyNowError) {
        if (!isBuyNow && cartItems.isEmpty()) navController.popBackStack()
    }

    // Alamat utama dimuat otomatis; isian manual tidak diperlukan lagi
    LaunchedEffect(addressRefresh) {
        isLoadingAddress = true
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            isLoadingAddress = false
            return@LaunchedEffect
        }
        runCatching { RetrofitClient.apiService.getAddresses("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val chosen = body.data.firstOrNull { it.isDefault } ?: body.data.firstOrNull()
                    selectedAddress = chosen
                    if (chosen != null) {
                        customerName = chosen.recipientName
                        customerPhone = chosen.phone
                        shippingAddress = chosen.fullAddress.ifBlank { chosen.address }
                    }
                    addressError = null
                } else {
                    addressError = body?.message
                }
            }
            .onFailure { addressError = it.localizedMessage }
        isLoadingAddress = false
    }

    // Muat ulang alamat setelah kembali dari layar Alamat
    val checkoutEntry = navController.currentBackStackEntry
    LaunchedEffect(checkoutEntry) {
        checkoutEntry?.savedStateHandle
            ?.getStateFlow("address_changed", false)
            ?.collect { changed ->
                if (changed) {
                    checkoutEntry.savedStateHandle["address_changed"] = false
                    addressRefresh++
                }
            }
    }

    // Hitung ongkir otomatis dari alamat + berat keranjang
    LaunchedEffect(selectedAddress?.id, cartItems.size) {
        val address = selectedAddress
        val token = userPreferences.getToken()
        if (address == null || token.isNullOrBlank()) {
            shippingOptions = emptyList()
            selectedShipping = null
            return@LaunchedEffect
        }
        isLoadingShipping = true
        val request = com.example.trifhop.data.network.ShippingCostRequest(
            addressId = address.id,
            items = cartItems.map { com.example.trifhop.data.network.CartProductRef(it.product.id, it.quantity, it.variant) }
        )
        runCatching { RetrofitClient.apiService.getShippingCost("Bearer $token", request) }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val options = body.data?.options.orEmpty()
                    shippingOptions = options
                    selectedShipping = selectedShipping?.let { current ->
                        options.firstOrNull { it.courier == current.courier && it.service == current.service }
                    } ?: options.firstOrNull()
                } else {
                    shippingOptions = emptyList()
                    selectedShipping = null
                }
            }
            .onFailure {
                shippingOptions = emptyList()
                selectedShipping = null
            }
        isLoadingShipping = false
    }

    suspend fun checkPaymentStatus() {
        val token = userPreferences.getToken()
        val orderId = createdOrderId
        if (token.isNullOrBlank() || orderId == null) return
        isCheckingPayment = true
        val result = orderRepository.checkPaymentStatus(token, orderId)
        val paid = result.isSuccess && (result.getOrNull()?.paymentStatus?.uppercase(Locale.ROOT).let {
            it == "SUCCESS" || it == "PAID" || it == "SETTLEMENT" || it == "CAPTURE"
        } || result.getOrNull()?.status?.lowercase(Locale.ROOT) == "finished")
        if (paid) {
            // Beli langsung tidak boleh mengosongkan keranjang yang sudah dimiliki pembeli.
            if (!isBuyNow) cartManager.clearCart()
            showPayment = false
            showSuccess = true
        } else {
            errorMessage = "Pembayaran belum selesai. Silakan lanjutkan proses pembayaran."
        }
        isCheckingPayment = false
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        if (isBuyNow) "Beli Langsung" else "Checkout",
                        fontWeight = FontWeight.Bold,
                        color = Charcoal,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            Surface(color = SurfaceWhite, shadowElevation = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isLoadingBuyNow) "Menyiapkan pesanan..." else "Total Pembayaran",
                            color = MutedSlate,
                            fontSize = 11.sp
                        )
                        Text(
                            if (isLoadingBuyNow) "—" else formatRupiah(total),
                            color = Charcoal,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            if (selectedAddress == null) {
                                errorMessage = "Pilih alamat pengiriman terlebih dahulu."
                                return@Button
                            }
                            if (selectedShipping == null) {
                                errorMessage = "Pilih layanan pengiriman terlebih dahulu."
                                return@Button
                            }
                            scope.launch {
                                isProcessing = true
                                errorMessage = null
                                val token = userPreferences.getToken()
                                if (token.isNullOrBlank()) {
                                    errorMessage = "Sesi masukmu sudah habis. Silakan masuk lagi."
                                    isProcessing = false
                                    return@launch
                                }
                                val clientOrderId = UUID.randomUUID().toString()
                                val orderResult = orderRepository.createOrder(
                                    token = token,
                                    customerName = customerName.trim(),
                                    customerPhone = customerPhone.trim(),
                                    shippingAddress = shippingAddress.trim(),
                                    products = cartItems.map { OrderProduct(it.product.id, it.quantity, it.variant) },
                                    shippingFee = shippingFee.toInt(),
                                    clientOrderId = clientOrderId,
                                    couponCode = appliedCouponCode,
                                    pointsUsed = pointsUsed,
                                    addressId = selectedAddress?.id,
                                    courier = selectedShipping?.courier,
                                    courierService = selectedShipping?.service,
                                    shippingWeight = selectedShipping?.weight
                                )
                                if (orderResult.isFailure) {
                                    errorMessage = orderResult.exceptionOrNull()?.message ?: "Gagal membuat pesanan"
                                    isProcessing = false
                                    return@launch
                                }
                                val orderId = orderResult.getOrNull()?.order?.id
                                if (orderId == null) {
                                    errorMessage = "ID pesanan tidak ditemukan"
                                    isProcessing = false
                                    return@launch
                                }
                                createdOrderId = orderId
                                val checkout = orderRepository.createCheckoutInvoice(token, orderId)
                                if (checkout.isSuccess && !checkout.getOrNull()?.paymentUrlOrInvoiceUrl.isNullOrBlank()) {
                                    paymentUrl = checkout.getOrNull()?.paymentUrlOrInvoiceUrl
                                    showPayment = true
                                } else {
                                    errorMessage = checkout.exceptionOrNull()?.message ?: "Gagal membuat pembayaran"
                                }
                                isProcessing = false
                            }
                        },
                        enabled = !isProcessing && !isLoadingBuyNow && buyNowError == null && cartItems.isNotEmpty(),
                        modifier = Modifier.height(48.dp).widthIn(min = 150.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        if (isProcessing) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SurfaceWhite, strokeWidth = 2.dp)
                        else Text("Bayar Sekarang", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        if (isLoadingBuyNow) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = IndigoPrimary)
                    Text("Menyiapkan checkout...", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Mengambil data produk terbaru.", color = MutedSlate, fontSize = 12.sp)
                }
            }
        } else if (buyNowError != null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Checkout tidak tersedia", color = Charcoal, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        buyNowError ?: "Produk tidak dapat dibeli saat ini.",
                        color = MutedSlate,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { navController.popBackStack() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) { Text("Kembali ke produk", fontWeight = FontWeight.SemiBold) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            errorMessage?.let {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = .2f))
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
                CheckoutCard(title = "Alamat Pengiriman") {
                    val address = selectedAddress
                    when {
                        isLoadingAddress -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = IndigoPrimary)
                            Spacer(Modifier.width(10.dp))
                            Text("Memuat alamat...", color = MutedSlate, fontSize = 12.sp)
                        }

                        address == null -> Column {
                            Text("Belum ada alamat tersimpan", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Simpan alamat sekali saja, checkout berikutnya otomatis memakainya.",
                                color = MutedSlate,
                                fontSize = 12.sp
                            )
                            addressError?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(it, color = ErrorRed, fontSize = 11.sp)
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { navController.navigate(Screen.Address.route) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                            ) { Text("Tambah Alamat", fontWeight = FontWeight.SemiBold) }
                        }

                        else -> Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = IndigoPrimary.copy(alpha = 0.12f)) {
                                    Text(
                                        address.label?.takeIf { it.isNotBlank() } ?: "Rumah",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        color = IndigoPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (address.isDefault) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("Utama", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { navController.navigate(Screen.Address.route) }) {
                                    Text("Ubah Alamat", fontSize = 12.sp, color = IndigoPrimary)
                                }
                            }
                            Text(address.recipientName, color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(address.phone, color = MutedSlate, fontSize = 12.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                address.fullAddress.ifBlank { address.address },
                                color = Charcoal,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            item {
                CheckoutCard(title = "Produk") {
                    cartItems.forEach { item ->
                        val unitPrice = negoPrices[item.product.id] ?: item.product.price
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = item.product.getFullImageUrl(ApiConfig.BASE_URL), contentDescription = item.product.name, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(InputFill), contentScale = ContentScale.Crop)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text("${item.quantity} × ${formatRupiah(unitPrice)}", color = MutedSlate, fontSize = 12.sp)
                                if (negoPrices.containsKey(item.product.id)) {
                                    Text("Harga nego diterapkan", color = SuccessGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Text(formatRupiah(unitPrice * item.quantity), color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                CheckoutCard(title = "Pengiriman") {
                    if (isLoadingShipping) {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(24.dp)) }
                    } else if (shippingOptions.isEmpty()) {
                        Text(
                            if (selectedAddress == null) "Tambahkan alamat pengiriman dulu untuk menghitung ongkir." else "Ongkir belum tersedia, coba lagi sebentar.",
                            color = MutedSlate, fontSize = 12.sp
                        )
                    } else {
                        shippingOptions.forEachIndexed { index, option ->
                            if (index > 0) Spacer(Modifier.height(8.dp))
                            CourierChoice(
                                option.name,
                                "Estimasi ${option.etd}",
                                option.cost.toDouble(),
                                selectedShipping?.courier == option.courier && selectedShipping?.service == option.service,
                                { amount -> formatRupiah(amount) }
                            ) { selectedShipping = option }
                        }
                    }
                }
            }

            item {
                CheckoutCard(title = "Kode Promo") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrifhopTextField(
                            value = couponCode,
                            onValueChange = {
                                couponCode = it.uppercase(Locale.ROOT)
                                couponMessage = null
                                couponDiscount = 0.0
                                appliedCouponCode = null
                            },
                            label = "Kode promo",
                            leadingIcon = Icons.Outlined.Discount,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val token = userPreferences.getToken()
                                if (token.isNullOrBlank()) { couponMessage = "Masuk dulu untuk memakai promo."; return@Button }
                                scope.launch {
                                    isApplyingCoupon = true
                                    couponRepository.validate(token, couponCode, subtotal.toInt()).fold(
                                        onSuccess = { discount -> couponDiscount = discount.toDouble(); appliedCouponCode = couponCode.trim(); couponMessage = "Promo diterapkan: ${formatRupiah(discount.toDouble())}" },
                                        onFailure = { couponDiscount = 0.0; appliedCouponCode = null; couponMessage = it.message }
                                    )
                                    isApplyingCoupon = false
                                }
                            },
                            enabled = !isApplyingCoupon && couponCode.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                            modifier = Modifier.height(56.dp)
                        ) {
                            if (isApplyingCoupon) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Pakai", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    couponMessage?.let { Text(it, color = if (couponDiscount > 0) SuccessGreen else ErrorRed, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    if (couponDiscount > 0) {
                        TextButton(
                            onClick = {
                                couponCode = ""
                                couponDiscount = 0.0
                                appliedCouponCode = null
                                couponMessage = null
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) {
                            Text("Hapus promo", color = MutedSlate, fontSize = 12.sp)
                        }
                    }
                }
            }

            item {
                CheckoutCard(title = "Poin Trifhop") {
                    if (pointsAvailable <= 0) {
                        Text("Belum ada poin. Selesaikan pesanan untuk mendapat 1 poin tiap Rp 10.000.", color = MutedSlate, fontSize = 12.sp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("$pointsAvailable poin tersedia", color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("1 poin = Rp 500 • maksimal 50% subtotal", color = MutedSlate, fontSize = 11.sp)
                            }
                            Switch(
                                checked = usePoints,
                                onCheckedChange = { usePoints = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = SurfaceWhite, checkedTrackColor = IndigoPrimary)
                            )
                        }
                        if (usePoints && pointsUsed > 0) {
                            Text("Dipakai $pointsUsed poin (−${formatRupiah(pointsDiscount)})", color = SuccessGreen, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }

            item {
                CheckoutCard(title = "Ringkasan Pembayaran") {
                    SummaryRow("Subtotal", formatRupiah(subtotal))
                    SummaryRow("Ongkir", formatRupiah(shippingFee))
                    if (couponDiscount > 0) SummaryRow("Promo", "-${formatRupiah(couponDiscount)}")
                    if (pointsDiscount > 0) SummaryRow("Poin", "-${formatRupiah(pointsDiscount)}")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = CardBorder)
                    SummaryRow("Total", formatRupiah(total), bold = true)
                }
            }
            }
        }
    }

    if (showPayment && !paymentUrl.isNullOrBlank()) {
        MidtransPaymentDialog(
            paymentUrl = paymentUrl!!,
            isChecking = isCheckingPayment,
            onClose = { showPayment = false },
            onCheckStatus = { scope.launch { checkPaymentStatus() } }
        )
    }

    if (showSuccess) {
        Dialog(onDismissRequest = { }, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Surface(shape = RoundedCornerShape(20.dp), color = SurfaceWhite) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Pembayaran Berhasil", color = Charcoal, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Pesanan berhasil dibuat dan sedang diproses.", color = MutedSlate, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { showSuccess = false; navController.navigate(Screen.OrderHistory.route) { popUpTo(Screen.Home.route) } }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)) { Text("Lihat Pesanan Saya", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun CheckoutCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SurfaceWhite, border = BorderStroke(1.dp, CardBorder)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun CourierChoice(title: String, description: String, price: Double, selected: Boolean, format: (Double) -> String, onSelect: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect), shape = RoundedCornerShape(12.dp), color = if (selected) IndigoPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (selected) IndigoPrimary else CardBorder)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onSelect, colors = RadioButtonDefaults.colors(selectedColor = IndigoPrimary))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) { Text(title, color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text(description, color = MutedSlate, fontSize = 11.sp) }
            Text(format(price), color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (bold) Charcoal else MutedSlate, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = Charcoal, fontSize = 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MidtransPaymentDialog(paymentUrl: String, isChecking: Boolean, onClose: () -> Unit, onCheckStatus: () -> Unit) {
    var isLoading by remember { mutableStateOf(true) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = SurfaceWhite) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal) }
                    Text("Pembayaran Midtrans", modifier = Modifier.weight(1f), color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onCheckStatus, enabled = !isChecking) { Text(if (isChecking) "Memeriksa..." else "Cek Status", color = IndigoPrimary, fontWeight = FontWeight.Bold) }
                }
                if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = IndigoPrimary)
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.setSupportMultipleWindows(true)
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) { isLoading = true }
                                override fun onPageFinished(view: WebView?, url: String?) { isLoading = false }
                            }
                            loadUrl(paymentUrl)
                        }
                    }
                )
            }
        }
    }
}
