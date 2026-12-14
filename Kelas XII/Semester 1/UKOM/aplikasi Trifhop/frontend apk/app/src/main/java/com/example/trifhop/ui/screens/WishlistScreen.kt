package com.example.trifhop.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.repository.ProductRepository
import com.example.trifhop.data.repository.WishlistRepository
import com.example.trifhop.data.local.WishlistManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.PremiumProductCard
import com.example.trifhop.ui.components.ShimmerProductCardItem
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    navController: NavController,
    productRepository: ProductRepository,
    wishlistManager: WishlistManager,
    wishlistRepository: WishlistRepository,
    userPreferences: UserPreferences
) {
    var wishlistProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var removeTarget by remember { mutableStateOf<Product?>(null) }

    val scope = rememberCoroutineScope()

    // Load wishlist products
    LaunchedEffect(refreshTrigger) {
        scope.launch {
            isLoading = true
            errorMessage = null
            
            try {
                val wishlistIds = wishlistManager.getWishlistProductIds()

                val token = userPreferences.getToken()
                val serverProducts = if (!token.isNullOrBlank()) {
                    wishlistRepository.sync(token, wishlistIds).getOrNull()
                } else {
                    null
                }

                if (serverProducts != null) {
                    // Server sudah menyatukan wishlist lokal + server
                    wishlistManager.replaceFromServer(serverProducts)
                    wishlistProducts = serverProducts
                    isLoading = false
                    return@launch
                }
                
                if (wishlistIds.isEmpty()) {
                    wishlistProducts = emptyList()
                    isLoading = false
                    return@launch
                }
                
                // Load all products and filter by wishlist IDs
                val productsResult = productRepository.getProducts()
                if (productsResult.isSuccess) {
                    val allProducts = productsResult.getOrNull() ?: emptyList()
                    wishlistProducts = allProducts.filter { it.id in wishlistIds }
                } else {
                    errorMessage = "Gagal memuat favorit. Periksa koneksi internetmu."
                }
            } catch (e: Exception) {
                errorMessage = "Gagal memuat favorit. Periksa koneksi internetmu."
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                CircleShape
                            )
                            .clickable { navController.popBackStack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        StudioEyebrow("Koleksi pribadi", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Favorit Saya",
                            color = Charcoal,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            if (wishlistProducts.isEmpty()) "Belum ada barang tersimpan"
                            else wishlistProducts.size.toString() + " barang tersimpan",
                            color = MutedSlate,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    // Shimmer Loading Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(6) {
                            ShimmerProductCardItem()
                        }
                    }
                }
                
                errorMessage != null -> {
                    // Error State
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .background(
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Gagal memuat favorit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = errorMessage ?: "Periksa koneksi internetmu lalu coba lagi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { refreshTrigger++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Coba lagi", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                
                wishlistProducts.isEmpty() -> {
                    // Animated Empty State
                    val pulseAnim = rememberInfiniteTransition(label = "pulse")
                    val heartScale by pulseAnim.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "heart_pulse"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(44.dp)
                                    .scale(heartScale),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Belum ada favorit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Simpan produk favoritmu di sini.\nKetuk ❤ pada produk untuk menyimpannya!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { navController.navigate(Screen.Explore.route) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Jelajahi produk", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                
                else -> {
                    // Content: Product Grid using PremiumProductCard
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(wishlistProducts) { index, product ->
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(300, delayMillis = (index % 6) * 50)) +
                                        scaleIn(tween(300, delayMillis = (index % 6) * 50), initialScale = 0.92f)
                            ) {
                                PremiumProductCard(
                                    product = product,
                                    isInWishlist = true,
                                    onWishlistToggle = { removeTarget = product },
                                    onClick = {
                                        navController.navigate(Screen.ProductDetail.createRoute(product.id))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    removeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    "Hapus dari favorit?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        target.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Produk ini akan dihapus dari daftar favoritmu.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        wishlistManager.removeFromWishlist(target.id)
                        wishlistProducts = wishlistProducts.filterNot { it.id == target.id }
                        removeTarget = null
                        scope.launch {
                            userPreferences.getToken()?.let { token ->
                                wishlistRepository.remove(token, target.id)
                            }
                            refreshTrigger++
                        }
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) {
                    Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

// Legacy stub — kept for backward compile compatibility
@Composable
fun WishlistProductCard(
    product: Product,
    onProductClick: () -> Unit,
    onRemoveClick: () -> Unit
) {}
