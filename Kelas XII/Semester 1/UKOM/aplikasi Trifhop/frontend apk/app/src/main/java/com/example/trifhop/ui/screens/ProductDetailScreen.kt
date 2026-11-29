package com.example.trifhop.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import com.example.trifhop.data.local.CartManager
import com.example.trifhop.data.local.WishlistManager
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.util.ImageUploadUtils
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.ReviewRepository
import com.example.trifhop.ui.components.formatCondition
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Int,
    viewModel: MainViewModel,
    userPreferences: UserPreferences,
    onBackClick: () -> Unit,
    onVisitStore: (Int) -> Unit = {},
    onChatSeller: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val cartManager = remember { CartManager.getInstance(context) }
    val wishlistManager = remember { WishlistManager.getInstance(context) }
    var showSnackbar by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    // Panduan ukuran
    var showSizeGuide by remember { mutableStateOf(false) }

    val products by viewModel.products.collectAsState()
    val isLoadingProducts by viewModel.isLoading.collectAsState()
    val loadError by viewModel.errorMessage.collectAsState()
    val product = remember(products, productId) {
        products.firstOrNull { it.id == productId }
    }

    var isInWishlist by remember(product) {
        mutableStateOf(product?.let { wishlistManager.isInWishlist(it.id) } ?: false)
    }
    var reviews by remember { mutableStateOf<List<com.example.trifhop.data.network.ProductReview>>(emptyList()) }
    var selectedRating by remember { mutableStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }
    var reviewMessage by remember { mutableStateOf<String?>(null) }
    var isSubmittingReview by remember { mutableStateOf(false) }
    val reviewRepository = remember { ReviewRepository(RetrofitClient.apiService) }
    val scope = rememberCoroutineScope()

    fun openChatWithSeller(sellerId: Int) {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            snackbarMessage = "Masuk dulu untuk chat penjual."
            showSnackbar = true
            return
        }
        scope.launch {
            val response = runCatching {
                RetrofitClient.apiService.createChat(
                    "Bearer $token",
                    com.example.trifhop.data.network.CreateChatRequest(sellerId, productId)
                )
            }.getOrNull()
            val conversationId = response?.body()?.data?.id
            if (response?.isSuccessful == true && conversationId != null) {
                onChatSeller(conversationId)
            } else {
                snackbarMessage = response?.body()?.message ?: "Gagal membuka chat"
                showSnackbar = true
            }
        }
    }

    if (product == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoadingProducts) {
                    CircularProgressIndicator(color = TrifhopBlue)
                    Text("Memuat produk...", color = MutedSlate, fontSize = 13.sp)
                } else {
                    Icon(
                        Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(56.dp)
                    )
                    Text("Produk tidak dapat dimuat", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        loadError ?: "Produk tidak ditemukan atau koneksi ke server gagal.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = onBackClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TrifhopBlue)
                    ) {
                        Text("Kembali", color = TrifhopBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        return
    }

    // Ukuran mengikuti data produk; jika kosong pakai pilihan umum sebagai fallback
    val availableSizes = remember(product) {
        val declared = product.size.orEmpty().trim()
        if (declared.isNotBlank()) listOf(declared) else listOf("S", "M", "L", "XL", "XXL")
    }
    var selectedSize by remember(product) { mutableStateOf(availableSizes.first()) }
    var selectedVariant by remember(product) { mutableStateOf<String?>(null) }

    LaunchedEffect(product.id) {
        reviews = reviewRepository.getProductReviews(product.id).getOrDefault(emptyList())
    }

    if (showSizeGuide) {
        AlertDialog(
            onDismissRequest = { showSizeGuide = false },
            title = { Text("Panduan Ukuran", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "S    - Lebar dada 46 cm, panjang 66 cm",
                        "M    - Lebar dada 50 cm, panjang 70 cm",
                        "L    - Lebar dada 54 cm, panjang 72 cm",
                        "XL   - Lebar dada 58 cm, panjang 75 cm",
                        "XXL  - Lebar dada 62 cm, panjang 78 cm"
                    ).forEach { line ->
                        Text(line, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "Ukuran diukur manual, toleransi kurang lebih 2 cm.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSizeGuide = false }) { Text("Mengerti") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Detail Produk",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val shareText = "${product.name}\n${product.getFormattedPrice()}\n\nCek di Trifhop: trifhop://product/${product.id}"
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan produk"))
                        }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            // ═══════════════════════════════════════════════════════════════════
            //   PREMIUM STICKY ACTION BAR - Glassmorphism Effect
            // ═════════════════════════════════════════════════════════════════
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Wishlist Button - Premium Design
                    OutlinedButton(
                        onClick = {
                            isInWishlist = wishlistManager.toggleWishlist(product.id)
                            snackbarMessage = if (isInWishlist) "Ditambahkan ke favorit ❤️" else "Dihapus dari favorit"
                            showSnackbar = true
                        },
                        modifier = Modifier
                            .weight(0.25f)
                            .height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 2.dp,
                            color = if (isInWishlist) TrifhopBlue else TrifhopBlue.copy(alpha = 0.3f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isInWishlist) TrifhopBlue.copy(alpha = 0.15f) else Color.Transparent
                        )
                    ) {
                        Icon(
                            imageVector = if (isInWishlist) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isInWishlist) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isInWishlist) TrifhopBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Add to Cart Button - Premium Design
                    Button(
                        onClick = {
                            product.let {
                                val variantLabel = selectedVariant
                                    ?: product.size?.takeIf { size -> size.isNotBlank() }
                                cartManager.addToCart(it, 1, variantLabel)
                                snackbarMessage = "Added to cart! 🛒"
                                showSnackbar = true
                            }
                        },
                        modifier = Modifier
                            .weight(0.75f)
                            .height(56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TrifhopBlue,
                            disabledContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        ),
                        enabled = product.isAvailable(),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        )
                    ) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (product.isAvailable()) "Tambah ke keranjang" else "Habis",
                            modifier = Modifier.padding(vertical = 2.dp),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        // Show snackbar when item added
        LaunchedEffect(showSnackbar) {
            if (showSnackbar) {
                snackbarHostState.showSnackbar(
                    message = snackbarMessage,
                    duration = SnackbarDuration.Short
                )
                showSnackbar = false
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // ══════════════════════════════════════════════════════════════════
            //   PREMIUM PRODUCT IMAGE CAROUSEL - HorizontalPager + Page Indicator
            // ═════════════════════════════════════════════════════════════════
            val allImageUrls = remember(product) { product.getAllImageUrls(ApiConfig.getBaseUrl()) }
            val pagerState = rememberPagerState(pageCount = { allImageUrls.size })

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(model = allImageUrls[page]),
                            contentDescription = "${product.name} - Image",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
                            contentScale = ContentScale.Crop
                        )

                        // Gradient Overlay for Better Badge Visibility
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.4f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        // Stock Badge (if low stock) - Premium Design
                        if (product.stock <= 5 && product.stock > 0) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(18.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFB45309),
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = OnDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tersisa ${product.stock}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OnDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Page Indicator Dots
                if (allImageUrls.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (0 until allImageUrls.size).forEach { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .width(if (isSelected) 24.dp else 8.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSelected) TrifhopBlue else TrifhopBlue.copy(alpha = 0.3f))
                                    .animateContentSize()
                            )
                        }
                    }
                }
            }

            // ════════════════════════════════════════════════════════════════
            //   PRODUCT DETAILS CONTENT - Clean & Premium Layout
            // ══════════════════════════════════════════════════════════════
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                // Category Label - Premium Style
                product.category?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Label,
                            contentDescription = null,
                            tint = TrifhopBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = it.name.uppercase(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TrifhopBlue,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Product Name - Larger & Bolder
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 34.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Price - Eye-Catching
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = product.getFormattedPrice(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TrifhopBlue,
                        fontSize = 32.sp
                    )
                    // Price Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SuccessGreen.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "Great Deal",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Condition Badge Row - Enhanced Design
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TrifhopBlue.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, TrifhopBlue.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = TrifhopBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatCondition(product.condition),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TrifhopBlue,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuccessGreen.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Eco,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Eco Friendly",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SuccessGreen,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Size Selection
                if (product.size.orEmpty().isNotEmpty()) {
                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pilih Ukuran",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        TextButton(onClick = { showSizeGuide = true }) {
                            Text(
                                text = "Panduan Ukuran",
                                color = TrifhopBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TrifhopBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(availableSizes) { size ->
                            SizeChip(
                                size = size,
                                isSelected = selectedSize == size,
                                onClick = { selectedSize = size }
                            )
                        }
                    }
                }

                // Varian produk dari penjual (ukuran/warna)
                if (product.variants.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Pilih Varian",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(product.variants) { variant ->
                            SizeChip(
                                size = variant,
                                isSelected = selectedVariant == variant,
                                onClick = { selectedVariant = variant }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(modifier = Modifier.height(24.dp))

                // Description
                Text(
                    text = "Deskripsi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = product.description.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 24.sp
                )

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(modifier = Modifier.height(24.dp))

                // Ratings and verified buyer reviews
                val averageRating = if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
                Text(
                    text = "Rating & Ulasan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (reviews.isEmpty()) "Belum ada rating" else "%.1f / 5".format(averageRating),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TrifhopBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("(${reviews.size} ulasan)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(12.dp))

                reviews.take(3).forEach { review ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "${review.user?.name ?: "Pengguna"}  ${"★".repeat(review.rating)}",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFC107)
                            )
                            if (!review.comment.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(review.comment, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // Review Images
                            if (review.images.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(review.images) { img ->
                                        Image(
                                            painter = rememberAsyncImagePainter(model = img.getFullImageUrl(ApiConfig.getBaseUrl())),
                                            contentDescription = "Foto ulasan",
                                            modifier = Modifier
                                                .size(80.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!userPreferences.getToken().isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Bagikan pengalaman setelah pembelian", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { rating ->
                            TextButton(onClick = { selectedRating = rating }) {
                                Text(
                                    text = "★",
                                    fontSize = 24.sp,
                                    color = if (rating <= selectedRating) Color(0xFFFFC107) else Color.Gray
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ulasan") },
                        maxLines = 4
                    )

                    // Review Images Picker
                    var reviewImageUris by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
                    val reviewImagePicker = rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents()
                    ) { uris ->
                        if (uris.isNotEmpty()) {
                            reviewImageUris = uris
                        }
                    }

                    if (reviewImageUris.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Foto Ulasan (${reviewImageUris.size}/4)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(reviewImageUris) { uri ->
                                val index = reviewImageUris.indexOf(uri)
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    coil.compose.AsyncImage(
                                        model = uri,
                                        contentDescription = "Foto ulasan ${index + 1}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.6f),
                                            onClick = { reviewImageUris = reviewImageUris.filterIndexed { i, _ -> i != index } }
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Hapus foto",
                                                tint = OnDark,
                                                modifier = Modifier.size(20.dp).padding(6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (reviewImageUris.size < 4) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { reviewImagePicker.launch("image/*") },
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TrifhopBlue.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = null,
                                tint = TrifhopBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Tambah Foto (${4 - reviewImageUris.size} tersisa)",
                                color = TrifhopBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                isSubmittingReview = true
                                reviewMessage = null
                                val token = userPreferences.getToken()
                                if (token.isNullOrBlank()) {
                                    reviewMessage = "Masuk dulu untuk menulis ulasan."
                                } else {
                                    // Prepare review images parts
                                    val imageParts = reviewImageUris.mapNotNull { uri ->
                                        ImageUploadUtils.createImagePart(context, uri, "images[]")
                                    }
                                    val result = reviewRepository.submitReviewWithImages(
                                        token,
                                        product.id,
                                        selectedRating,
                                        reviewComment.trim().ifBlank { null },
                                        imageParts
                                    )
                                    if (result.isSuccess) {
                                        reviewMessage = "Ulasan berhasil disimpan"
                                        reviews = reviewRepository.getProductReviews(product.id).getOrDefault(reviews)
                                        reviewImageUris = emptyList()
                                    } else {
                                        reviewMessage = result.exceptionOrNull()?.message
                                            ?: "Rating hanya tersedia setelah pembelian lunas"
                                    }
                                }
                                isSubmittingReview = false
                            }
                        },
                        enabled = !isSubmittingReview,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                    ) {
                        Text(if (isSubmittingReview) "Menyimpan..." else "Kirim Ulasan")
                    }
                    reviewMessage?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }

                // Seller Information Card
                SellerInfoCard(product, reviews, onVisitStore, onChatClick = { sellerId -> openChatWithSeller(sellerId) })

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// Size Chip Component
@Composable
fun SizeChip(
    size: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(56.dp)
            .height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) TrifhopBlue.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) TrifhopBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = size,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) TrifhopBlue else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Seller Info Card
@Composable
fun SellerInfoCard(
    product: Product,
    reviews: List<com.example.trifhop.data.network.ProductReview>,
    onVisitStore: (Int) -> Unit = {},
    onChatClick: (Int) -> Unit = {}
) {
    val sellerName = product.seller?.name?.takeIf { it.isNotBlank() } ?: "Penjual Trifhop"
    val reviewCount = reviews.size
    val averageRating = if (reviewCount > 0) reviews.map { it.rating }.average() else 0.0
    var showStoreInfo by remember { mutableStateOf(false) }

    if (showStoreInfo) {
        AlertDialog(
            onDismissRequest = { showStoreInfo = false },
            title = { Text("Info Toko", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(sellerName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Produk terjual: ${product.soldCount}", fontSize = 13.sp)
                    Text(
                        if (reviewCount > 0) "Rating: %.1f dari %d ulasan".format(averageRating, reviewCount)
                        else "Belum ada ulasan untuk produk ini",
                        fontSize = 13.sp
                    )
                    Text(
                        "Semua produk di Trifhop ditinjau admin sebelum tayang.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showStoreInfo = false }) { Text("Tutup") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Seller Avatar
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = TrifhopBlue.copy(alpha = 0.2f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Storefront,
                        contentDescription = null,
                        tint = TrifhopBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = sellerName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                product.seller?.badge?.takeIf { it.isNotBlank() }?.let { badge ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarningOrange.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "★ $badge",
                            color = WarningOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107), // gold star color
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (reviewCount > 0) "%.1f (%d ulasan)".format(averageRating, reviewCount) else "Belum ada ulasan",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                OutlinedButton(
                    onClick = {
                        val sellerId = product.seller?.id ?: product.userId ?: 0
                        if (sellerId > 0) onVisitStore(sellerId) else showStoreInfo = true
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TrifhopBlue),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent
                    )
                ) {
                    Text(
                        text = "Kunjungi Toko",
                        color = TrifhopBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Button(
                    onClick = {
                        val sellerId = product.seller?.id ?: product.userId ?: 0
                        if (sellerId > 0) onChatClick(sellerId) else showStoreInfo = true
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                ) {
                    Text("Chat", color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
