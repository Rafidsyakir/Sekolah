package com.example.trifhop.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trifhop.ui.theme.MutedSlate
import com.example.trifhop.viewmodel.CaptchaUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Slider puzzle captcha yang adaptif light/dark.
 * Posisi celah hanya terlihat dari gambar latar; rasio target tetap di server.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderPuzzleCaptchaCard(
    state: CaptchaUiState,
    sliderRatio: Float,
    onSliderChange: (Float) -> Unit,
    onRefresh: () -> Unit,
    turnstileToken: String? = null,
    onTurnstileToken: (String) -> Unit = {},
    onTurnstileError: (String?) -> Unit = {},
    onTurnstileExpired: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val challenge = state.challenge
    val shape = RoundedCornerShape(16.dp)
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val needsTurnstile = challenge?.turnstileEnabled == true
    val needsSlider = challenge?.sliderEnabled != false

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Verifikasi keamanan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            needsTurnstile && needsSlider -> "Selesaikan Turnstile dan puzzle"
                            needsTurnstile -> "Selesaikan verifikasi Turnstile"
                            else -> "Geser potongan ke celah puzzle"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (challenge != null && challenge.expiresInSeconds > 0) {
                    CaptchaCountdown(
                        challengeId = challenge.captchaId,
                        startSeconds = challenge.expiresInSeconds,
                        onExpired = onRefresh
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isLoading,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Muat ulang captcha",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            when {
                state.isLoading && challenge == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                challenge != null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (needsTurnstile) {
                            key(challenge.captchaId) {
                                TurnstileCaptchaBox(
                                    siteKey = challenge.turnstileSiteKey.orEmpty(),
                                    origin = challenge.turnstileOrigin,
                                    darkTheme = darkTheme,
                                    challengeId = challenge.captchaId,
                                    onToken = {
                                        onTurnstileError(null)
                                        onTurnstileToken(it)
                                    },
                                    onError = { onTurnstileError(it) },
                                    onExpired = onTurnstileExpired
                                )
                            }
                            Text(
                                text = when {
                                    !turnstileToken.isNullOrBlank() -> "Turnstile terverifikasi."
                                    else -> "Selesaikan kotak Turnstile di atas."
                                },
                                fontSize = 10.sp,
                                fontWeight = if (!turnstileToken.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (!turnstileToken.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        if (needsSlider) {
                            PuzzleBoard(
                                state = state,
                                sliderRatio = sliderRatio,
                                onSliderChange = onSliderChange
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            state.error ?: "Captcha belum tersedia.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        TextButton(onClick = onRefresh, enabled = !state.isLoading) {
                            Text("Coba lagi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (challenge != null && needsSlider) {
                Text(
                    text = if (sliderRatio <= 0.02f) {
                        "Tarik slider sampai potongan masuk ke celah."
                    } else {
                        "Posisi saat ini: ${(sliderRatio * 100).roundToInt()}%"
                    },
                    fontSize = 10.sp,
                    color = MutedSlate
                )
            }
        }
    }
}

@Composable
private fun CaptchaCountdown(
    challengeId: String,
    startSeconds: Int,
    onExpired: () -> Unit
) {
    var remaining by remember(challengeId) { mutableStateOf(startSeconds) }

    LaunchedEffect(challengeId) {
        while (remaining > 0) {
            delay(1_000)
            remaining -= 1
        }
        onExpired()
    }

    Text(
        text = if (remaining > 0) "00:${remaining.toString().padStart(2, '0')}" else "Kedaluwarsa",
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzleBoard(
    state: CaptchaUiState,
    sliderRatio: Float,
    onSliderChange: (Float) -> Unit
) {
    val challenge = state.challenge ?: return
    val background = remember(challenge.background) { decodeDataUrl(challenge.background) }
    val piece = remember(challenge.piece) { decodeDataUrl(challenge.piece) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(challenge.width.toFloat() / challenge.height.toFloat())
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val density = LocalDensity.current
        val boxWidthPx = constraints.maxWidth.toFloat()
        val boxHeightPx = boxWidthPx * challenge.height / challenge.width
        val piecePx = (boxWidthPx * challenge.pieceSize / challenge.width).roundToInt()
        val pieceDp = with(density) { piecePx.toDp() }
        val travelPx = (boxWidthPx - piecePx).coerceAtLeast(1f)
        val pieceX = (sliderRatio.coerceIn(0f, 1f) * travelPx).roundToInt()
        val pieceY = (challenge.pieceY / challenge.height.toFloat() * boxHeightPx).roundToInt()

        if (background != null) {
            Image(
                bitmap = background,
                contentDescription = "Puzzle captcha",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }

        if (piece != null) {
            Image(
                bitmap = piece,
                contentDescription = "Potongan puzzle",
                modifier = Modifier
                    .offset { IntOffset(pieceX, pieceY) }
                    .size(pieceDp)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        RoundedCornerShape(8.dp)
                    )
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.FillBounds
            )
        }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    Slider(
        value = sliderRatio.coerceIn(0f, 1f),
        onValueChange = onSliderChange,
        valueRange = 0f..1f,
        enabled = !state.isLoading,
        thumb = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        },
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}

private fun decodeDataUrl(data: String): ImageBitmap? {
    return try {
        val encoded = data.substringAfter(",", data)
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
