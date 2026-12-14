package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.Address
import com.example.trifhop.data.network.AddressRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Daftar alamat pengiriman: tambah, ubah, hapus, dan atur alamat utama.
 * Alamat utama otomatis dipakai saat checkout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    var addresses by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Address?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Address?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun notifyCheckout() {
        navController.previousBackStackEntry?.savedStateHandle?.set("address_changed", true)
    }

    LaunchedEffect(refreshTrigger) {
        isLoading = true
        errorMessage = null
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            errorMessage = "Silakan login terlebih dahulu."
            isLoading = false
            return@LaunchedEffect
        }
        runCatching { RetrofitClient.apiService.getAddresses("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    addresses = body.data
                } else {
                    errorMessage = body?.message?.takeIf { it.isNotBlank() } ?: "Gagal memuat alamat"
                }
            }
            .onFailure { errorMessage = it.localizedMessage ?: "Koneksi ke server gagal" }
        isLoading = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TrifhopTopBar(
                title = { Text("Alamat Pengiriman", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Charcoal) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; formError = null; showForm = true },
                containerColor = TrifhopBlue,
                contentColor = SurfaceWhite,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tambah Alamat", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = TrifhopBlue
                )

                errorMessage != null -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        errorMessage ?: "Gagal memuat alamat",
                        color = MutedSlate,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { refreshTrigger++ },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TrifhopBlue)
                    ) { Text("Coba Lagi", color = SurfaceWhite) }
                }

                addresses.isEmpty() -> Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(56.dp))
                    Text("Belum ada alamat", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 16.sp)
                    Text(
                        "Tambahkan alamat pengiriman supaya checkout lebih cepat.",
                        color = MutedSlate,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            "Alamat utama dipakai otomatis saat kamu membuat pesanan.",
                            color = MutedSlate,
                            fontSize = 12.sp
                        )
                    }

                    items(addresses) { address ->
                        AddressCard(
                            address = address,
                            onEdit = { editing = address; formError = null; showForm = true },
                            onSetDefault = {
                                val token = userPreferences.getToken() ?: return@AddressCard
                                scope.launch {
                                    val result = runCatching {
                                        RetrofitClient.apiService.setDefaultAddress("Bearer $token", address.id)
                                    }
                                    val response = result.getOrNull()
                                    if (response?.isSuccessful == true && response.body()?.success == true) {
                                        refreshTrigger++
                                        notifyCheckout()
                                        snackbarHostState.showSnackbar("Alamat utama berhasil diperbarui.")
                                    } else {
                                        snackbarHostState.showSnackbar(
                                            response?.body()?.message ?: "Gagal mengubah alamat utama."
                                        )
                                    }
                                }
                            },
                            onDelete = { deleteTarget = address }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        AddressFormDialog(
            initial = editing,
            serverError = formError,
            isSaving = isSaving,
            onClearServerError = { formError = null },
            onDismiss = { if (!isSaving) showForm = false },
            onSave = { request, addressId ->
                val token = userPreferences.getToken()
                if (token.isNullOrBlank()) {
                    formError = "Sesi login habis. Silakan masuk kembali."
                    return@AddressFormDialog
                }
                scope.launch {
                    isSaving = true
                    formError = null
                    val result = runCatching {
                        if (addressId == null) {
                            RetrofitClient.apiService.createAddress("Bearer $token", request)
                        } else {
                            RetrofitClient.apiService.updateAddress("Bearer $token", addressId, request)
                        }
                    }
                    val response = result.getOrNull()
                    if (response?.isSuccessful == true && response.body()?.success == true) {
                        isSaving = false
                        showForm = false
                        refreshTrigger++
                        notifyCheckout()
                        snackbarHostState.showSnackbar("Alamat berhasil disimpan.")
                    } else {
                        isSaving = false
                        formError = response?.body()?.message
                            ?: result.exceptionOrNull()?.localizedMessage
                            ?: "Gagal menyimpan alamat. Coba lagi."
                    }
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!isDeleting) deleteTarget = null },
            title = { Text("Hapus alamat?", fontWeight = FontWeight.Bold, color = Charcoal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Alamat ${target.label?.ifBlank { "ini" } ?: "ini"} untuk ${target.recipientName} akan dihapus permanen.",
                        color = MutedSlate,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        target.fullAddress.ifBlank { target.address },
                        color = Charcoal,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        val token = userPreferences.getToken()
                        if (token.isNullOrBlank()) {
                            deleteTarget = null
                            scope.launch { snackbarHostState.showSnackbar("Sesi login habis. Silakan masuk kembali.") }
                            return@TextButton
                        }
                        scope.launch {
                            isDeleting = true
                            val result = runCatching {
                                RetrofitClient.apiService.deleteAddress("Bearer $token", target.id)
                            }
                            val response = result.getOrNull()
                            isDeleting = false
                            if (response?.isSuccessful == true && response.body()?.success == true) {
                                deleteTarget = null
                                refreshTrigger++
                                notifyCheckout()
                                snackbarHostState.showSnackbar("Alamat berhasil dihapus.")
                            } else {
                                deleteTarget = null
                                snackbarHostState.showSnackbar(
                                    response?.body()?.message ?: "Gagal menghapus alamat. Coba lagi."
                                )
                            }
                        }
                    }
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ErrorRed
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Hapus", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }, enabled = !isDeleting) {
                    Text("Batal", color = MutedSlate)
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun AddressCard(
    address: Address,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(8.dp), color = TrifhopBlue.copy(alpha = 0.12f)) {
                    Text(
                        address.label?.takeIf { it.isNotBlank() } ?: "Rumah",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = TrifhopBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (address.isDefault) {
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreen.copy(alpha = 0.14f)) {
                        Text(
                            "Utama",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = SuccessGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(address.recipientName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Charcoal)
            Text(address.phone, fontSize = 12.sp, color = MutedSlate)
            Text(
                address.fullAddress.ifBlank { address.address },
                fontSize = 12.sp,
                color = Charcoal,
                lineHeight = 18.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onEdit) { Text("Ubah", fontSize = 12.sp, color = TrifhopBlue) }
                if (!address.isDefault) {
                    TextButton(onClick = onSetDefault) { Text("Jadikan utama", fontSize = 12.sp, color = TrifhopBlue) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Hapus", fontSize = 12.sp, color = ErrorRed) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddressFormDialog(
    initial: Address?,
    serverError: String?,
    isSaving: Boolean,
    onClearServerError: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (AddressRequest, Int?) -> Unit
) {
    var label by remember { mutableStateOf(initial?.label ?: "Rumah") }
    var recipientName by remember { mutableStateOf(initial?.recipientName ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var addressLine by remember { mutableStateOf(initial?.address ?: "") }
    var district by remember { mutableStateOf(initial?.district ?: "") }
    var city by remember { mutableStateOf(initial?.city ?: "") }
    var province by remember { mutableStateOf(initial?.province ?: "") }
    var postalCode by remember { mutableStateOf(initial?.postalCode ?: "") }
    var deliveryNote by remember { mutableStateOf(initial?.deliveryNote ?: "") }
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun clearErrors() {
        errorText = null
        onClearServerError()
    }

    val displayedError = errorText ?: serverError

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
        ) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    if (initial == null) "Tambah Alamat" else "Ubah Alamat",
                    color = Charcoal,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Pastikan nama penerima, nomor telepon, dan alamat sudah benar.",
                    color = MutedSlate,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; clearErrors() },
                    label = { Text("Label (Rumah/Kantor)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it; clearErrors() },
                    label = { Text("Nama penerima") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' }
                        clearErrors()
                    },
                    label = { Text("No. telepon") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it; clearErrors() },
                    label = { Text("Alamat lengkap") },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it; clearErrors() },
                    label = { Text("Kecamatan") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; clearErrors() },
                    label = { Text("Kota/Kabupaten") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it; clearErrors() },
                    label = { Text("Provinsi") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it.filter(Char::isDigit).take(5); clearErrors() },
                    label = { Text("Kode pos") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deliveryNote,
                    onValueChange = { deliveryNote = it.take(255); clearErrors() },
                    label = { Text("Catatan alamat / patokan (opsional)") },
                    placeholder = { Text("Contoh: pagar hijau, patokan masjid, atau link pin lokasi") },
                    minLines = 2,
                    maxLines = 3,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSaving) { isDefault = !isDefault }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isDefault, onCheckedChange = null, enabled = !isSaving)
                    Spacer(Modifier.width(8.dp))
                    Text("Jadikan alamat utama", fontSize = 13.sp, color = Charcoal)
                }
            }

            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                displayedError?.let {
                    Text(
                        it,
                        color = ErrorRed,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Button(
                    onClick = {
                        clearErrors()
                        if (recipientName.isBlank() || phone.isBlank() || addressLine.isBlank() ||
                            district.isBlank() || city.isBlank() || province.isBlank() || postalCode.isBlank()
                        ) {
                            errorText = "Nama penerima, telepon, alamat, kecamatan, kota, provinsi, dan kode pos wajib diisi."
                            return@Button
                        }
                        if (phone.count(Char::isDigit) < 8) {
                            errorText = "Nomor telepon minimal 8 digit."
                            return@Button
                        }
                        if (postalCode.length != 5) {
                            errorText = "Kode pos harus 5 digit angka."
                            return@Button
                        }
                        onSave(
                            AddressRequest(
                                label = label.ifBlank { "Rumah" },
                                recipientName = recipientName.trim(),
                                phone = phone.trim(),
                                address = addressLine.trim(),
                                district = district.trim(),
                                city = city.trim(),
                                province = province.trim(),
                                postalCode = postalCode.trim(),
                                deliveryNote = deliveryNote.trim().ifBlank { null },
                                isDefault = isDefault
                            ),
                            initial?.id
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrifhopBlue,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (isSaving) "Menyimpan..." else if (initial == null) "Simpan Alamat" else "Simpan Perubahan",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Batal", color = MutedSlate)
                }
            }
        }
    }
}
