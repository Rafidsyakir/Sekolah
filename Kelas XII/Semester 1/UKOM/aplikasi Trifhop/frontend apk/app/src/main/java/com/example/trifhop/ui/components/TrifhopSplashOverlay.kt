package com.example.trifhop.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trifhop.ui.theme.ObsidianBg
import com.example.trifhop.ui.theme.ObsidianLavender
import com.example.trifhop.ui.theme.ObsidianLine
import com.example.trifhop.ui.theme.ObsidianMint
import com.example.trifhop.ui.theme.ObsidianPanel
import com.example.trifhop.ui.theme.ObsidianPanel3
import kotlinx.coroutines.delay

/**
 * Branded bridge between the native Android splash window and the first screen.
 * The native window already paints the same obsidian canvas and mark; this overlay
 * adds the motion: breathing glow, rotating orbit, wordmark reveal and load line.
 * It is intentionally always dark so the hand-off is seamless in both themes.
 */
@Composable
fun TrifhopSplashOverlay(modifier: Modifier = Modifier) {
    val intro = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    val orbit = rememberInfiniteTransition(label = "splash_orbit")
    val rotation by orbit.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_orbit_rotation"
    )
    val breathe by orbit.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_breathe"
    )
    val glowAlpha by orbit.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow"
    )

    LaunchedEffect(Unit) {
        intro.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(200)
        progress.animateTo(1f, animationSpec = tween(1250, easing = FastOutSlowInEasing))
    }

    Box(modifier.background(ObsidianBg)) {
        SplashGrid()

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-110).dp, y = (-90).dp)
                .size(340.dp)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                    alpha = glowAlpha
                }
                .background(
                    Brush.radialGradient(
                        listOf(ObsidianLavender.copy(alpha = 0.22f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 90.dp, y = 110.dp)
                .size(300.dp)
                .graphicsLayer {
                    scaleX = 2f - breathe
                    scaleY = 2f - breathe
                    alpha = glowAlpha * 0.8f
                }
                .background(
                    Brush.radialGradient(
                        listOf(ObsidianMint.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = intro.value
                    translationY = (1f - intro.value) * 22.dp.toPx()
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .graphicsLayer { alpha = glowAlpha }
                        .background(
                            Brush.radialGradient(
                                listOf(ObsidianLavender.copy(alpha = 0.30f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )

                Canvas(
                    modifier = Modifier
                        .size(118.dp)
                        .graphicsLayer {
                            rotationZ = rotation
                            alpha = intro.value
                        }
                ) {
                    val inset = 2.dp.toPx()
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianLavender.copy(alpha = 0.10f),
                                ObsidianLavender.copy(alpha = 0.95f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        radius = size.minDimension / 2f - inset,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ObsidianPanel3, ObsidianPanel)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "T",
                        color = ObsidianLavender,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-2).sp
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-13).dp, y = 15.dp)
                        .size(8.dp)
                        .background(ObsidianMint, CircleShape)
                        .border(2.dp, ObsidianBg, CircleShape)
                )
            }

            Spacer(Modifier.height(30.dp))

            Text(
                text = "TRIFHOP",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 7.sp,
                fontFamily = MaterialTheme.typography.displayLarge.fontFamily
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = "THRIFT & BIDS",
                color = ObsidianLavender.copy(alpha = 0.82f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp
            )

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .width(172.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianLavender, ObsidianMint)
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PRELOVED · LELANG · LOKAL",
                color = Color.White.copy(alpha = 0.34f),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .background(ObsidianLine)
            )
        }
    }
}

@Composable
private fun SplashGrid() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 44.dp.toPx()
        val lineColor = Color.White.copy(alpha = 0.026f)
        var x = 0f
        while (x <= size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}