package com.example.trifhop.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.trifhop.data.util.ImageUploadUtils
import com.example.trifhop.data.model.ProductCondition
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.MainViewModel
import com.example.trifhop.viewmodel.SellItemViewModel
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellItemScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val context = LocalContext.current
    val sellViewModel: SellItemViewModel = viewModel()
    val mainViewModel: MainViewModel = viewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val uiState by sellViewModel.state.collectAsState()
    val categories by mainViewModel.categories.collectAsState()

    var name by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var size by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf("") }
    var variantsInput by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var stockInput by rememberSaveable { mutableStateOf("1") }
    var weightInput by rememberSaveable { mutableStateOf("") }
    var selectedCondition by rememberSaveable { mutableStateOf(ProductCondition.LIKE_NEW) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedMainImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAdditionalImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val formGuide = remember(selectedCategory) { productFormGuide(selectedCategory) }
    val priceFormatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }
    val hasDraft = name.isNotBlank() || price.isNotBlank() || size.isNotBlank() ||
        brand.isNotBlank() || color.isNotBlank() || variantsInput.isNotBlank() ||
        description.isNotBlank() || stockInput != "1" || weightInput.isNotBlank() ||
        selectedCategoryId != null ||
        selectedMainImageUri != null || selectedAdditionalImageUris.isNotEmpty()

    BackHandler(enabled = hasDraft) { showDiscardDialog = true }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            // Foto utama hanya diganti lewat tombol "Ganti Foto Utama".
            // Picker ini khusus menambah galeri, jadi jangan menimpa foto utama.
            selectedAdditionalImageUris =
                (selectedAdditionalImageUris + uris).distinct().take(4)
            localError = null
        }
    }

    // Fallback single image picker for main image only
    val mainImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedMainImageUri = uri
            localError = null
        }
    }

    LaunchedEffect(uiState.error) {
        val message = uiState.error
        if (message != null) {
            localError = if (message.startsWith("HTTP ") || message.contains("Exception")) {
                "Produk gagal dikirim. Periksa koneksi lalu coba lagi."
            } else {
                message
            }
        }
    }

    if (uiState.submittedProduct != null) {
        AlertDialog(
            onDismissRequest = { },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Emerald,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text("Produk terkirim", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Terima kasih! Produkmu sedang menunggu moderasi admin. " +
                        "Setelah disetujui, produk akan otomatis tampil di katalog.",
                    color = MutedSlate,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sellViewModel.reset()
                        navController.navigate(Screen.MyProducts.route)
                    }
                ) {
                    Text("Lihat produk saya", color = Emerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sellViewModel.reset()
                        navController.popBackStack()
                    }
                ) {
                    Text("Tutup", color = MutedSlate)
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Buang perubahan?") },
            text = { Text("Isian dan foto yang sudah kamu pilih akan hilang.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        navController.popBackStack()
                    }
                ) { Text("Buang", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Lanjut mengisi", color = MutedSlate)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        "Jual Barang",
                        fontWeight = FontWeight.Bold,
                        color = Charcoal,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (hasDraft) showDiscardDialog = true
                            else navController.popBackStack()
                        }
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = TrifhopDimens.screenPadding)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Foto barang",
                color = Charcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))

            // Main Image Picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(TrifhopDimens.cardRadius))
                    .background(InputFill)
                    .border(1.dp, CardBorder, RoundedCornerShape(TrifhopDimens.cardRadius))
                    .clickable { mainImagePicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedMainImageUri != null) {
                    AsyncImage(
                        model = selectedMainImageUri,
                        contentDescription = "Foto produk utama",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = OnDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Ganti foto utama", color = OnDark, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = Emerald,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Tambah foto utama",
                            color = Charcoal,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "JPG/PNG, maksimal 5 MB",
                            color = MutedSlate,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Additional Images Preview
            if (selectedAdditionalImageUris.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Foto tambahan (${selectedAdditionalImageUris.size}/4)",
                    color = Charcoal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectedAdditionalImageUris) { uri ->
                            val index = selectedAdditionalImageUris.indexOf(uri)
                            Box(
                            modifier = Modifier
                                .width(100.dp)
                                .height(100.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(InputFill)
                                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Foto tambahan ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            // Delete button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.6f),
                                    onClick = { selectedAdditionalImageUris = selectedAdditionalImageUris.filterIndexed { i, _ -> i != index } }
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

            // Add More Images Button
            if (selectedAdditionalImageUris.size < 4) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Emerald.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = InputFill)
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Emerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Tambah foto tambahan (+${4 - selectedAdditionalImageUris.size})",
                        color = Emerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            TrifhopTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nama barang",
                placeholder = "Contoh: Kamera mirrorless, jaket denim, atau sepatu lari",
                leadingIcon = Icons.Outlined.ShoppingBag
            )

            Spacer(Modifier.height(12.dp))

            TrifhopTextField(
                value = price,
                onValueChange = { input -> price = input.filter { it.isDigit() } },
                label = "Harga (Rp)",
                placeholder = "Contoh: 150000",
                leadingIcon = Icons.Outlined.AccountBalanceWallet,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = price.toLongOrNull()?.let { amount ->
                    "Terbaca: Rp " + priceFormatter.format(amount)
                }
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "Kondisi barang",
                color = Charcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductCondition.values().forEach { condition ->
                    TrifhopPill(
                        text = condition.displayName,
                        selected = selectedCondition == condition,
                        onClick = { selectedCondition = condition }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Kategori",
                color = Charcoal,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(InputFill, RoundedCornerShape(TrifhopDimens.inputRadius))
                        .clickable { categoryExpanded = true }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedCategory?.name ?: "Pilih kategori",
                        color = if (selectedCategory == null) MutedSlate else Charcoal,
                        fontSize = 14.sp
                    )
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MutedSlate)
                }

                DropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false },
                    modifier = Modifier.background(SurfaceWhite)
                ) {
                    if (categories.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Memuat kategori...", color = MutedSlate) },
                            onClick = { categoryExpanded = false }
                        )
                    } else {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        category.name,
                                        color = Charcoal,
                                        fontWeight = if (category.id == selectedCategoryId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedCategoryId = category.id
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            FlexibleSizeField(
                value = size,
                onValueChange = { size = it.take(50) },
                guide = formGuide
            )

            Spacer(Modifier.height(12.dp))

            TrifhopTextField(
                value = brand,
                onValueChange = { brand = it.take(100) },
                label = formGuide.brandLabel,
                placeholder = formGuide.brandPlaceholder
            )

            Spacer(Modifier.height(12.dp))

            TrifhopTextField(
                value = color,
                onValueChange = { color = it.take(50) },
                label = "Warna (opsional)",
                placeholder = "Contoh: Hitam, Biru, atau warna lain",
                leadingIcon = Icons.Outlined.Palette
            )

            Spacer(Modifier.height(12.dp))

            TrifhopTextField(
                value = variantsInput,
                onValueChange = { variantsInput = it.take(1000) },
                label = formGuide.variantLabel,
                placeholder = formGuide.variantPlaceholder,
                supportingText = formGuide.variantHint
            )

            Spacer(Modifier.height(12.dp))

            TrifhopTextField(
                value = description,
                onValueChange = { description = it.take(5000) },
                label = "Deskripsi jujur",
                placeholder = "Ceritakan kondisi, minus, bekas pemakaian, dan detail barang...",
                supportingText = "Minimal 20 karakter. Sebutkan minus agar pembeli tidak kecewa.",
                singleLine = false,
                minLines = 4
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    TrifhopTextField(
                        value = stockInput,
                        onValueChange = { stockInput = it.filter(Char::isDigit).take(3) },
                        label = "Stok",
                        placeholder = "1",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TrifhopTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it.filter(Char::isDigit).take(5) },
                        label = "Berat (gram)",
                        placeholder = "500",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }

            if (localError != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ErrorRed.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        localError ?: "",
                        color = ErrorRed,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            TrifhopPrimaryButton(
                text = "Kirim untuk moderasi",
                loading = uiState.isSubmitting,
                onClick = {
                    localError = null
                    val token = userPreferences.getToken()
                    val mainImageUri = selectedMainImageUri
                    val additionalImageUris = selectedAdditionalImageUris
                    val parsedPrice = price.toLongOrNull()
                    val parsedStock = stockInput.toIntOrNull()
                    val parsedWeight = weightInput.toIntOrNull()

                    when {
                        token == null -> {
                            localError = "Sesi masukmu sudah habis. Silakan masuk lagi."
                        }
                        name.isBlank() -> {
                            localError = "Nama barang wajib diisi."
                        }
                        selectedCategoryId == null -> {
                            localError = "Pilih kategori barang."
                        }
                        parsedPrice == null || parsedPrice < 1000 -> {
                            localError = "Harga minimal Rp 1.000."
                        }
                        description.trim().length < 20 -> {
                            localError = "Deskripsi minimal 20 karakter dan wajib menjelaskan kondisi barang."
                        }
                        parsedStock == null || parsedStock < 1 -> {
                            localError = "Stok minimal 1."
                        }
                        parsedWeight == null || parsedWeight < 100 -> {
                            localError = "Berat minimal 100 gram."
                        }
                        mainImageUri == null -> {
                            localError = "Pilih foto produk utama terlebih dahulu."
                        }
                        else -> {
                            val mainImagePart = ImageUploadUtils.createImagePart(context, mainImageUri)
                            if (mainImagePart == null) {
                                localError = "Foto utama gagal dibaca. Coba pilih foto lain."
                            } else {
                                // Prepare additional images parts
                                val additionalImageParts = additionalImageUris.mapNotNull { ImageUploadUtils.createImagePart(context, it, "additional_images[]") }
                                
                                val fields = mapOf(
                                    "name" to name.trim().toPart(),
                                    "category_id" to selectedCategoryId.toString().toPart(),
                                    "price" to parsedPrice.toString().toPart(),
                                    "condition" to selectedCondition.name.lowercase().toPart(),
                                    "description" to description.trim().toPart(),
                                    "size" to size.trim().toPart(),
                                    "brand" to brand.trim().toPart(),
                                    "color" to color.trim().toPart(),
                                    "stock" to parsedStock.toString().toPart(),
                                    "weight" to parsedWeight.toString().toPart(),
                                    "variants" to variantsInput.trim().toPart()
                                )
                                
                                sellViewModel.submitWithImages(token, mainImagePart, additionalImageParts, fields)
                            }
                        }
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            Text(
                "Produk akan ditinjau admin sebelum tampil di katalog. " +
                    "Kamu akan melihat statusnya di menu Barang jualan saya.",
                color = MutedSlate,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

private fun String.toPart(): RequestBody = toRequestBody("text/plain".toMediaTypeOrNull())


