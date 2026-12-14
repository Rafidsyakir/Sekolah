package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Auction
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.ui.components.TrifhopPill
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.AuctionViewModel
import com.example.trifhop.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionListScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val viewModel: AuctionViewModel = viewModel()
    val mainViewModel: MainViewModel = viewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val state by viewModel.listState.collectAsState()
    val categories by mainViewModel.categories.collectAsState()
    val token = userPreferences.getToken()
    var search by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("active") }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    LaunchedEffect(selectedFilter, selectedCategoryId, search, token) {
        delay(if (search.isBlank()) 0 else 350)
        viewModel.loadAuctions(
            status = selectedFilter,
            categoryId = selectedCategoryId,
            search = search,
            token = token,
            force = true
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Column {
                        Text("Lelang Trifhop", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 20.sp)
                        Text("Tawar, menangkan, punya barang one-of-a-kind.", color = MutedSlate, fontSize = 11.sp)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.loadAuctions(selectedFilter, categoryId = selectedCategoryId, search = search, token = token, force = true)
                    }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (userPreferences.isLoggedIn()) navController.navigate(Screen.CreateAuction.route)
                    else navController.navigate(Screen.Login.route)
                },
                containerColor = IndigoPrimary,
                contentColor = Color.White,
                icon = { Icon(Icons.Filled.Gavel, contentDescription = null) },
                text = { Text("Jual Lelang", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AuctionHeroCard(
                    liveCount = state.auctions.count { it.isLive(now) },
                    onClick = {
                        if (userPreferences.isLoggedIn()) navController.navigate(Screen.MyAuctions.route)
                        else navController.navigate(Screen.Login.route)
                    }
                )
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari barang lelang...", fontSize = 13.sp, color = MutedSlate) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = MutedSlate) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite,
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = Charcoal,
                        unfocusedTextColor = Charcoal,
                        cursorColor = IndigoPrimary
                    )
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "active" to "Sedang Live",
                        "ending" to "Segera Berakhir",
                        "history" to "Riwayat Lelang"
                    ).forEach { (value, label) ->
                        TrifhopPill(
                            text = label,
                            selected = selectedFilter == value,
                            onClick = { selectedFilter = value }
                        )
                    }
                }
            }

            item {
                Column {
                    Text("Kategori", color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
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
                                onClick = {
                                    selectedCategoryId = if (selectedCategoryId == category.id) null else category.id
                                }
                            )
                        }
                    }
                }
            }

            if (state.isLoading && state.auctions.isEmpty()) {
                items(3) { AuctionCardSkeleton() }
            } else if (state.error != null && state.auctions.isEmpty()) {
                item {
                    AuctionErrorState(state.error ?: "Gagal memuat lelang.") {
                        viewModel.loadAuctions(selectedFilter, search = search, token = token, force = true)
                    }
                }
            } else if (state.auctions.isEmpty()) {
                item {
                    AuctionEmptyState(
                        title = when {
                            search.isNotBlank() -> "Lelang tidak ditemukan"
                            selectedCategoryId != null -> "Belum ada lelang di kategori ini"
                            else -> "Belum ada lelang"
                        },
                        message = when {
                            search.isNotBlank() -> "Coba kata kunci lain atau lihat semua lelang."
                            selectedCategoryId != null -> "Pilih kategori lain atau lihat semua lelang."
                            else -> "Jadilah yang pertama melelang barang thrift langka."
                        }
                    )
                }
            } else {
                items(state.auctions, key = { it.id }) { auction ->
                    AuctionCard(auction = auction, now = now, onClick = {
                        navController.navigate(Screen.AuctionDetail.createRoute(auction.id))
                    })
                }
            }
        }
    }
}

@Composable
fun AuctionHeroCard(liveCount: Int, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(ObsidianPanel, ObsidianPanel3, Color(0xFF3B2D63))
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("TRIFHOP AUCTION", color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Satu barang, satu pemenang.",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "Pasang tawaran terbaikmu sebelum waktu habis. Barang thrift pilihan, harga ditentukan kamu.",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuctionHeroBadge("$liveCount live")
                    AuctionHeroBadge("Anti-sniping")
                    AuctionHeroBadge("Beli langsung")
                }
            }
        }
    }
}

@Composable
private fun AuctionHeroBadge(text: String) {
    Surface(color = Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
        Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

@Composable
fun AuctionCard(auction: Auction, now: Long = System.currentTimeMillis(), onClick: () -> Unit) {
    val product = auction.product
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 132.dp)
                    .clip(RoundedCornerShape(14.dp))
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
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(7.dp),
                    color = Color(auction.statusColor()),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (auction.isLive(now)) "LIVE" else auction.statusLabel.uppercase(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product?.name ?: "Barang lelang",
                    color = Charcoal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("oleh " + (auction.seller?.name ?: "Penjual"), color = MutedSlate, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (auction.bidsCount == 0) "Harga awal" else "Tawaran tertinggi",
                    color = MutedSlate,
                    fontSize = 10.sp
                )
                Text(
                    text = auction.formattedPrice(),
                    color = IndigoPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = if (auction.isLive(now)) WarningOrange else MutedSlate, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = auction.countdownText(now),
                        color = if (auction.isLive(now)) WarningOrange else MutedSlate,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(auction.bidsCount.toString() + " bid", color = MutedSlate, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun AuctionErrorState(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Gavel, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text("Lelang belum bisa dimuat", color = Charcoal, fontWeight = FontWeight.Bold)
            Text(message, color = MutedSlate, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(14.dp))
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary), shape = RoundedCornerShape(10.dp)) {
                Text("Coba lagi", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AuctionEmptyState(title: String, message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Gavel, contentDescription = null, tint = IndigoPrimary.copy(alpha = 0.65f), modifier = Modifier.size(42.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, color = Charcoal, fontWeight = FontWeight.Bold)
            Text(message, color = MutedSlate, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun AuctionCardSkeleton() {
    Surface(
        modifier = Modifier.fillMaxWidth().height(156.dp),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(Modifier.padding(12.dp)) {
            Box(Modifier.size(width = 112.dp, height = 132.dp).clip(RoundedCornerShape(14.dp)).background(InputFill))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(0.85f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(InputFill))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.55f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(InputFill))
                Spacer(Modifier.weight(1f))
                Box(Modifier.fillMaxWidth(0.6f).height(20.dp).clip(RoundedCornerShape(4.dp)).background(InputFill))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.75f).height(10.dp).clip(RoundedCornerShape(4.dp)).background(InputFill))
            }
        }
    }
}