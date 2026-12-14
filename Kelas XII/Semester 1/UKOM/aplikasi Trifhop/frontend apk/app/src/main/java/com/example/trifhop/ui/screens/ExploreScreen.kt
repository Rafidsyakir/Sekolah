package com.example.trifhop.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.model.Category
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.repository.ProductRepository
import com.example.trifhop.data.local.CartManager
import com.example.trifhop.data.local.WishlistManager
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    navController: NavController,
    productRepository: ProductRepository,
    cartManager: CartManager,
    categoryId: Int? = null
) {
    val context = LocalContext.current
    val wishlistManager = remember { WishlistManager.getInstance(context) }
    
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var filteredProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }

    // Filter lanjutan
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedCondition by remember { mutableStateOf<String?>(null) }
    var minPrice by remember { mutableStateOf("") }
    var maxPrice by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf("newest") }

    val hasAdvancedFilter = selectedCondition != null || minPrice.isNotBlank() ||
        maxPrice.isNotBlank() || sortBy != "newest"
    val isFilterActive = selectedCategory != null || hasAdvancedFilter
    val activeAdvancedCount = listOf(
        selectedCondition != null,
        minPrice.isNotBlank(),
        maxPrice.isNotBlank(),
        sortBy != "newest"
    ).count { it }

    val resetAllFilters = {
        searchQuery = ""
        selectedCategory = null
        selectedCondition = null
        minPrice = ""
        maxPrice = ""
        sortBy = "newest"
    }

    // Load data
    LaunchedEffect(refreshKey) {
        isLoading = true
        errorMessage = null
        try {
            // Load categories
            val categoriesResult = productRepository.getCategories()
            if (categoriesResult.isSuccess) {
                categories = categoriesResult.getOrNull() ?: emptyList()

                // Set selected category if categoryId provided
                if (categoryId != null) {
                    selectedCategory = categories.find { it.id == categoryId }
                }
            }

            // Load products
            val productsResult = productRepository.getProducts()
            if (productsResult.isSuccess) {
                products = productsResult.getOrNull() ?: emptyList()
                filteredProducts = products
            } else {
                errorMessage = productsResult.exceptionOrNull()?.message
            }
        } catch (e: Exception) {
            errorMessage = e.message
        } finally {
            isLoading = false
        }
    }
    
    // Filter products
    LaunchedEffect(searchQuery, selectedCategory, selectedCondition, minPrice, maxPrice, sortBy) {
        val min = minPrice.toDoubleOrNull()
        val max = maxPrice.toDoubleOrNull()

        val result = products.filter { product ->
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.description.orEmpty().contains(searchQuery, ignoreCase = true) ||
                product.brand.orEmpty().contains(searchQuery, ignoreCase = true)
            }

            val matchesCategory = if (selectedCategory == null) {
                true
            } else {
                product.category?.id == selectedCategory?.id ||
                product.categoryId == selectedCategory?.id
            }

            val matchesCondition = selectedCondition == null ||
                product.condition.equals(selectedCondition, ignoreCase = true)

            val matchesPrice = (min == null || product.price >= min) &&
                (max == null || product.price <= max)

            matchesSearch && matchesCategory && matchesCondition && matchesPrice
        }

        filteredProducts = when (sortBy) {
            "price_asc" -> result.sortedBy { it.price }
            "price_desc" -> result.sortedByDescending { it.price }
            "name_asc" -> result.sortedBy { it.name.lowercase() }
            else -> result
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
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp)
                    ) {
                        StudioEyebrow("Katalog", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Jelajah",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AnimatedContent(
                            targetState = "${filteredProducts.size} produk tersedia",
                            transitionSpec = {
                                slideInVertically { -it } + fadeIn() togetherWith
                                    slideOutVertically { it } + fadeOut()
                            },
                            label = "count_anim"
                        ) { count ->
                            Text(
                                count,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Filter button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isFilterActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.dp,
                                if (isFilterActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                                RoundedCornerShape(50)
                            )
                            .clickable { showFilterSheet = true }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = null,
                            tint = if (isFilterActive) MaterialTheme.colorScheme.onPrimary
                                   else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isFilterActive) "Filter ${activeAdvancedCount + if (selectedCategory != null) 1 else 0}"
                            else "Filter",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFilterActive) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Search field
                ExploreSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClear = { searchQuery = "" }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Category filter chips
            if (categories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ExploreFilterChip(
                            label = "Semua",
                            isSelected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        ExploreFilterChip(
                            label = cat.name,
                            isSelected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            }
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    thickness = 1.dp
                )
            }

            if (hasAdvancedFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        activeAdvancedCount.toString() + " filter lanjutan aktif",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(
                        onClick = {
                            selectedCondition = null
                            minPrice = ""
                            maxPrice = ""
                            sortBy = "newest"
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            "Reset",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Products grid
            when {
                isLoading -> {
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

                errorMessage != null && products.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        TrifhopEmptyState(
                            icon = Icons.Outlined.CloudOff,
                            title = "Gagal memuat produk",
                            subtitle = errorMessage ?: "Periksa koneksi internetmu lalu coba lagi.",
                            actionText = "Coba lagi",
                            onAction = { refreshKey++ }
                        )
                    }
                }

                filteredProducts.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(40.dp)
                        ) {
                            // Animated empty icon
                            val pulse by rememberInfiniteTransition(label = "pulse")
                                .animateFloat(
                                    initialValue = 0.9f,
                                    targetValue = 1.1f,
                                    animationSpec = infiniteRepeatable(
                                        tween(1000),
                                        RepeatMode.Reverse
                                    ),
                                    label = "pulse_scale"
                                )
                            Icon(
                                Icons.Outlined.SearchOff, null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                modifier = Modifier.size(90.dp).scale(pulse)
                            )
                            Text(
                                if (searchQuery.isNotBlank() || isFilterActive) "Produk tidak ditemukan"
                                else "Belum ada produk di kategori ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (searchQuery.isNotBlank() || isFilterActive)
                                    "Coba kata kunci lain atau longgarkan filter."
                                else "Produk akan segera tersedia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank() || isFilterActive) {
                                Button(
                                    onClick = resetAllFilters,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Clear, null,
                                        modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset filter")
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredProducts, key = { _, p -> p.id }) { index, product ->
                            var isInWishlist by remember { mutableStateOf(wishlistManager.isInWishlist(product.id)) }
                            // Stagger entrance animation
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(
                                    tween(300, delayMillis = (index % 6) * 50)
                                ) + slideInVertically(
                                    tween(300, delayMillis = (index % 6) * 50)
                                ) { it / 4 }
                            ) {
                                PremiumProductCard(
                                    product = product,
                                    modifier = Modifier.fillMaxWidth(),
                                    isInWishlist = isInWishlist,
                                    onWishlistToggle = {
                                        isInWishlist = wishlistManager.toggleWishlist(product.id)
                                    },
                                    onClick = { navController.navigate("detail/${product.id}") },
                                    showQuickAdd = product.isAvailable(),
                                    onQuickAddClick = { cartManager.addToCart(product) }
                                )
                            }
                        }
                        // Bottom padding
                        item(span = { GridItemSpan(2) }) {
                            Spacer(Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ExploreFilterSheet(
            selectedCondition = selectedCondition,
            onConditionChange = { selectedCondition = it },
            minPrice = minPrice,
            onMinPriceChange = { minPrice = it },
            maxPrice = maxPrice,
            onMaxPriceChange = { maxPrice = it },
            sortBy = sortBy,
            onSortChange = { sortBy = it },
            onReset = {
                selectedCondition = null
                minPrice = ""
                maxPrice = ""
                sortBy = "newest"
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────
//  SEARCH FIELD
// ─────────────────────────────────────────────────────────────
@Composable
fun ExploreSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) TrifhopBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        label = "search_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isFocused) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Search,
                null,
                tint = if (isFocused) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused },
            textStyle = TextStyle(
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal
            ),
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            "Cari barang thrift...",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    inner()
                }
            }
        )
        AnimatedVisibility(visible = query.isNotBlank(),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .clickable { onClear() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Hapus pencarian",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  FILTER CHIP
// ─────────────────────────────────────────────────────────────
@Composable
fun ExploreFilterChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "chip_scale"
    )
    Row(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreFilterSheet(
    selectedCondition: String?,
    onConditionChange: (String?) -> Unit,
    minPrice: String,
    onMinPriceChange: (String) -> Unit,
    maxPrice: String,
    onMaxPriceChange: (String) -> Unit,
    sortBy: String,
    onSortChange: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val conditions = listOf(
        "" to "Semua",
        "new" to "Baru",
        "like_new" to "Seperti baru",
        "good" to "Bekas baik",
        "fair" to "Bekas"
    )
    val sorts = listOf(
        "newest" to "Terbaru",
        "price_asc" to "Termurah",
        "price_desc" to "Termahal",
        "name_asc" to "Nama A-Z"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Filter Produk",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                "Kondisi",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(conditions.size) { index ->
                    val value = conditions[index].first
                    val label = conditions[index].second
                    FilterChip(
                        selected = (selectedCondition ?: "") == value,
                        onClick = { onConditionChange(value.ifBlank { null }) },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TrifhopBlue,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
            }

            Text(
                "Rentang Harga",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minPrice,
                    onValueChange = { input -> onMinPriceChange(input.filter { it.isDigit() }.take(9)) },
                    label = { Text("Min (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = maxPrice,
                    onValueChange = { input -> onMaxPriceChange(input.filter { it.isDigit() }.take(9)) },
                    label = { Text("Maks (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Text(
                "Urutkan",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sorts.size) { index ->
                    val value = sorts[index].first
                    val label = sorts[index].second
                    FilterChip(
                        selected = sortBy == value,
                        onClick = { onSortChange(value) },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TrifhopBlue,
                            selectedLabelColor = SurfaceWhite
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                ) {
                    Text("Terapkan")
                }
            }
        }
    }
}

