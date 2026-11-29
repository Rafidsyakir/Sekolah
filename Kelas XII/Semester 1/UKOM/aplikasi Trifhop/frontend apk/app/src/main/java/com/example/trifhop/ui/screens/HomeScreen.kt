package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.CartManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.repository.ProductRepository
import com.example.trifhop.ui.components.ShimmerProductCardItem
import com.example.trifhop.ui.components.formatCondition
import com.example.trifhop.ui.components.TrifhopDimens
import com.example.trifhop.ui.components.TrifhopEmptyState
import com.example.trifhop.ui.components.TrifhopPill
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    productRepository: ProductRepository,
    cartManager: CartManager
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context) }
    val viewModel: MainViewModel = viewModel()

    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val user = remember { userPreferences.getUser() }
    val cartCount = cartManager.getCartCount()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }

    val filteredProducts = remember(products, selectedCategoryId, searchQuery) {
        products.filter { product ->
            val matchesCategory = selectedCategoryId == null || product.categoryId == selectedCategoryId
            val matchesSearch = searchQuery.isBlank() ||
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.description.contains(searchQuery, ignoreCase = true) ||
                product.brand?.contains(searchQuery, ignoreCase = true) == true
            matchesCategory && matchesSearch
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = TrifhopDimens.screenPadding,
            end = TrifhopDimens.screenPadding,
            top = 8.dp,
            bottom = 28.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap),
        verticalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap)
    ) {
        item(span = { GridItemSpan(2) }) {
            HomeTopBar(
                userName = user?.name ?: "Thrifter",
                cartCount = cartCount,
                onAvatarClick = { navController.navigate(Screen.Profile.route) },
                onCartClick = { navController.navigate(Screen.Cart.route) }
            )
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(12.dp))
            HomeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrifhopPill(
                    text = "Semua",
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null }
                )
                categories.forEach { category ->
                    TrifhopPill(
                        text = category.name,
                        selected = selectedCategoryId == category.id,
                        onClick = { selectedCategoryId = category.id }
                    )
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(4.dp))
            SellPromoCard(onClick = { navController.navigate(Screen.SellItem.route) })
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (searchQuery.isBlank()) "Rekomendasi untukmu" else "Hasil pencarian",
                    color = Charcoal,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${filteredProducts.size} barang",
                    color = MutedSlate,
                    fontSize = 11.sp
                )
            }
        }

        when {
            isLoading && products.isEmpty() -> {
                items(4) {
                    ShimmerProductCardItem()
                }
            }

            errorMessage != null && products.isEmpty() -> {
                item(span = { GridItemSpan(2) }) {
                    TrifhopEmptyState(
                        icon = Icons.Outlined.Search,
                        title = "Gagal memuat produk",
                        subtitle = errorMessage ?: "Periksa koneksi internetmu.",
                        actionText = "Coba lagi",
                        onAction = { viewModel.refresh() }
                    )
                }
            }

            filteredProducts.isEmpty() -> {
                item(span = { GridItemSpan(2) }) {
                    TrifhopEmptyState(
                        icon = Icons.Outlined.Search,
                        title = "Barang tidak ditemukan",
                        subtitle = "Coba kata kunci lain atau pilih kategori berbeda."
                    )
                }
            }

            else -> {
                items(filteredProducts, key = { it.id }) { product ->
                    HomeProductCard(
                        product = product,
                        onClick = {
                            navController.navigate(Screen.ProductDetail.createRoute(product.id))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    userName: String,
    cartCount: Int,
    onAvatarClick: () -> Unit,
    onCartClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(IndigoPrimary.copy(alpha = 0.14f), CircleShape)
                .clickable { onAvatarClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                userName.trim().firstOrNull()?.uppercase() ?: "T",
                color = TrifhopBlue,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Halo, ${userName.substringBefore(' ')}",
                color = MutedSlate,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Mau thrift apa hari ini?",
                color = Charcoal,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .background(SurfaceWhite, CircleShape)
                .border(1.dp, CardBorder, CircleShape)
                .clickable { onCartClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ShoppingBag,
                contentDescription = "Keranjang",
                tint = Charcoal,
                modifier = Modifier.size(20.dp)
            )
            if (cartCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(17.dp)
                        .background(Emerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (cartCount > 9) "9+" else cartCount.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSearchBar(query: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(SurfaceWhite, RoundedCornerShape(50))
            .border(1.dp, CardBorder, RoundedCornerShape(50))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Search,
            contentDescription = null,
            tint = MutedSlate,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(color = Charcoal, fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { innerTextField ->
                Box {
                    if (query.isBlank()) {
                        Text(
                            "Cari barang thrift...",
                            color = MutedSlate,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (query.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Hapus pencarian",
                    tint = MutedSlate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SellPromoCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateDark, RoundedCornerShape(TrifhopDimens.cardRadius))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Emerald.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Sell,
                contentDescription = null,
                tint = EmeraldLight,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Jual barang thrift-mu",
                color = OnDark,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Foto, tentukan harga, lalu kirim untuk moderasi.",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text("Jual", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeProductCard(product: Product, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TrifhopDimens.cardRadius))
            .background(SurfaceWhite)
            .border(1.dp, CardBorder, RoundedCornerShape(TrifhopDimens.cardRadius))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(InputFill)
        ) {
            AsyncImage(
                model = product.getFullImageUrl(ApiConfig.BASE_URL),
                contentDescription = product.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(SurfaceWhite.copy(alpha = 0.92f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    formatCondition(product.condition)
                        .replaceFirstChar { it.uppercase() },
                    color = Charcoal,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                product.name,
                color = Charcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                product.getFormattedPrice(),
                color = Emerald,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                listOfNotNull(
                    product.size.takeIf { it.isNotBlank() },
                    product.brand?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").ifBlank { "Thrift pilihan" },
                color = MutedSlate,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
