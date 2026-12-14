package com.example.trifhop.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MainViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    onChatSeller: (Int) -> Unit = {},
    onBuyNow: (Int, Int, String?) -> Unit = { _, _, _ -> },
    onOpenAuction: (Int) -> Unit = {},
    onProductClick: (Int) -> Unit = {},
    onLoginRequired: () -> Unit = {},
    onSeeCategory: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val cartManager = remember { CartManager.getInstance(context) }
    val wishlistManager = remember { WishlistManager.getInstance(context) }
    var showSnackbar by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    // Panduan ukuran
    var showSizeGuide by remember { mutableStateOf(false) }
    var showLoginDialog by remember { mutableStateOf(false) }

    val products by viewModel.products.collectAsState()
    val isLoadingProducts by viewModel.isLoading.collectAsState()
    val loadError by viewModel.errorMessage.collectAsState()
    val catalogProduct = remember(products, productId) {
        products.firstOrNull { it.id == productId }
    }

    // Produk dari "Barang Jualan Saya" (mis. masih menunggu review) tidak ada di
    // katalog, jadi ambil detailnya langsung dari API memakai token pemilik.
    var fetchedProduct by remember(productId) { mutableStateOf<Product?>(null) }
    var isFetchingProduct by remember(productId) { mutableStateOf(false) }
    var fetchError by remember(productId) { mutableStateOf<String?>(null) }
    var retryCount by remember(productId) { mutableIntStateOf(0) }

    LaunchedEffect(productId, catalogProduct, retryCount) {
        if (catalogProduct != null) {
            fetchedProduct = null
            fetchError = null
            isFetchingProduct = false
            return@LaunchedEffect
        }
        isFetchingProduct = true
        fetchError = null
        val token = userPreferences.getToken()
            ?.takeIf { it.isNotBlank() }
            ?.let { "Bearer $it" }
        val response = runCatching {
            RetrofitClient.apiService.getProductDetail(token, productId)
        }.getOrNull()
        if (response?.isSuccessful == true) {
            val detail = response.body()?.data
            if (detail != null) {
                fetchedProduct = detail
            } else {
                fetchError = response.body()?.message ?: "Produk tidak ditemukan."
            }
        } else {
            fetchError = "Produk tidak ditemukan atau koneksi ke server gagal."
        }
        isFetchingProduct = false
    }

    val product = catalogProduct ?: fetchedProduct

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
            showLoginDialog = true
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
                if (isFetchingProduct || (catalogProduct == null && isLoadingProducts)) {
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
                        fetchError ?: loadError ?: "Produk tidak ditemukan atau koneksi ke server gagal.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { retryCount++ },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TrifhopBlue)
                        ) {
                            Text("Coba Lagi", color = TrifhopBlue, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onBackClick,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MutedSlate)
                        ) {
                            Text("Kembali", color = MutedSlate, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        return
    }

    // Ukuran mengikuti data produk. Jangan memaksakan ukuran pakaian untuk barang lain.
    val availableSizes = remember(product) {
        listOfNotNull(product.size.orEmpty().trim().takeIf { it.isNotBlank() })
    }
    val productCategorySlug = remember(product) { product.category?.slug.orEmpty().lowercase() }
    val hasClothingSizeGuide = remember(productCategorySlug) {
        productCategorySlug in setOf(
            "hoodie", "knitwear", "jacket", "t-shirt", "jeans", "dress", "skirt", "sweater",
            "pakaian-pria", "pakaian-wanita"
        )
    }
    val isFashionProduct = hasClothingSizeGuide || productCategorySlug == "pakaian-anak" || productCategorySlug == "sepatu"
    var selectedSize by remember(product) { mutableStateOf(availableSizes.firstOrNull().orEmpty()) }
    var selectedVariant by remember(product) { mutableStateOf<String?>(null) }
    var quantity by remember(product.id) { mutableStateOf(1) }
    LaunchedEffect(product.stock) {
        quantity = quantity.coerceIn(1, product.stock.coerceAtLeast(1))
    }

    val sellerId = remember(product) { product.seller?.id ?: product.userId ?: 0 }
    val canBuy = product.isAvailable() && product.reviewStatus == "approved"
    var storeProducts by remember(product.id) { mutableStateOf<List<Product>>(emptyList()) }
    var recommendedProducts by remember(product.id) { mutableStateOf<List<Product>>(emptyList()) }
    var isLoadingRelated by remember(product.id) { mutableStateOf(false) }

    LaunchedEffect(product.id) {
        reviews = reviewRepository.getProductReviews(product.id).getOrDefault(emptyList())
    }

    // Produk lain dari toko yang sama + rekomendasi dari kategori produk ini.
    LaunchedEffect(product.id, sellerId, product.categoryId, products.size) {
        storeProducts = emptyList()
        recommendedProducts = emptyList()
        isLoadingRelated = true
        try {
            val (sellerResponse, categoryResponse) = coroutineScope {
                val sellerDeferred = async {
                    if (sellerId > 0) {
                        runCatching { RetrofitClient.apiService.getProducts(sellerId = sellerId) }.getOrNull()
                    } else null
                }
                val categoryDeferred = async {
                    if (product.categoryId > 0) {
                        runCatching { RetrofitClient.apiService.getProducts(categoryId = product.categoryId) }.getOrNull()
                    } else null
                }
                sellerDeferred.await() to categoryDeferred.await()
            }

            val sellerData = if (sellerResponse?.isSuccessful == true) {
                sellerResponse.body()?.data.orEmpty()
            } else emptyList()
            storeProducts = sellerData.filter { it.id != product.id }

            val excludedIds = (storeProducts.map { it.id } + product.id).toSet()
            val categoryData = if (categoryResponse?.isSuccessful == true) {
                categoryResponse.body()?.data.orEmpty()
            } else emptyList()

            var recommendations = categoryData.filter { it.id !in excludedIds }

            // Jika kategori masih sepi, lengkapi dari katalog yang tersedia.
            if (recommendations.size < 6) {
                val allProducts = runCatching { RetrofitClient.apiService.getProducts() }
                    .getOrNull()
                    ?.body()
                    ?.data
                    .orEmpty()
                recommendations = (recommendations + allProducts.filter { candidate ->
                    candidate.id !in excludedIds &&
                        candidate.categoryId == product.categoryId &&
                        recommendations.none { it.id == candidate.id }
                }).distinctBy { it.id }
            }

            // Fallback terakhir: katalog lokal yang sudah dimuat aplikasi.
            if (recommendations.isEmpty()) {
                recommendations = products
                    .filter { it.id !in excludedIds && it.isAvailable() }
                    .sortedByDescending { if (it.categoryId == product.categoryId) 1 else 0 }
            }

            recommendedProducts = recommendations.distinctBy { it.id }.take(10)
        } finally {
            isLoadingRelated = false
        }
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

    if (showLoginDialog) {
        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text("Masuk diperlukan", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Masuk dulu untuk membeli produk ini secara langsung.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLoginDialog = false
                        onLoginRequired()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Masuk sekarang") }
            },
            dismissButton = {
                TextButton(onClick = { showLoginDialog = false }) {
                    Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        "Detail Produk",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                CircleShape
                            )
                            .clickable { onBackClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    // Wishlist dipindah ke app bar agar bar bawah cukup untuk Pesan + Beli.
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (isInWishlist) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.dp,
                                if (isInWishlist) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                CircleShape
                            )
                            .clickable {
                                isInWishlist = wishlistManager.toggleWishlist(product.id)
                                snackbarMessage = if (isInWishlist) "Ditambahkan ke favorit ❤️" else "Dihapus dari favorit"
                                showSnackbar = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isInWishlist) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isInWishlist) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isInWishlist) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                CircleShape
                            )
                            .clickable {
                                val shareText = "${product.name}\n${product.getFormattedPrice()}\n\nCek di Trifhop: trifhop://product/${product.id}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan produk"))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (product.saleType == "auction" && product.auctionId != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 16.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Barang lelang", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Tawar harga terbaikmu sebelum waktu habis", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                        }
                        Button(
                            onClick = { onOpenAuction(product.auctionId) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Text("Ikut Lelang", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 16.dp,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Add to Cart
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                if (canBuy) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                RoundedCornerShape(17.dp)
                            )
                            .clickable(enabled = canBuy) {
                                if (product.variants.isNotEmpty() && selectedVariant == null) {
                                    snackbarMessage = "Pilih varian produk terlebih dahulu"
                                    showSnackbar = true
                                } else {
                                    val variantLabel = selectedVariant
                                        ?: selectedSize.takeIf { it.isNotBlank() }
                                        ?: product.size?.takeIf { size -> size.isNotBlank() }
                                    cartManager.addToCart(product, quantity, variantLabel)
                                    snackbarMessage = "$quantity produk ditambahkan ke keranjang 🛒"
                                    showSnackbar = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Icon(
                                Icons.Default.ShoppingBag,
                                contentDescription = "Tambah ke keranjang",
                                tint = if (canBuy) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Keranjang",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canBuy) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }

                    // Pesan penjual: buka chat + ajukan nego sebelum bayar.
                    OutlinedButton(
                        onClick = {
                            if (!userPreferences.isLoggedIn()) {
                                showLoginDialog = true
                            } else if (sellerId > 0) {
                                openChatWithSeller(sellerId)
                            } else {
                                snackbarMessage = "Informasi penjual belum tersedia"
                                showSnackbar = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(17.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Pesan",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Beli sekarang: langsung ke checkout tanpa melewati keranjang
                    Button(
                        onClick = {
                            if (product.variants.isNotEmpty() && selectedVariant == null) {
                                snackbarMessage = "Pilih varian produk terlebih dahulu"
                                showSnackbar = true
                            } else if (!userPreferences.isLoggedIn()) {
                                showLoginDialog = true
                            } else {
                                val variantLabel = selectedVariant
                                    ?: selectedSize.takeIf { it.isNotBlank() }
                                    ?: product.size?.takeIf { size -> size.isNotBlank() }
                                onBuyNow(product.id, quantity, variantLabel)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(17.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        enabled = canBuy,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 2.dp
                        )
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                product.reviewStatus != "approved" -> "Belum disetujui"
                                !product.isAvailable() -> "Stok habis"
                                else -> "Beli Sekarang"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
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
                        .height(390.dp)
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(390.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(model = allImageUrls[page]),
                            contentDescription = "${product.name} - Image",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
                            contentScale = ContentScale.Fit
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
                                color = MaterialTheme.colorScheme.tertiaryContainer,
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
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tersisa ${product.stock}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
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
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                // Status moderasi untuk pratinjau produk milik sendiri
                if (product.reviewStatus != "approved") {
                    val isRejected = product.reviewStatus == "rejected"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRejected) ErrorRed.copy(alpha = 0.12f) else WarningOrange.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isRejected) Icons.Outlined.ErrorOutline else Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (isRejected) ErrorRed else WarningOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isRejected) "Produk ditolak admin" else "Menunggu peninjauan admin",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isRejected) ErrorRed else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isRejected) {
                                        product.rejectionReason?.takeIf { it.isNotBlank() }
                                            ?: "Perbaiki produk lalu unggah ulang."
                                    } else {
                                        "Produk ini belum tampil di katalog dan belum bisa dibeli."
                                    },
                                    fontSize = 12.sp,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Category Label
                product.category?.let {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Text(
                            text = it.name.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            letterSpacing = 1.1.sp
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

                val productMeta = buildList {
                    product.brand.orEmpty().trim().takeIf { it.isNotBlank() }?.let { add("Merek: $it") }
                    product.color.orEmpty().trim().takeIf { it.isNotBlank() }?.let { add("Warna: $it") }
                }
                if (productMeta.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = productMeta.joinToString("  •  "),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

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
                    // Stock Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (product.stock <= 5) WarningOrange.copy(alpha = 0.14f)
                                else SuccessGreen.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = when {
                                product.stock == 0 -> "Habis"
                                product.stock <= 5 -> "Sisa ${product.stock}"
                                else -> "Tersedia"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (product.stock <= 5) WarningOrange else SuccessGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Condition Badges
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatCondition(product.condition),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Eco,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Eco friendly",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Size Selection
                if (availableSizes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFashionProduct) "Pilih Ukuran" else "Ukuran / Dimensi",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (hasClothingSizeGuide) {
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

                if (product.stock > 0) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Jumlah",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Stok tersedia ${product.stock}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QuantityStepper(
                            quantity = quantity,
                            maxQuantity = product.stock,
                            onQuantityChange = { quantity = it }
                        )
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = review.user?.name ?: "Pengguna",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "★".repeat(review.rating),
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarningOrange
                                )
                            }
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
                                    color = if (rating <= selectedRating) WarningOrange else MaterialTheme.colorScheme.outline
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

                if (isLoadingRelated && sellerId > 0 && storeProducts.isEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Memuat produk dari toko ini...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }

                if (storeProducts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(28.dp))
                    ProductRailSection(
                        title = "Produk dari toko ini",
                        subtitle = product.seller?.name?.takeIf { it.isNotBlank() } ?: "Toko pilihan",
                        products = storeProducts,
                        actionLabel = "Lihat toko",
                        onAction = { onVisitStore(sellerId) },
                        onProductClick = onProductClick
                    )
                }

                if (recommendedProducts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(28.dp))
                    ProductRailSection(
                        title = "Rekomendasi untukmu",
                        subtitle = product.category?.name
                            ?.takeIf { it.isNotBlank() }
                            ?.let { "Kategori $it" }
                            ?: "Produk serupa pilihan",
                        products = recommendedProducts,
                        actionLabel = if (product.categoryId > 0) "Lihat semua" else null,
                        onAction = if (product.categoryId > 0) {
                            { onSeeCategory(product.categoryId) }
                        } else null,
                        onProductClick = onProductClick
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// Quantity stepper for direct purchase / add-to-cart
@Composable
private fun QuantityStepper(
    quantity: Int,
    maxQuantity: Int,
    onQuantityChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                RoundedCornerShape(12.dp)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onQuantityChange((quantity - 1).coerceAtLeast(1)) },
            enabled = quantity > 1,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                Icons.Default.Remove,
                contentDescription = "Kurangi jumlah",
                tint = if (quantity > 1) MaterialTheme.colorScheme.onSurface
                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = quantity.toString(),
            modifier = Modifier.width(30.dp),
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = { onQuantityChange((quantity + 1).coerceAtMost(maxQuantity)) },
            enabled = quantity < maxQuantity,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Tambah jumlah",
                tint = if (quantity < maxQuantity) MaterialTheme.colorScheme.onSurface
                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// Horizontal product rail used by "Produk dari toko ini" and recommendations
@Composable
private fun ProductRailSection(
    title: String,
    subtitle: String,
    products: List<Product>,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onProductClick: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = actionLabel,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(products, key = { it.id }) { relatedProduct ->
                RelatedProductCard(
                    product = relatedProduct,
                    onClick = { onProductClick(relatedProduct.id) }
                )
            }
        }
    }
}

@Composable
private fun RelatedProductCard(product: Product, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(152.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(InputFill)
            ) {
                AsyncImage(
                    model = product.getFullImageUrl(ApiConfig.getBaseUrl()),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (product.condition.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        Text(
                            text = formatCondition(product.condition),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (product.stock <= 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Habis", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.name,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.getFormattedPrice(),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = if (product.soldCount > 0) "${product.soldCount} terjual" else "Stok ${product.stock}",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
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
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)
        )
    ) {
        Box(
            modifier = Modifier
                .height(42.dp)
                .widthIn(min = 54.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = size,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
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
                        tint = WarningOrange, // gold star color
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
