package com.example.trifhop.ui.screens

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.ProductCondition
import com.example.trifhop.data.network.ApiConfig
import com.example.trifhop.data.util.ImageUploadUtils
import com.example.trifhop.ui.components.FlexibleSizeField
import com.example.trifhop.ui.components.TrifhopDimens
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTextField
import com.example.trifhop.ui.components.productFormGuide
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.AuctionViewModel
import com.example.trifhop.viewmodel.CreateAuctionViewModel
import com.example.trifhop.viewmodel.MainViewModel
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAuctionScreen(
    navController: NavController,
    userPreferences: UserPreferences,
    editAuctionId: Int? = null
) {
    val context = LocalContext.current
    val viewModel: CreateAuctionViewModel = viewModel()
    val mainViewModel: MainViewModel = viewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val auctionViewModel: AuctionViewModel = viewModel()
    val categories by mainViewModel.categories.collectAsState()
    val state by viewModel.state.collectAsState()
    val editState by auctionViewModel.detailState.collectAsState()
    val isEditing = editAuctionId != null

    var name by rememberSaveable { mutableStateOf("") }
    var startPrice by rememberSaveable { mutableStateOf("") }
    var increment by rememberSaveable { mutableStateOf("10000") }
    var buyoutPrice by rememberSaveable { mutableStateOf("") }
    var durationDays by rememberSaveable { mutableIntStateOf(3) }
    var condition by rememberSaveable { mutableStateOf(ProductCondition.GOOD) }
    var size by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var mainImageUri by remember { mutableStateOf<Uri?>(null) }
    var additionalUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var existingImageUrl by remember { mutableStateOf<String?>(null) }
    var existingAdditionalUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val formGuide = remember(selectedCategory) { productFormGuide(selectedCategory) }
    var localError by remember { mutableStateOf<String?>(null) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }

    val mainPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            mainImageUri = uri
            localError = null
        }
    }
    val additionalPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        additionalUris = (additionalUris + uris).distinct().take(4)
    }

    LaunchedEffect(state.error) {
        state.error?.let { localError = it }
    }

    LaunchedEffect(editAuctionId) {
        if (editAuctionId != null) {
            auctionViewModel.loadDetail(editAuctionId, userPreferences.getToken())
        }
    }

    LaunchedEffect(editState.error) {
        if (isEditing) {
            editState.error?.let { localError = it }
        }
    }

    LaunchedEffect(editState.auction?.id, prefilled) {
        val loaded = editState.auction
        if (isEditing && !prefilled && loaded != null && loaded.id == editAuctionId) {
            val product = loaded.product
            name = product?.name.orEmpty()
            startPrice = loaded.startPrice.toString()
            increment = loaded.minIncrement.toString()
            buyoutPrice = loaded.buyoutPrice?.toString().orEmpty()
            durationDays = loaded.durationDays.takeIf { it in listOf(1, 3, 5, 7) } ?: 3
            condition = productConditionFromApi(product?.condition)
            size = product?.size.orEmpty()
            brand = product?.brand.orEmpty()
            color = product?.color.orEmpty()
            description = product?.description.orEmpty()
            selectedCategoryId = product?.categoryId
            val baseUrl = ApiConfig.getBaseUrl()
            existingImageUrl = product?.imageUrl
                ?.takeIf { it.isNotBlank() }
                ?.let { product.getFullImageUrl(baseUrl) }
            existingAdditionalUrls = product?.getAllImageUrls(baseUrl).orEmpty().drop(1)
            prefilled = true
        }
    }

    if (state.createdAuction != null) {
        AlertDialog(
            onDismissRequest = { },
            icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(42.dp)) },
            title = { Text(if (isEditing) "Perbaikan terkirim" else "Lelang terkirim", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isEditing) {
                        "Perbaikan lelangmu sudah dikirim dan menunggu review admin. Kamu akan mendapat notifikasi setelah disetujui."
                    } else {
                        "Lelangmu sudah dikirim dan menunggu review admin. Setelah disetujui, lelang otomatis tayang sesuai durasi yang kamu pilih."
                    },
                    color = MutedSlate,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reset()
                    navController.navigate(Screen.MyAuctions.route) {
                        popUpTo(Screen.AuctionList.route) { inclusive = true }
                    }
                }) { Text("Lihat Lelang Saya", fontWeight = FontWeight.Bold) }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = { Text(if (isEditing) "Perbaiki Lelang" else "Jual via Lelang", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IndigoPrimary.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.18f))
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = IndigoPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Mulai dari harga kecil, biarkan pembeli menentukan harga akhir. Lelang hanya untuk 1 barang.",
                            color = Charcoal,
                            fontSize = 11.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            if (isEditing && !editState.auction?.rejectionReason.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f))
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Alasan ditolak", color = ErrorRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                editState.auction?.rejectionReason.orEmpty(),
                                color = Charcoal,
                                fontSize = 11.sp,
                                lineHeight = 17.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Perbaiki bagian yang diminta, lalu kirim ulang untuk review.", color = MutedSlate, fontSize = 10.sp)
                        }
                    }
                }
            }

            item {
                SectionLabel(if (isEditing) "Foto barang (opsional diganti)" else "Foto barang")
                Spacer(Modifier.height(8.dp))
                val displayedImage: Any? = mainImageUri ?: existingImageUrl
                Surface(
                    modifier = Modifier.fillMaxWidth().height(190.dp).clickable { mainPicker.launch("image/*") },
                    shape = RoundedCornerShape(18.dp),
                    color = InputFill,
                    border = BorderStroke(1.dp, if (displayedImage == null) CardBorder else IndigoPrimary.copy(alpha = 0.35f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (displayedImage != null) {
                            AsyncImage(
                                model = displayedImage,
                                contentDescription = "Foto utama",
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Ganti foto", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Unggah foto utama", color = Charcoal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("JPG/PNG, maksimal 5 MB", color = MutedSlate, fontSize = 10.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(existingAdditionalUrls) { url ->
                        Box(Modifier.size(64.dp)) {
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    items(additionalUris) { uri ->
                        Box(Modifier.size(64.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = { additionalUris = additionalUris - uri },
                                modifier = Modifier.align(Alignment.TopEnd).size(22.dp).background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(50))
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Hapus", tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                    if (additionalUris.size + existingAdditionalUrls.size < 4) {
                        item {
                            Surface(
                                modifier = Modifier.size(64.dp).clickable { additionalPicker.launch("image/*") },
                                shape = RoundedCornerShape(10.dp),
                                color = InputFill,
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Add, contentDescription = "Tambah foto", tint = MutedSlate, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                TrifhopTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nama barang",
                    placeholder = "Contoh: Kamera mirrorless, jaket denim, atau sepatu lari",
                    leadingIcon = Icons.Outlined.Image
                )
            }

            item {
                SectionLabel("Kategori")
                Spacer(Modifier.height(6.dp))
                Box {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { categoryExpanded = true },
                        shape = RoundedCornerShape(TrifhopDimens.inputRadius),
                        color = InputFill,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                selectedCategory?.name ?: "Pilih kategori",
                                color = if (selectedCategory == null) MutedSlate else Charcoal,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = MutedSlate)
                        }
                    }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name) },
                                onClick = {
                                    selectedCategoryId = category.id
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        TrifhopTextField(
                            value = startPrice,
                            onValueChange = { startPrice = it.filter { c -> c.isDigit() }.take(10) },
                            label = "Harga awal",
                            placeholder = "100000",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        TrifhopTextField(
                            value = increment,
                            onValueChange = { increment = it.filter { c -> c.isDigit() }.take(9) },
                            label = "Kelipatan bid",
                            placeholder = "10000",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
                if (startPrice.isNotBlank()) {
                    Text(
                        "Harga awal: Rp " + formatter.format(startPrice.toLongOrNull() ?: 0),
                        color = MutedSlate,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            item {
                TrifhopTextField(
                    value = buyoutPrice,
                    onValueChange = { buyoutPrice = it.filter { c -> c.isDigit() }.take(10) },
                    label = "Harga beli langsung (opsional)",
                    placeholder = "Contoh: 500000",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = "Pembeli bisa langsung menang tanpa menunggu lelang selesai."
                )
            }

            item {
                SectionLabel("Durasi lelang")
                Spacer(Modifier.height(7.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5, 7).forEach { days ->
                        val selected = durationDays == days
                        Surface(
                            modifier = Modifier.clickable { durationDays = days },
                            shape = RoundedCornerShape(50),
                            color = if (selected) IndigoPrimary else SurfaceWhite,
                            border = BorderStroke(1.dp, if (selected) IndigoPrimary else CardBorder)
                        ) {
                            Text(
                                days.toString() + " hari",
                                color = if (selected) Color.White else MutedSlate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            item {
                SectionLabel("Kondisi barang")
                Spacer(Modifier.height(7.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProductCondition.entries.forEach { item ->
                        val selected = condition == item
                        Surface(
                            modifier = Modifier.clickable { condition = item },
                            shape = RoundedCornerShape(50),
                            color = if (selected) IndigoPrimary else SurfaceWhite,
                            border = BorderStroke(1.dp, if (selected) IndigoPrimary else CardBorder)
                        ) {
                            Text(
                                item.displayName,
                                color = if (selected) Color.White else MutedSlate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            item {
                FlexibleSizeField(
                    value = size,
                    onValueChange = { size = it.take(50) },
                    guide = formGuide
                )
            }

            item {
                Column {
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
                        placeholder = "Contoh: Hitam, Biru, atau warna lain"
                    )
                }
            }

            item {
                TrifhopTextField(
                    value = description,
                    onValueChange = { description = it.take(1500) },
                    label = "Deskripsi barang",
                    placeholder = "Ceritakan kondisi, minus, dan keunikan barang...",
                    singleLine = false,
                    minLines = 4
                )
            }

            if (localError != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f))
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(localError ?: "", color = ErrorRed, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }

            item {
                TrifhopPrimaryButton(
                    text = if (isEditing) "Kirim Ulang untuk Review" else "Kirim Lelang untuk Review",
                    loading = state.isSubmitting || (isEditing && editState.isLoading && !prefilled),
                    containerColor = IndigoPrimary,
                    onClick = {
                        localError = null
                        val token = userPreferences.getToken()
                        val editingId = editAuctionId
                        val parsedStart = startPrice.toLongOrNull()
                        val parsedIncrement = increment.toLongOrNull()
                        val parsedBuyout = buyoutPrice.takeIf { it.isNotBlank() }?.toLongOrNull()
                        when {
                            token.isNullOrBlank() -> localError = "Sesi masukmu sudah habis. Silakan login ulang."
                            editingId != null && !prefilled -> localError = "Data lelang belum selesai dimuat. Coba lagi sebentar."
                            name.isBlank() -> localError = "Nama barang wajib diisi."
                            selectedCategoryId == null -> localError = "Pilih kategori barang."
                            !isEditing && mainImageUri == null -> localError = "Pilih foto utama barang."
                            parsedStart == null || parsedStart < 1000 -> localError = "Harga awal minimal Rp 1.000."
                            parsedIncrement == null || parsedIncrement < 1000 -> localError = "Kelipatan bid minimal Rp 1.000."
                            parsedBuyout != null && parsedBuyout <= parsedStart -> localError = "Harga beli langsung harus lebih tinggi dari harga awal."
                            description.isBlank() -> localError = "Tambahkan deskripsi singkat barang."
                            else -> {
                                val mainPart = mainImageUri?.let { ImageUploadUtils.createImagePart(context, it) }
                                if (mainImageUri != null && mainPart == null) {
                                    localError = "Foto gagal dibaca. Coba pilih foto lain."
                                } else {
                                    val additionalParts = additionalUris.mapNotNull { ImageUploadUtils.createImagePart(context, it, "additional_images[]") }
                                    val fields = mapOf(
                                        "name" to name.trim().toPart(),
                                        "category_id" to selectedCategoryId.toString().toPart(),
                                        "start_price" to parsedStart.toString().toPart(),
                                        "min_increment" to parsedIncrement.toString().toPart(),
                                        "buyout_price" to (parsedBuyout?.toString() ?: "").toPart(),
                                        "duration_days" to durationDays.toString().toPart(),
                                        "condition" to condition.name.lowercase().replace("_", "-").toPart(),
                                        "size" to size.trim().toPart(),
                                        "brand" to brand.trim().toPart(),
                                        "color" to color.trim().toPart(),
                                        "description" to description.trim().toPart()
                                    )
                                    if (editingId != null) {
                                        viewModel.update(token, editingId, mainPart, additionalParts, fields)
                                    } else if (mainPart != null) {
                                        viewModel.submit(token, mainPart, additionalParts, fields)
                                    }
                                }
                            }
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (isEditing) {
                        "Perubahan akan ditinjau ulang admin sebelum lelang tayang. Foto lama tetap dipakai jika kamu tidak memilih foto baru."
                    } else {
                        "Lelang akan ditinjau admin sebelum tayang. Setelah disetujui, kamu tidak bisa mengubah atau membatalkannya jika sudah ada bid."
                    },
                    color = MutedSlate,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Charcoal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

private fun String.toPart(): RequestBody = toRequestBody("text/plain".toMediaTypeOrNull())

private fun productConditionFromApi(value: String?): ProductCondition = when (value?.lowercase(Locale.US)) {
    "new" -> ProductCondition.NEW
    "like-new", "like_new", "like new" -> ProductCondition.LIKE_NEW
    "worn" -> ProductCondition.WORN
    "used" -> ProductCondition.USED
    else -> ProductCondition.GOOD
}