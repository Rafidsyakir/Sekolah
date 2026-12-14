package com.example.trifhop.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.activity.ComponentActivity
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
import com.example.trifhop.ui.components.animateListItem
import com.example.trifhop.ui.components.pressScale
import com.example.trifhop.ui.components.formatCondition
import com.example.trifhop.ui.components.TrifhopDimens
import com.example.trifhop.ui.components.TrifhopEmptyState
import com.example.trifhop.ui.components.TrifhopPill
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    productRepository: ProductRepository,
    cartManager: CartManager,
    darkTheme: Boolean = true,
    onDarkThemeChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context) }
    val viewModel: MainViewModel = viewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)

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

    val ambient = rememberInfiniteTransition(label = "home_ambient")
    val ambientAlpha by ambient.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_ambient_alpha"
    )
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = ambientAlpha }
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.13f), Color.Transparent),
                            center = Offset(size.width * 0.92f, 0f),
                            radius = size.width * 0.92f
                        )
                    )
                }
        )

        LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = TrifhopDimens.screenPadding,
            end = TrifhopDimens.screenPadding,
            top = 10.dp,
            bottom = 28.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap),
        verticalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap)
    ) {
        item(span = { GridItemSpan(2) }) {
            HomeTopBar(
                userName = user?.name ?: "Thrifter",
                cartCount = cartCount,
                isDark = darkTheme,
                onToggleTheme = { onDarkThemeChange(!darkTheme) },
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
            Spacer(Modifier.height(10.dp))
            AuctionPromoCard(onClick = { navController.navigate(Screen.AuctionList.route) })
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    StudioEyebrow(if (searchQuery.isBlank()) "Kurasi katalog" else "Pencarian")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (searchQuery.isBlank()) "Rekomendasi untukmu" else "Hasil pencarian",
                        color = Charcoal,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${filteredProducts.size} barang pilihan",
                        color = MutedSlate,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceWhite)
                        .border(1.dp, CardBorder, RoundedCornerShape(50))
                        .clickable { navController.navigate(Screen.Explore.route) }
                        .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "Lihat semua",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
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
                itemsIndexed(filteredProducts, key = { _, product -> product.id }) { index, product ->
                    HomeProductCard(
                        product = product,
                        modifier = Modifier.animateListItem(index % 8),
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

@Composable
private fun HomeTopBar(
    userName: String,
    cartCount: Int,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onAvatarClick: () -> Unit,
    onCartClick: () -> Unit
) {
    val initial = userName.trim().firstOrNull()?.uppercase() ?: "T"
    val firstName = userName.substringBefore(' ').ifBlank { "Thrifter" }
    val toggleRotation by animateFloatAsState(
        targetValue = if (isDark) 0f else 180f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "theme_icon_rotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .padding(2.dp)
                .clickable { onAvatarClick() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(SurfaceWhite),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initial,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                "HALO, ${firstName.uppercase()}",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Mau thrift apa hari ini?",
                color = Charcoal,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.35).sp,
                lineHeight = 24.sp
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(SurfaceWhite)
                .border(1.dp, CardBorder, CircleShape)
                .clickable { onToggleTheme() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (isDark) "Aktifkan mode terang" else "Aktifkan mode gelap",
                tint = Charcoal,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer { rotationZ = toggleRotation }
            )
        }

        Spacer(Modifier.width(8.dp))

        Box(modifier = Modifier.size(44.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(SurfaceWhite)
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
            }
            if (cartCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(17.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (cartCount > 9) "9+" else cartCount.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSearchBar(query: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else CardBorder,
        animationSpec = tween(180),
        label = "search_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceWhite)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            interactionSource = interaction,
            textStyle = TextStyle(color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(22.dp))
            .background(TrifhopForest)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        // Lingkaran mint lembut di sudut kanan, seperti glow panel admin.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 26.dp, y = (-34).dp)
                .size(118.dp)
                .background(StudioMintOnDark.copy(alpha = 0.10f), CircleShape)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioMintOnDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Sell,
                    contentDescription = null,
                    tint = ObsidianBg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                StudioEyebrow("Jual barang", color = StudioMintOnDark)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Punya barang nganggur?",
                    color = OnDark,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Foto, tentukan harga, lalu kirim untuk moderasi.",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioMintOnDark,
                    contentColor = ObsidianBg
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Text("Jual", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AuctionPromoCard(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(22.dp))
            .background(TrifhopForest)
            .border(1.dp, ObsidianLavender.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianLavender.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Gavel,
                contentDescription = null,
                tint = ObsidianLavender,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            StudioEyebrow("Lelang aktif", color = ObsidianAmber)
            Spacer(Modifier.height(4.dp))
            Text(
                "Lelang Trifhop",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "Satu barang, satu pemenang. Pasang tawaran terbaikmu.",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianLavender,
                contentColor = Color(0xFF24134F)
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Text("Lihat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeProductCard(
    product: Product,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.975f)
            .clip(shape)
            .background(SurfaceWhite)
            .border(1.dp, CardBorder.copy(alpha = 0.8f), shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 5f)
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
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .background(SurfaceWhite.copy(alpha = 0.94f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    formatCondition(product.condition)
                        .replaceFirstChar { it.uppercase() },
                    color = Charcoal,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(
                product.name,
                color = Charcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
                letterSpacing = 0.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                product.getFormattedPrice(),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        product.size.takeIf { it.isNotBlank() },
                        product.brand?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifBlank { "Thrift pilihan" },
                    color = MutedSlate,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (product.stock in 1..5) {
                    Text(
                        "Sisa ${product.stock}",
                        color = WarningOrange,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
