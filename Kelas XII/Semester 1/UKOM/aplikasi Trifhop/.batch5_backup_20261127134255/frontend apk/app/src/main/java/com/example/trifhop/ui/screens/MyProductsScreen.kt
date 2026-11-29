package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MyProductsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProductsScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val viewModel: MyProductsViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val token = userPreferences.getToken()

    LaunchedEffect(Unit) {
        if (token != null) {
            viewModel.load(token)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Barang Jualan Saya",
                        fontWeight = FontWeight.Bold,
                        color = Charcoal,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
actions = {
                        IconButton(onClick = { navController.navigate(Screen.SellerDashboard.route) }) {
                            Icon(Icons.Outlined.Dashboard, contentDescription = "Dashboard Penjual", tint = Emerald)
                        }
                        IconButton(onClick = { navController.navigate(Screen.SellItem.route) }) {
                            Icon(Icons.Default.Add, contentDescription = "Jual barang", tint = Emerald)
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
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Emerald
                    )
                }

                state.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            state.error ?: "Gagal memuat produk",
                            color = MutedSlate,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { token?.let { viewModel.load(it) } },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald)
                        ) {
                            Text("Coba Lagi")
                        }
                    }
                }

                state.products.isEmpty() -> {
                    TrifhopEmptyState(
                        icon = Icons.Outlined.Inventory2,
                        title = "Belum ada barang jualan",
                        subtitle = "Mulai jual barang thrift pertamamu. Produk akan tampil setelah disetujui admin.",
                        actionText = "Jual Barang",
                        onAction = { navController.navigate(Screen.SellItem.route) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = TrifhopDimens.screenPadding,
                            end = TrifhopDimens.screenPadding,
                            top = 8.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFECFDF5), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = Emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "${state.products.size} produk terdaftar. Produk berstatus Disetujui tampil di katalog.",
                                    color = Color(0xFF047857),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        items(state.products) { product ->
                            MyProductCard(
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
    }
}

@Composable
private fun MyProductCard(product: Product, onClick: () -> Unit) {
    TrifhopCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = product.getFullImageUrl(ApiConfig.BASE_URL),
                contentDescription = product.name,
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(InputFill),
                contentScale = ContentScale.Crop
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        product.name,
                        color = Charcoal,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    ModerationStatusChip(product.reviewStatus)
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    product.getFormattedPrice(),
                    color = Emerald,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = listOfNotNull(
                        product.category?.name,
                        formatCondition(product.condition),
                        "Stok ${product.stock}"
                    ).joinToString(" · "),
                    color = MutedSlate,
                    fontSize = 11.sp
                )

                if (product.isRejected() && !product.rejectionReason.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFEF2F2), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            "Alasan ditolak: ${product.rejectionReason}",
                            color = ErrorRed,
                            fontSize = 11.sp
                        )
                    }
                }

                if (product.saleStatus != "not_sold") {
                    Spacer(Modifier.height(8.dp))
                    val (saleBg, saleFg) = when (product.saleStatus) {
                        "finished" -> if (product.isCredited) Pair(Color(0xFFECFDF5), Color(0xFF047857))
                                      else Pair(Color(0xFFFFFBEB), Color(0xFFB45309))
                        "shipped" -> Pair(Color(0xFFEFF6FF), Color(0xFF1D4ED8))
                        "packed" -> Pair(Color(0xFFFFF7ED), Color(0xFFC2410C))
                        else -> Pair(Color(0xFFE0E7FF), Color(0xFF3730A3))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(saleBg, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            product.saleMessage,
                            color = saleFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.soldCount > 0) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Terjual ${product.soldCount} item",
                                color = saleFg,
                                fontSize = 10.sp
                            )
                        }
                        if (product.isCredited && product.creditedAmount > 0) {
                            Spacer(Modifier.height(2.dp))
                            val rupiah = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(product.creditedAmount.toLong())
                            Text(
                                "Saldo masuk: Rp $rupiah",
                                color = saleFg,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(InputFill, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            "Belum ada pembelian",
                            color = MutedSlate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
