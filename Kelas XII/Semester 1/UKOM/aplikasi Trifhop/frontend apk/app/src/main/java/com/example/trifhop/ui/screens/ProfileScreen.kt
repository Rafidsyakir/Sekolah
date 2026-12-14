package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.trifhop.data.local.SharedPrefsManager
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.repository.OrderRepository
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    userPreferences: UserPreferences,
    orderRepository: OrderRepository
) {
    val context = LocalContext.current
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }
    val viewModel: ProfileViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val token = userPreferences.getToken()
    val cachedUser = remember { userPreferences.getUser() }

    var orderCount by remember { mutableStateOf(0) }
    var showFaq by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (token != null) {
            viewModel.load(token)
            orderRepository.getUserOrders(token).onSuccess { orderCount = it.size }
        }
    }

    LaunchedEffect(state.error) {
        if (state.error != null && state.user != null) {
            snackbarHostState.showSnackbar(state.error ?: "Terjadi kesalahan")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TrifhopTopBar(
                title = {
                    Column {
                        StudioEyebrow("Akun", color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Profil",
                            fontWeight = FontWeight.ExtraBold,
                            color = Charcoal,
                            fontSize = 19.sp,
                            letterSpacing = (-0.2).sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan", tint = Charcoal)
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
            if (state.isLoading && state.user == null && cachedUser == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Emerald
                )
            } else if (state.error != null && state.user == null && cachedUser == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Gagal memuat profil",
                        color = Charcoal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        state.error ?: "Periksa koneksi internetmu.",
                        color = MutedSlate,
                        fontSize = 12.sp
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
            } else {
                val user = state.user ?: cachedUser
                val balance = state.wallet?.balance ?: user?.walletBalance ?: 0.0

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
                        ProfileHeader(
                            name = user?.name ?: "Pengguna Trifhop",
                            email = user?.email ?: "-",
                            onEdit = { navController.navigate(Screen.Settings.route) }
                        )
                    }

                    item {
                        SlateBalanceCard(
                            label = "Saldo Dompet",
                            amount = formatRupiah(balance)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Dana penjualan & saldo aktif",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 11.sp
                                )
                                Button(
                                    onClick = { navController.navigate(Screen.Wallet.route) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StudioMintOnDark,
                                        contentColor = ObsidianBg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buka Dompet", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        SectionHeader(title = "Menu")
                    }

                    item {
                        TrifhopCard(
                            modifier = Modifier.fillMaxWidth(),
                            padding = PaddingValues(0.dp)
                        ) {
                            ProfileMenuItem(
                                icon = Icons.Outlined.ReceiptLong,
                                title = "Pesanan Saya",
                                subtitle = "Lihat semua transaksi pembelian",
                                badge = if (orderCount > 0) orderCount.toString() else null,
                                onClick = { navController.navigate(Screen.OrderHistory.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = "Pesan",
                                subtitle = "Chat dengan penjual atau pembeli",
                                onClick = { navController.navigate(Screen.ChatList.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.Inventory2,
                                title = "Barang Jualan Saya",
                                subtitle = "Kelola produk konsinyasi & status moderasi",
                                onClick = { navController.navigate(Screen.MyProducts.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.Gavel,
                                title = "Lelang Saya",
                                subtitle = "Kelola lelang & pantau bid yang kamu pasang",
                                onClick = { navController.navigate(Screen.MyAuctions.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.Dashboard,
                                title = "Dasbor Penjual",
                                subtitle = "Statistik toko, pesanan & pendapatan",
                                onClick = { navController.navigate(Screen.SellerDashboard.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.LocationOn,
                                title = "Alamat Pengiriman",
                                subtitle = "Atur alamat & no. telepon untuk checkout",
                                onClick = { navController.navigate(Screen.Address.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "Dompet & Saldo",
                                subtitle = "Riwayat saldo dan penarikan dana",
                                onClick = { navController.navigate(Screen.Wallet.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.Star,
                                title = "Poin & Referral",
                                subtitle = "Kumpulkan poin dan bagikan kode undangan",
                                onClick = { navController.navigate(Screen.Points.route) }
                            )
                            SurfaceDivider(Modifier.padding(horizontal = 16.dp))
                            ProfileMenuItem(
                                icon = Icons.Outlined.HelpOutline,
                                title = "Bantuan & FAQ",
                                subtitle = "Pertanyaan yang sering diajukan",
                                onClick = { showFaq = true }
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        TrifhopCard(
                            modifier = Modifier.fillMaxWidth(),
                            padding = PaddingValues(0.dp)
                        ) {
                            ProfileMenuItem(
                                icon = Icons.Outlined.Logout,
                                title = "Keluar",
                                subtitle = "Akhiri sesi login di perangkat ini",
                                tint = ErrorRed,
                                showChevron = false,
                                onClick = { showLogoutDialog = true }
                            )
                        }
                    }

                    item {
                        Text(
                            "Trifhop · Thrift Marketplace\nVersi $appVersion",
                            color = MutedSlate,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                if (state.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        color = Emerald,
                        trackColor = Color.Transparent
                    )
                }
            }
        }
    }

    if (showFaq) {
        ModalBottomSheet(
            onDismissRequest = { showFaq = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    "Bantuan & FAQ",
                    color = Charcoal,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Hal yang sering ditanyakan pengguna Trifhop.",
                    color = MutedSlate,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(16.dp))
                FaqItem(
                    question = "Bagaimana cara menjual barang?",
                    answer = "Buka Profil → Barang Jualan Saya → tombol +, lalu isi foto, nama, harga, kondisi, dan kategori. Produk akan menunggu persetujuan admin sebelum tayang."
                )
                FaqItem(
                    question = "Mengapa produk saya belum tampil?",
                    answer = "Produk berstatus Menunggu Tinjauan belum tampil di katalog. Admin akan menyetujui atau menolak produk. Jika ditolak, alasan akan terlihat di Barang Jualan Saya."
                )
                FaqItem(
                    question = "Kapan saldo penjualan masuk?",
                    answer = "Setelah pembeli menekan Konfirmasi Barang Diterima, dana escrow otomatis masuk ke dompet penjual."
                )
                FaqItem(
                    question = "Bagaimana cara menarik saldo?",
                    answer = "Buka Dompet & Saldo → Tarik Saldo. Masukkan nominal minimal Rp 10.000 dan data rekening bank."
                )
                FaqItem(
                    question = "Bagaimana cara mengikuti lelang?",
                    answer = "Buka menu Lelang, pilih barang yang sedang live, lalu tekan Pasang Tawaran. Tawaran harus minimal sesuai kelipatan yang tertera dan tidak dapat dibatalkan."
                )
                FaqItem(
                    question = "Apa yang terjadi jika saya menang lelang?",
                    answer = "Pesanan otomatis dibuat setelah lelang berakhir. Selesaikan pembayaran dalam 24 jam melalui halaman detail lelang. Jika lewat batas waktu, pesanan dibatalkan dan barang dapat ditawarkan ke penawar berikutnya."
                )
                FaqItem(
                    question = "Bisakah alamat pengiriman lelang diubah?",
                    answer = "Bisa sebelum pembayaran. Buka detail lelang yang kamu menangkan, tekan Ubah alamat pada kartu pemenang, lalu pilih alamat pengiriman."
                )
                FaqItem(
                    question = "Apakah pembayaran aman?",
                    answer = "Pembayaran diproses melalui Midtrans di dalam aplikasi. Dana ditahan hingga pembeli mengonfirmasi barang diterima."
                )
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoggingOut) showLogoutDialog = false },
            icon = {
                Icon(Icons.Outlined.Logout, contentDescription = null, tint = ErrorRed)
            },
            title = {
                Text("Keluar dari akun?", fontWeight = FontWeight.Bold, color = Charcoal)
            },
            text = {
                Text(
                    "Kamu perlu login kembali untuk mengakses pesanan dan dompet.",
                    color = MutedSlate,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoggingOut,
                    onClick = {
                        isLoggingOut = true
                        scope.launch {
                            token?.let { authToken ->
                                runCatching {
                                    RetrofitClient.apiService.logout("Bearer $authToken")
                                }
                            }
                            userPreferences.clearUser()
                            SharedPrefsManager.getInstance(context).clearAll()
                            isLoggingOut = false
                            showLogoutDialog = false
                            navController.navigate(Screen.Login.route) {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                ) {
                    if (isLoggingOut) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ErrorRed
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Keluar", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    enabled = !isLoggingOut
                ) {
                    Text("Batal", color = MutedSlate)
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun ProfileHeader(
    name: String,
    email: String,
    onEdit: () -> Unit
) {
    TrifhopCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.trim().firstOrNull()?.uppercase() ?: "T",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                StudioEyebrow("Thrifter")
                Spacer(Modifier.height(3.dp))
                Text(
                    name,
                    color = Charcoal,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    email,
                    color = MutedSlate,
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .background(SuccessGreen.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        "MEMBER TRIFHOP",
                        color = SuccessGreen,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(InputFill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Buka pengaturan akun",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
    tint: Color = Charcoal,
    showChevron: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (tint == ErrorRed) ErrorRed.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (tint == ErrorRed) ErrorRed else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = tint,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = MutedSlate,
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .background(Emerald, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(badge, color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }

        if (showChevron) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            question,
            color = Charcoal,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(5.dp))
        Text(
            answer,
            color = MutedSlate,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
    SurfaceDivider()
}

private fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "Rp ${formatter.format(amount)}"
}
