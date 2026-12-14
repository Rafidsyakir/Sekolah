package com.example.trifhop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.network.ConnectionInfo
import com.example.trifhop.ui.components.StudioEyebrow
import com.example.trifhop.ui.components.TrifhopCard
import com.example.trifhop.ui.components.TrifhopPrimaryButton
import com.example.trifhop.ui.components.TrifhopTopBar
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private data class ConnectionCheckResult(
    val connected: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val serverMode: String?,
    val message: String
)

/**
 * Diagnostik koneksi: menampilkan alamat backend yang tertanam di APK dan
 * menjalankan tes nyata ke endpoint publik /api/auth/captcha.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionInfoScreen(navController: NavController) {
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ConnectionCheckResult?>(null) }
    val scope = rememberCoroutineScope()

    fun runCheck() {
        if (isLoading) return
        isLoading = true
        scope.launch {
            val check = withContext(Dispatchers.IO) {
                val started = System.currentTimeMillis()
                try {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(15, TimeUnit.SECONDS)
                        .build()

                    val request = Request.Builder()
                        .url(ConnectionInfo.baseUrl.trimEnd('/') + "/api/auth/captcha")
                        .header("Accept", "application/json")
                        .build()

                    client.newCall(request).execute().use { response ->
                        val elapsed = System.currentTimeMillis() - started
                        val rawBody = response.body?.string() ?: "{}"
                        val serverMode = runCatching {
                            JSONObject(rawBody).optJSONObject("data")?.optString("mode")
                        }.getOrNull()?.takeIf { it.isNotBlank() }

                        ConnectionCheckResult(
                            connected = response.isSuccessful,
                            statusCode = response.code,
                            latencyMs = elapsed,
                            serverMode = serverMode,
                            message = if (response.isSuccessful) {
                                "Terhubung ke server"
                            } else {
                                "Server merespons, tetapi kode status bukan 2xx"
                            }
                        )
                    }
                } catch (e: IOException) {
                    ConnectionCheckResult(
                        connected = false,
                        statusCode = null,
                        latencyMs = System.currentTimeMillis() - started,
                        serverMode = null,
                        message = "Gagal terhubung: ${e.localizedMessage ?: "tidak ada respons"}"
                    )
                } catch (e: Exception) {
                    ConnectionCheckResult(
                        connected = false,
                        statusCode = null,
                        latencyMs = System.currentTimeMillis() - started,
                        serverMode = null,
                        message = "Gagal terhubung: ${e.localizedMessage ?: "terjadi kesalahan"}"
                    )
                }
            }
            result = check
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        runCheck()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TrifhopTopBar(
                title = {
                    Text(
                        "Info Koneksi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Charcoal
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Charcoal
                        )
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Periksa alamat backend yang tertanam di APK ini dan jalankan tes koneksi langsung.",
                color = MutedSlate,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            TrifhopCard(padding = PaddingValues(16.dp)) {
                StudioEyebrow("Konfigurasi", color = IndigoPrimary)
                Spacer(Modifier.height(10.dp))

                Text("Mode", color = MutedSlate, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    ConnectionInfo.modeLabel,
                    color = Charcoal,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                Text("Base URL", color = MutedSlate, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                SelectionContainer {
                    Text(
                        ConnectionInfo.baseUrl,
                        color = Charcoal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TrifhopPrimaryButton(
                text = "Tes Koneksi",
                loading = isLoading,
                onClick = { runCheck() }
            )

            TrifhopCard(padding = PaddingValues(16.dp)) {
                StudioEyebrow("Hasil Tes", color = IndigoPrimary)
                Spacer(Modifier.height(10.dp))

                if (isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Memeriksa koneksi...", color = MutedSlate, fontSize = 13.sp)
                    }
                } else {
                    val current = result
                    if (current == null) {
                        Text("Belum ada hasil.", color = MutedSlate, fontSize = 13.sp)
                    } else {
                        val statusColor = if (current.connected) SuccessGreen else ErrorRed
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (current.connected) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                if (current.connected) "Terhubung" else "Gagal terhubung",
                                color = statusColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))

                        ConnectionValueRow(
                            label = "HTTP Status",
                            value = current.statusCode?.toString() ?: "-"
                        )
                        Spacer(Modifier.height(6.dp))
                        ConnectionValueRow(
                            label = "Waktu respons",
                            value = "${current.latencyMs} ms"
                        )
                        if (!current.serverMode.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            ConnectionValueRow(label = "Mode server", value = current.serverMode)
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            current.message,
                            color = MutedSlate,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            TrifhopCard(padding = PaddingValues(16.dp)) {
                StudioEyebrow("Pemecahan Masalah", color = IndigoPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConnectionInfo.troubleshootingLines.forEach { line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                "•",
                                color = IndigoPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                line,
                                color = Charcoal,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = MutedSlate, fontSize = 12.sp)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            color = Charcoal,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
