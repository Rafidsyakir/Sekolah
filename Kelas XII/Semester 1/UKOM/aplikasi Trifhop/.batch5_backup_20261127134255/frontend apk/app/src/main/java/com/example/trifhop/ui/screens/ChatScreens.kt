package com.example.trifhop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.data.network.ChatConversation
import com.example.trifhop.data.network.ChatMessage
import com.example.trifhop.data.network.ChatRoomData
import com.example.trifhop.data.network.OfferActionRequest
import com.example.trifhop.data.network.RetrofitClient
import com.example.trifhop.data.network.SendChatMessageRequest
import com.example.trifhop.ui.navigation.Screen
import com.example.trifhop.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(navController: NavController, userPreferences: UserPreferences) {
    var conversations by remember { mutableStateOf<List<ChatConversation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            isLoading = false
            error = "Silakan login untuk melihat pesan"
            return
        }
        isLoading = true
        runCatching { RetrofitClient.apiService.getChats("Bearer $token") }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    conversations = body.data
                    error = null
                } else {
                    error = body?.message ?: "Gagal memuat pesan"
                }
            }
            .onFailure { error = it.localizedMessage }
        isLoading = false
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TopAppBar(
                title = { Text("Pesan", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                isLoading -> CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.align(Alignment.Center))
                error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: "", color = MutedSlate, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { scope.launch { load() } }, shape = RoundedCornerShape(10.dp)) { Text("Coba lagi", color = IndigoPrimary) }
                }
                conversations.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = MutedSlate.copy(alpha = 0.5f), modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Belum ada percakapan", color = Charcoal, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Chat penjual dari halaman produk untuk memulai.", color = MutedSlate, fontSize = 12.sp)
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(conversations, key = { it.id }) { conversation ->
                        ChatConversationRow(conversation) {
                            navController.navigate(Screen.ChatRoom.createRoute(conversation.id))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatConversationRow(conversation: ChatConversation, onClick: () -> Unit) {
    val name = conversation.otherUser?.name ?: "Pengguna"
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).background(Color(0xFFEEF2FF), CircleShape), contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase(), color = IndigoPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = Charcoal, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (conversation.unreadCount > 0) {
                        Box(Modifier.background(IndigoPrimary, CircleShape).padding(horizontal = 7.dp, vertical = 2.dp)) {
                            Text(conversation.unreadCount.toString(), color = SurfaceWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                conversation.product?.let {
                    Text(it.name, color = IndigoPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(conversation.lastMessage ?: "Mulai percakapan", color = MutedSlate, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(navController: NavController, userPreferences: UserPreferences, conversationId: Int) {
    var room by remember { mutableStateOf<ChatRoomData?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var showOfferDialog by remember { mutableStateOf(false) }
    var offerInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val myId = userPreferences.getUser()?.id ?: 0
    val isSeller = room?.sellerId == myId && myId != 0
    val canOffer = room?.buyerId == myId && room?.product != null && myId != 0
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val formatter = remember { NumberFormat.getNumberInstance(Locale("id", "ID")).apply { maximumFractionDigits = 0 } }

    suspend fun load(showSpinner: Boolean) {
        val token = userPreferences.getToken()
        if (token.isNullOrBlank()) {
            error = "Silakan login terlebih dahulu"
            isLoading = false
            return
        }
        if (showSpinner) isLoading = true
        runCatching { RetrofitClient.apiService.getChatRoom("Bearer $token", conversationId) }
            .onSuccess { response ->
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    room = body.data
                    messages = body.data?.messages.orEmpty()
                    error = null
                } else {
                    error = body?.message ?: "Gagal memuat percakapan"
                }
            }
            .onFailure { error = it.localizedMessage }
        isLoading = false
    }

    LaunchedEffect(conversationId) {
        load(true)
        while (true) {
            delay(4_000)
            load(false)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun sendMessage() {
        val text = input.trim()
        if (text.isEmpty() || isSending) return
        scope.launch {
            isSending = true
            val token = userPreferences.getToken()
            if (token.isNullOrBlank()) {
                error = "Silakan login terlebih dahulu"
                isSending = false
                return@launch
            }
            val response = runCatching {
                RetrofitClient.apiService.sendChatMessage("Bearer $token", conversationId, SendChatMessageRequest(body = text))
            }.getOrNull()
            if (response?.isSuccessful == true && response.body()?.success == true) {
                input = ""
                error = null
                load(false)
            } else {
                error = response?.body()?.message ?: "Gagal mengirim pesan"
            }
            isSending = false
        }
    }

    fun sendOffer() {
        val amount = offerInput.trim().toIntOrNull() ?: return
        if (isSending) return
        scope.launch {
            isSending = true
            val token = userPreferences.getToken()
            if (token.isNullOrBlank()) {
                error = "Silakan login terlebih dahulu"
                isSending = false
                return@launch
            }
            val response = runCatching {
                RetrofitClient.apiService.sendChatMessage(
                    "Bearer $token",
                    conversationId,
                    SendChatMessageRequest(type = "offer", amount = amount)
                )
            }.getOrNull()
            if (response?.isSuccessful == true && response.body()?.success == true) {
                showOfferDialog = false
                offerInput = ""
                error = null
                load(false)
            } else {
                error = response?.body()?.message ?: "Gagal mengirim penawaran"
            }
            isSending = false
        }
    }

    fun answerOffer(offerId: Int, status: String) {
        scope.launch {
            val token = userPreferences.getToken() ?: return@launch
            val response = runCatching {
                RetrofitClient.apiService.respondOffer("Bearer $token", offerId, OfferActionRequest(status))
            }.getOrNull()
            if (response?.isSuccessful == true && response.body()?.success == true) {
                error = null
                load(false)
            } else {
                error = response?.body()?.message ?: "Gagal memproses penawaran"
            }
        }
    }

    Scaffold(
        containerColor = SoftNeutral,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(room?.otherUser?.name ?: "Chat", fontWeight = FontWeight.Bold, color = Charcoal, fontSize = 16.sp)
                        room?.product?.let { Text(it.name, color = MutedSlate, fontSize = 11.sp, maxLines = 1) }
                    }
                },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Charcoal) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canOffer) {
                        OutlinedButton(
                            onClick = { offerInput = ""; showOfferDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp)
                        ) { Text("Nego", fontSize = 12.sp, color = IndigoPrimary, fontWeight = FontWeight.SemiBold) }
                        Spacer(Modifier.width(6.dp))
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Tulis pesan...", fontSize = 13.sp) },
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { sendMessage() },
                        enabled = !isSending && input.isNotBlank(),
                        modifier = Modifier.background(if (input.isNotBlank()) IndigoPrimary else MutedSlate.copy(alpha = 0.3f), CircleShape)
                    ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = SurfaceWhite) }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            room?.product?.let { product ->
                Surface(color = SurfaceWhite, shadowElevation = 2.dp) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(product.name, color = Charcoal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Rp ${formatter.format(product.price.toLong())}", color = IndigoPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = IndigoPrimary) }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        val mine = message.senderId == myId
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (mine) IndigoPrimary else SurfaceWhite,
                                border = if (mine) null else BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    val offer = message.offer
                                    if (offer != null) {
                                        Text(
                                            "PENAWARAN NEGO",
                                            color = if (mine) SurfaceWhite.copy(alpha = 0.8f) else IndigoPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Rp ${formatter.format(offer.amount.toLong())}",
                                            color = if (mine) SurfaceWhite else Charcoal,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            offerStatusLabel(offer.status),
                                            color = if (mine) SurfaceWhite.copy(alpha = 0.85f) else MutedSlate,
                                            fontSize = 10.sp
                                        )
                                        if (isSeller && offer.status == "pending") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(onClick = { answerOffer(offer.id, "accepted") }) {
                                                    Text("Terima", fontSize = 11.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                                }
                                                TextButton(onClick = { answerOffer(offer.id, "rejected") }) {
                                                    Text("Tolak", fontSize = 11.sp, color = ErrorRed, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    } else {
                                        Text(message.body, color = if (mine) SurfaceWhite else Charcoal, fontSize = 13.sp)
                                    }
                                    message.createdAt?.let {
                                        Text(it.take(16).replace('T', ' '), color = if (mine) SurfaceWhite.copy(alpha = 0.75f) else MutedSlate, fontSize = 9.sp, modifier = Modifier.align(Alignment.End))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            error?.let {
                Text(it, color = ErrorRed, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
        }
    }
}

private fun offerStatusLabel(status: String): String = when (status) {
    "accepted" -> "Diterima • harga dipakai saat checkout"
    "rejected" -> "Ditolak penjual"
    "used" -> "Sudah dipakai di pesanan"
    else -> "Menunggu jawaban penjual"
}
