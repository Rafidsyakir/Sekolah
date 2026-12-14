package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.StudioTabRail
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.AuctionViewModel
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAuctionsScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val viewModel: AuctionViewModel = viewModel()
    val state by viewModel.myState.collectAsState()
    val token = userPreferences.getToken()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cancelTarget by remember { mutableStateOf<Auction?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMyMessage()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    LaunchedEffect(token) {
        token?.let { viewModel.loadMyAuctions(it) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TrifhopTopBar(
                title = { Text("Lelang Saya", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.CreateAuction.route) }) {
                        Icon(Icons.Filled.Add, contentDescription = "Buat lelang", tint = IndigoPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            StudioTabRail(
                labels = listOf("Lelang Saya", "Bid Saya", "Dipantau"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            if (token.isNullOrBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(40.dp))
                        Text("Masuk untuk melihat lelangmu", color = Charcoal, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                        Button(
                            onClick = { navController.navigate(Screen.Login.route) },
                            modifier = Modifier.padding(top = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                        ) { Text("Masuk") }
                    }
                }
            } else if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            } else {
                val list = when (selectedTab) {
                    0 -> state.myAuctions
                    1 -> state.myBids
                    else -> state.watchedAuctions
                }
                if (state.error != null && list.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error ?: "Gagal memuat lelang.", color = MutedSlate, fontSize = 12.sp)
                            TextButton(onClick = { token?.let { viewModel.loadMyAuctions(it) } }) { Text("Coba lagi") }
                        }
                    }
                } else if (list.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, tint = IndigoPrimary.copy(alpha = 0.55f), modifier = Modifier.size(40.dp))
                            Text(
                                when (selectedTab) {
                                    0 -> "Belum ada lelang"
                                    1 -> "Belum ada bid"
                                    else -> "Belum ada lelang dipantau"
                                },
                                color = Charcoal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            Text(
                                when (selectedTab) {
                                    0 -> "Mulai lelang barang thrift-mu dan biarkan pembeli menawar."
                                    1 -> "Temukan barang lelang yang menarik di halaman Lelang."
                                    else -> "Tekan ikon hati pada lelang untuk memantaunya di sini."
                                },
                                color = MutedSlate,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Button(
                                onClick = {
                                    if (selectedTab == 0) navController.navigate(Screen.CreateAuction.route)
                                    else navController.navigate(Screen.AuctionList.route)
                                },
                                modifier = Modifier.padding(top = 12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                            ) {
                                Text(
                                    when (selectedTab) {
                                        0 -> "Buat Lelang"
                                        1 -> "Cari Lelang"
                                        else -> "Jelajahi Lelang"
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                when (selectedTab) {
                                    0 -> "Kelola status lelang yang kamu buat."
                                    1 -> "Pantau bid dan status kemenanganmu."
                                    else -> "Lelang yang kamu pantau akan tampil di sini."
                                },
                                color = MutedSlate,
                                fontSize = 11.sp
                            )
                        }
                        items(list, key = { it.id }) { auction ->
                            MyAuctionRow(
                                auction = auction,
                                isBidTab = selectedTab == 1,
                                isWatchTab = selectedTab == 2,
                                isRelisting = state.relistingId == auction.id,
                                now = now,
                                onCancel = if (selectedTab == 0 && auction.status == "pending_review") {
                                    { cancelTarget = auction }
                                } else null,
                                onEdit = if (selectedTab == 0 && auction.status == "rejected") {
                                    { navController.navigate(Screen.EditAuction.createRoute(auction.id)) }
                                } else null,
                                onRelist = if (selectedTab == 0 && auction.canRelistNow()) {
                                    { token?.let { viewModel.relistAuction(it, auction.id) } }
                                } else null
                            ) {
                                navController.navigate(Screen.AuctionDetail.createRoute(auction.id))
                            }
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { auction ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            icon = { Icon(Icons.Filled.Gavel, contentDescription = null, tint = ErrorRed) },
            title = { Text("Batalkan lelang?") },
            text = { Text("Lelang " + (auction.product?.name ?: "ini") + " belum tayang dan belum memiliki bid. Tindakan ini tidak bisa dibatalkan.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val currentToken = token
                        cancelTarget = null
                        if (currentToken != null) viewModel.cancelAuction(currentToken, auction.id)
                    }
                ) { Text("Ya, batalkan", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("Kembali") } }
        )
    }
}

private fun formatRupiah(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply { maximumFractionDigits = 0 }
    return "Rp " + formatter.format(value)
}

@Composable
private fun MyAuctionRow(
    auction: Auction,
    isBidTab: Boolean,
    isWatchTab: Boolean,
    isRelisting: Boolean,
    now: Long,
    onCancel: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onRelist: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(InputFill)
            ) {
                auction.product?.let {
                    AsyncImage(
                        model = it.getFullImageUrl(ApiConfig.getBaseUrl()),
                        contentDescription = it.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    auction.product?.name ?: "Barang lelang",
                    color = Charcoal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(auction.statusColor()).copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            auction.statusLabel,
                            color = Color(auction.statusColor()),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(auction.formattedPrice(), color = IndigoPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        isWatchTab -> "Dipantau · " + auction.countdownText(now)
                        isBidTab -> {
                            if (auction.isWinner) "Kamu menang · " + (auction.orderId?.let { "Pesanan #" + it } ?: "Menunggu pesanan")
                            else if (auction.isLeading) "Kamu penawar tertinggi"
                            else {
                                val myAmount = auction.myBid?.amount
                                if (myAmount != null) "Bid kamu: " + formatRupiah(myAmount) else "Belum ada bid"
                            }
                        }
                        auction.status == "sold" || auction.status == "ended" -> {
                            if (auction.isPaid()) "Pemenang sudah lunas" else "Menunggu pembayaran pemenang"
                        }
                        else -> auction.bidsCount.toString() + " bid · " + auction.countdownText(now)
                    },
                    color = MutedSlate,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (onCancel != null || onEdit != null || onRelist != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        onRelist?.let {
                            TextButton(
                                onClick = it,
                                enabled = !isRelisting,
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Lelang Lagi", color = IndigoPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        onEdit?.let {
                            TextButton(
                                onClick = it,
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) { Text("Perbaiki", color = IndigoPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        }
                        onCancel?.let {
                            TextButton(
                                onClick = it,
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) { Text("Batalkan", color = ErrorRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
    }
}