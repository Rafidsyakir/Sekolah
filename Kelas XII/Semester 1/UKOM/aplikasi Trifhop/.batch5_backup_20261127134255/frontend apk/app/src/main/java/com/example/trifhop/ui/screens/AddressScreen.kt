package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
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

    val scope = rememberCoroutineScope()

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
        topBar = {
            TopAppBar(
                title = { Text("Alamat Pengiriman", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Charcoal) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Charcoal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showForm = true },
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
                            onEdit = { editing = address; showForm = true },
                            onSetDefault = {
                                val token = userPreferences.getToken() ?: return@AddressCard
                                scope.launch {
                                    runCatching { RetrofitClient.apiService.setDefaultAddress("Bearer $token", address.id) }
                                    refreshTrigger++
                                    notifyCheckout()
                                }
                            },
                            onDelete = {
                                val token = userPreferences.getToken() ?: return@AddressCard
                                scope.launch {
                                    runCatching { RetrofitClient.apiService.deleteAddress("Bearer $token", address.id) }
                                    refreshTrigger++
                                    notifyCheckout()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        AddressFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { request, addressId ->
                val token = userPreferences.getToken()
                if (token.isNullOrBlank()) {
                    showForm = false
                    return@AddressFormDialog
                }
                scope.launch {
                    val result = runCatching {
                        if (addressId == null) {
                            RetrofitClient.apiService.createAddress("Bearer $token", request)
                        } else {
                            RetrofitClient.apiService.updateAddress("Bearer $token", addressId, request)
                        }
                    }
                    val response = result.getOrNull()
                    if (response != null && response.isSuccessful && response.body()?.success == true) {
                        showForm = false
                        refreshTrigger++
                        notifyCheckout()
                    }
                }
            }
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
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFDCFCE7)) {
                        Text(
                            "Utama",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            color = Color(0xFF166534),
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
                    TextButton(onClick = onSetDefault) { Text("Jadikan Utama", fontSize = 12.sp, color = TrifhopBlue) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Hapus", fontSize = 12.sp, color = ErrorRed) }
            }
        }
    }
}

@Composable
private fun AddressFormDialog(
    initial: Address?,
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
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Alamat" else "Ubah Alamat", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Rumah/Kantor)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipientName, onValueChange = { recipientName = it }, label = { Text("Nama penerima") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' } },
                    label = { Text("No. telepon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = addressLine, onValueChange = { addressLine = it }, label = { Text("Alamat lengkap") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("Kecamatan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Kota/Kabupaten") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = province, onValueChange = { province = it }, label = { Text("Provinsi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it.filter(Char::isDigit).take(5) },
                    label = { Text("Kode pos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Jadikan alamat utama", fontSize = 13.sp, color = Charcoal)
                }
                errorText?.let { Text(it, color = ErrorRed, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (recipientName.isBlank() || phone.isBlank() || addressLine.isBlank()) {
                        errorText = "Nama penerima, no. telepon, dan alamat wajib diisi."
                        return@TextButton
                    }
                    if (phone.length < 8) {
                        errorText = "Nomor telepon minimal 8 digit."
                        return@TextButton
                    }
                    onSave(
                        AddressRequest(
                            label = label.ifBlank { "Rumah" },
                            recipientName = recipientName.trim(),
                            phone = phone.trim(),
                            address = addressLine.trim(),
                            district = district.trim().ifBlank { null },
                            city = city.trim().ifBlank { null },
                            province = province.trim().ifBlank { null },
                            postalCode = postalCode.trim().ifBlank { null },
                            isDefault = isDefault
                        ),
                        initial?.id
                    )
                }
            ) { Text("Simpan", color = TrifhopBlue, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = MutedSlate) }
        }
    )
}
