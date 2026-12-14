package com.example.trifhop.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.util.ImageUploadUtils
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
    val context = LocalContext.current
    var resubmitTarget by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) {
        if (token != null) {
            viewModel.load(token)
        }
    }

    LaunchedEffect(state.submitMessage) {
        if (!state.submitMessage.isNullOrBlank()) {
            resubmitTarget = null
            viewModel.clearSubmitState()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        "Barang jualan saya",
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
                    if (!token.isNullOrBlank()) {
                        IconButton(onClick = { navController.navigate(Screen.SellerDashboard.route) }) {
                            Icon(Icons.Outlined.Dashboard, contentDescription = "Dasbor penjual", tint = Emerald)
                        }
                        IconButton(onClick = { navController.navigate(Screen.SellItem.route) }) {
                            Icon(Icons.Default.Add, contentDescription = "Jual barang", tint = Emerald)
                        }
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
            if (token.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Emerald,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Masuk diperlukan",
                        color = Charcoal,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Masuk untuk mengelola barang jualanmu.",
                        color = MutedSlate,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { navController.navigate(Screen.Login.route) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald)
                    ) { Text("Masuk") }
                }
            } else when {
                state.isLoading -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(TrifhopDimens.screenPadding),
                        verticalArrangement = Arrangement.spacedBy(TrifhopDimens.cardGap)
                    ) {
                        items(4) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) { ShimmerLoadingBox() }
                        }
                    }
                }

                state.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Gagal memuat barang",
                            color = Charcoal,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            state.error ?: "Periksa koneksi internetmu lalu coba lagi.",
                            color = MutedSlate,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.load(token) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald)
                        ) {
                            Text("Coba lagi")
                        }
                    }
                }

                state.products.isEmpty() -> {
                    TrifhopEmptyState(
                        icon = Icons.Outlined.Inventory2,
                        title = "Belum ada barang jualan",
                        subtitle = "Mulai jual barang thrift pertamamu. Produk akan tampil setelah disetujui admin.",
                        actionText = "Jual barang",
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
                                    .background(SuccessGreen.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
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
                                    "${state.products.size} produk terdaftar. Produk yang disetujui tampil di katalog.",
                                    color = SuccessGreen,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        items(state.products) { product ->
                            MyProductCard(
                                product = product,
                                onClick = {
                                    navController.navigate(Screen.ProductDetail.createRoute(product.id))
                                },
                                onResubmit = {
                                    viewModel.clearSubmitState()
                                    resubmitTarget = product
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    resubmitTarget?.let { product ->
        ResubmitProductDialog(
            product = product,
            isSubmitting = state.isSubmitting,
            serverError = state.submitError,
            onDismiss = {
                if (!state.isSubmitting) {
                    resubmitTarget = null
                    viewModel.clearSubmitState()
                }
            },
            onSubmit = { fields, newImage ->
                token?.let {
                    val part = newImage?.let { uri -> ImageUploadUtils.createImagePart(context, uri) }
                    viewModel.resubmit(it, product.id, fields, part)
                }
            }
        )
    }
}

@Composable
private fun MyProductCard(
    product: Product,
    onClick: () -> Unit,
    onResubmit: () -> Unit
) {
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
                            .background(ErrorRed.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            "Alasan ditolak: ${product.rejectionReason}",
                            color = ErrorRed,
                            fontSize = 11.sp
                        )
                    }
                    TextButton(
                        onClick = onResubmit,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Perbaiki & kirim ulang",
                            color = Emerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (product.saleStatus != "not_sold") {
                    Spacer(Modifier.height(8.dp))
                    val (saleBg, saleFg) = when (product.saleStatus) {
                        "finished" -> if (product.isCredited) Pair(SuccessGreen.copy(alpha = 0.14f), SuccessGreen)
                                      else Pair(WarningOrange.copy(alpha = 0.15f), WarningOrange)
                        "shipped" -> Pair(InfoBlue.copy(alpha = 0.14f), InfoBlue)
                        "packed" -> Pair(WarningOrange.copy(alpha = 0.15f), WarningOrange)
                        else -> Pair(IndigoPrimary.copy(alpha = 0.14f), IndigoPrimary)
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

@Composable
private fun ResubmitProductDialog(
    product: Product,
    isSubmitting: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSubmit: (Map<String, String>, Uri?) -> Unit
) {
    var newImage by remember(product.id) { mutableStateOf<Uri?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) newImage = uri
    }
    var name by remember(product.id) { mutableStateOf(product.name) }
    var price by remember(product.id) { mutableStateOf(product.price.toLong().toString()) }
    var description by remember(product.id) { mutableStateOf(product.description) }
    var stock by remember(product.id) { mutableStateOf(product.stock.toString()) }
    var weight by remember(product.id) { mutableStateOf(product.weight.toString()) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Perbaiki produk", fontWeight = FontWeight.Bold, color = Charcoal) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Alasan admin: " + (product.rejectionReason ?: "Tidak disebutkan"),
                    color = ErrorRed,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(255); localError = null },
                    label = { Text("Nama produk") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Foto utama (opsional, pilih jika ingin mengganti)", color = MutedSlate, fontSize = 11.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = newImage ?: product.getFullImageUrl(ApiConfig.BASE_URL),
                        contentDescription = "Foto produk",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(InputFill),
                        contentScale = ContentScale.Crop
                    )
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        enabled = !isSubmitting
                    ) {
                        Text(if (newImage == null) "Pilih foto baru" else "Ganti pilihan", fontSize = 12.sp)
                    }
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter(Char::isDigit).take(9); localError = null },
                    label = { Text("Harga (Rp)") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(5000); localError = null },
                    label = { Text("Deskripsi jujur") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter(Char::isDigit).take(3); localError = null },
                        label = { Text("Stok") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.filter(Char::isDigit).take(5); localError = null },
                        label = { Text("Berat (gr)") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                (localError ?: serverError)?.let {
                    Text(it, color = ErrorRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = {
                    val parsedPrice = price.toLongOrNull()
                    val parsedStock = stock.toIntOrNull()
                    val parsedWeight = weight.toIntOrNull()
                    localError = when {
                        name.trim().length < 3 -> "Nama produk minimal 3 karakter."
                        parsedPrice == null || parsedPrice < 1000 -> "Harga minimal Rp 1.000."
                        description.trim().length < 20 -> "Deskripsi minimal 20 karakter."
                        parsedStock == null || parsedStock < 1 -> "Stok minimal 1."
                        parsedWeight == null || parsedWeight < 100 -> "Berat minimal 100 gram."
                        else -> null
                    }
                    if (localError == null) {
                        onSubmit(
                            mapOf(
                                "name" to name.trim(),
                                "category_id" to product.categoryId.toString(),
                                "price" to parsedPrice.toString(),
                                "condition" to product.condition,
                                "description" to description.trim(),
                                "size" to product.size,
                                "brand" to (product.brand ?: ""),
                                "color" to (product.color ?: ""),
                                "stock" to parsedStock.toString(),
                                "weight" to parsedWeight.toString()
                            ),
                            newImage
                        )
                    }
                }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (isSubmitting) "Mengirim..." else "Kirim ulang", color = Emerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal", color = MutedSlate)
            }
        },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(20.dp)
    )
}
