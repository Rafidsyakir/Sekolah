package com.example.trifhop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.model.WalletTransaction
import com.example.trifhop.ui.components.*
import com.example.trifhop.ui.theme.*
import com.example.trifhop.viewmodel.WalletViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    navController: NavController,
    userPreferences: UserPreferences
) {
    val viewModel: WalletViewModel = viewModel()
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val token = userPreferences.getToken()

    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawAmount by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var withdrawError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (token != null) {
            viewModel.load(token)
        }
    }

    LaunchedEffect(state.withdrawSuccess) {
        if (state.withdrawSuccess != null) {
            showWithdrawDialog = false
            withdrawAmount = ""
            bankName = ""
            accountNumber = ""
            accountName = ""
            snackbarHostState.showSnackbar(state.withdrawSuccess ?: "Penarikan berhasil")
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(state.error) {
        if (state.error != null) {
            snackbarHostState.showSnackbar(state.error ?: "Terjadi kesalahan")
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Dompet & Saldo",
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
                state.isLoading && state.wallet == null -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Emerald
                    )
                }

                state.wallet == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            state.error ?: "Dompet belum tersedia",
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

                else -> {
                    val wallet = state.wallet!!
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
                            SlateBalanceCard(
                                label = "Saldo Dompet",
                                amount = formatRupiah(wallet.balance)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Dana penjualan yang sudah dikonfirmasi",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Button(
                                        onClick = {
                                            withdrawError = null
                                            showWithdrawDialog = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Emerald,
                                            contentColor = SurfaceWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Tarik Saldo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(8.dp))
                            SectionHeader(title = "Riwayat Transaksi")
                        }

                        if (wallet.transactions.isEmpty()) {
                            item {
                                TrifhopEmptyState(
                                    icon = Icons.Outlined.AccountBalanceWallet,
                                    title = "Belum ada transaksi",
                                    subtitle = "Penjualan yang berhasil akan masuk ke dompetmu secara otomatis."
                                )
                            }
                        } else {
                            items(wallet.transactions) { transaction ->
                                WalletTransactionRow(transaction)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isWithdrawing) showWithdrawDialog = false
            },
            title = {
                Text("Tarik Saldo", fontWeight = FontWeight.Bold, color = Charcoal)
            },
            text = {
                Column {
                    Text(
                        "Saldo tersedia: ${formatRupiah(state.wallet?.balance ?: 0.0)}",
                        color = MutedSlate,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    TrifhopTextField(
                        value = withdrawAmount,
                        onValueChange = { input -> withdrawAmount = input.filter { it.isDigit() } },
                        label = "Nominal (Rp)",
                        placeholder = "Minimal 10.000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(Modifier.height(10.dp))
                    TrifhopTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = "Bank",
                        placeholder = "BCA / Mandiri / BNI"
                    )
                    Spacer(Modifier.height(10.dp))
                    TrifhopTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() } },
                        label = "Nomor Rekening",
                        placeholder = "1234567890",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(Modifier.height(10.dp))
                    TrifhopTextField(
                        value = accountName,
                        onValueChange = { accountName = it },
                        label = "Nama Pemilik Rekening",
                        placeholder = "Sesuai buku tabungan"
                    )
                    if (withdrawError != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(withdrawError ?: "", color = ErrorRed, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isWithdrawing,
                    onClick = {
                        withdrawError = null
                        val amount = withdrawAmount.toDoubleOrNull()
                        val balance = state.wallet?.balance ?: 0.0

                        when {
                            token == null -> withdrawError = "Sesi login habis."
                            amount == null || amount < 10000 -> withdrawError = "Minimal penarikan Rp 10.000."
                            amount > balance -> withdrawError = "Saldo tidak mencukupi."
                            bankName.isBlank() -> withdrawError = "Nama bank wajib diisi."
                            accountNumber.isBlank() -> withdrawError = "Nomor rekening wajib diisi."
                            accountName.isBlank() -> withdrawError = "Nama pemilik rekening wajib diisi."
                            else -> viewModel.withdraw(
                                token = token,
                                amount = amount,
                                bankName = bankName.trim(),
                                accountNumber = accountNumber.trim(),
                                accountName = accountName.trim()
                            )
                        }
                    }
                ) {
                    if (state.isWithdrawing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Emerald
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.isWithdrawing) "Memproses..." else "Tarik",
                        color = Emerald,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWithdrawDialog = false },
                    enabled = !state.isWithdrawing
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
private fun WalletTransactionRow(transaction: WalletTransaction) {
    val isCredit = transaction.type == "credit"
    val accent = if (isCredit) Emerald else ErrorRed
    val icon = if (isCredit) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward
    val amountText = (if (isCredit) "+ " else "- ") + formatRupiah(transaction.amount)

    TrifhopCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (isCredit) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.description?.takeIf { it.isNotBlank() }
                        ?: if (isCredit) "Saldo masuk" else "Penarikan saldo",
                    color = Charcoal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = transaction.createdAt?.take(10) ?: "-",
                    color = MutedSlate,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = amountText,
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatRupiah(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "Rp ${formatter.format(amount)}"
}
