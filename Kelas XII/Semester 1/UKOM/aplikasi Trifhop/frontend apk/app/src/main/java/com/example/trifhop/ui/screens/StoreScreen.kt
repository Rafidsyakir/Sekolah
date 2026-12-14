package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.WishlistManager
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.network.SellerStoreData
import com.example.trifhop.data.network.StoreSeller
import com.example.trifhop.ui.components.PremiumProductCard
import com.example.trifhop.ui.components.ShimmerLoadingBox
import com.example.trifhop.ui.components.ShimmerProductCardItem
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Halaman toko penjual: profil singkat + semua produk yang sedang tayang.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    navController: NavController,
    sellerId: Int,
    wishlistManager: WishlistManager
) {
    var store by remember { mutableStateOf<SellerStoreData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(sellerId, refreshTrigger) {
        isLoading = true
        errorMessage = null
        try {
            val response = RetrofitClient.apiService.getSellerStore(sellerId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                store = body.data
            } else {
                errorMessage = body?.message?.takeIf { it.isNotBlank() } ?: "Toko tidak dapat dimuat."
            }
        } catch (e: Exception) {
            errorMessage = "Tidak dapat terhubung ke server. Periksa koneksi internetmu."
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        text = store?.seller?.name ?: "Toko Penjual",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            val data = store
            when {
                isLoading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        userScrollEnabled = false
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                ShimmerLoadingBox()
                            }
                        }
                        items(6) {
                            ShimmerProductCardItem()
                        }
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            "Gagal memuat toko",
                            color = Charcoal,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            errorMessage ?: "Periksa koneksi internetmu lalu coba lagi.",
                            color = MutedSlate,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { refreshTrigger++ },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                        ) {
                            Text("Coba lagi")
                        }
                    }
                }

                data == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("Toko tidak ditemukan", color = Charcoal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Toko ini mungkin sudah tidak aktif atau tautannya sudah berubah.",
                            color = MutedSlate,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { navController.popBackStack() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Kembali")
                        }
                    }
                }

                else -> {
                    val auctionProducts = data.products.filter { it.saleType == "auction" }
                    val fixedProducts = data.products.filter { it.saleType != "auction" }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StoreHeader(data.seller)
                        }

                        if (data.products.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Storefront,
                                        contentDescription = null,
                                        tint = MutedSlate,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        "Belum ada produk",
                                        color = Charcoal,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        "Penjual ini belum menayangkan produk. Cek lagi nanti.",
                                        color = MutedSlate,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (auctionProducts.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                StoreSectionHeader(
                                    title = "Sedang dilelang",
                                    subtitle = "Pasang penawaran sebelum waktu lelang habis",
                                    count = auctionProducts.size
                                )
                            }
                            items(auctionProducts, key = { "auction-${it.id}" }) { product ->
                                PremiumProductCard(
                                    product = product,
                                    isInWishlist = wishlistManager.isInWishlist(product.id),
                                    onWishlistToggle = { wishlistManager.toggleWishlist(product.id) },
                                    onClick = { navController.navigate(Screen.ProductDetail.createRoute(product.id)) }
                                )
                            }
                        }

                        if (fixedProducts.isNotEmpty()) {
                            if (auctionProducts.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    StoreSectionHeader(
                                        title = "Produk toko",
                                        subtitle = "Bisa langsung dibeli",
                                        count = fixedProducts.size
                                    )
                                }
                            }
                            items(fixedProducts, key = { "fixed-${it.id}" }) { product ->
                                PremiumProductCard(
                                    product = product,
                                    isInWishlist = wishlistManager.isInWishlist(product.id),
                                    onWishlistToggle = { wishlistManager.toggleWishlist(product.id) },
                                    onClick = { navController.navigate(Screen.ProductDetail.createRoute(product.id)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreSectionHeader(title: String, subtitle: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Charcoal,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = MutedSlate,
                fontSize = 11.sp
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = TrifhopBlue.copy(alpha = 0.12f)
        ) {
            Text(
                text = count.toString(),
                color = TrifhopBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun StoreHeader(seller: StoreSeller?) {
    val joined = remember(seller?.joinedAt) {
        seller?.joinedAt?.take(10)?.let { raw ->
            runCatching {
                val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val output = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))
                output.format(input.parse(raw)!!)
            }.getOrNull() ?: raw
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(InputFill, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = TrifhopBlue.copy(alpha = 0.15f)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = TrifhopBlue,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    seller?.name ?: "Penjual Trifhop",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Charcoal
                )
                Text(
                    if (joined != null) "Bergabung $joined" else "Penjual Trifhop",
                    fontSize = 12.sp,
                    color = MutedSlate
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StoreStat(
                label = "Produk",
                value = (seller?.productCount ?: 0).toString()
            )
            StoreStat(
                label = "Terjual",
                value = (seller?.soldCount ?: 0).toString()
            )
            StoreStat(
                label = "Rating",
                value = if ((seller?.reviewCount ?: 0) > 0) {
                    String.format(Locale.US, "%.1f", seller?.rating ?: 0.0)
                } else {
                    "-"
                }
            )
        }
    }
}

@Composable
private fun StoreStat(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Charcoal)
            Text(label, fontSize = 11.sp, color = MutedSlate)
        }
    }
}
