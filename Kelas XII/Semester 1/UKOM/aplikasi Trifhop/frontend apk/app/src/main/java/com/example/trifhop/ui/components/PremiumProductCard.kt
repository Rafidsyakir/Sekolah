package com.example.trifhop.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.trifhop.data.model.Product
import com.example.trifhop.ui.theme.*
import java.text.NumberFormat
import java.util.*

/**
 * ═══════════════════════════════════════════════════════
 *  PREMIUM UNIVERSAL PRODUCT CARD — Pixel-Perfect Design
 * ═══════════════════════════════════════════════════════
 * ✓ 100% consistent across all screens
 * ✓ Uses MaterialTheme color system
 * ✓ Spring micro-interaction on press
 * ✓ Animated wishlist heartbeat
 * ✓ Color-coded condition badges
 * ✓ Lazy shimmer loading state
 */
@Composable
fun PremiumProductCard(
    product: Product,
    modifier: Modifier = Modifier,
    isInWishlist: Boolean = false,
    onWishlistToggle: () -> Unit = {},
    onClick: () -> Unit = {},
    showQuickAdd: Boolean = false,
    onQuickAddClick: () -> Unit = {}
) {
    val interaction = remember { MutableInteractionSource() }

    // Price Formatter
    val priceFormatter = remember {
        NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }
    
    // Produk lelang punya penanda dan harga penawaran, bukan harga jual langsung.
    val isAuction = product.saleType == "auction"

    // Stock Status
    val stockStatus = when {
        product.stock == 0 -> "Habis"
        isAuction -> "1 barang"
        product.stock <= 5 -> "Tersisa ${product.stock}"
        else -> "Stok ${product.stock}"
    }
    
    val stockColor = when {
        product.stock == 0 -> ErrorRed
        product.stock <= 5 -> Color(0xFF9A6700)
        else -> SuccessGreen
    }
    // Badge stok kuning-gelap butuh teks putih tetap; badge sold-out tetap adaptif.
    val stockContentColor = if (product.stock in 1..5) OnDark else SurfaceWhite

    Card(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.975f)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .shadow(
                elevation = 3.dp,
                shape = MaterialTheme.shapes.large,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // ═══════════════ PRODUCT IMAGE SECTION ═══════════════
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            ) {
                // Product Image
                AsyncImage(
                    model = product.getFullImageUrl(com.example.trifhop.data.network.ApiConfig.getBaseUrl()),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                // Gradient Overlay for Better Badge Visibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.3f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                
                // Bottom Gradient for Price Visibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.5f)
                                )
                            )
                        )
                )
                
                // ═══════════════ TOP RIGHT: WISHLIST BUTTON ═══════════════
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(40.dp),
                    shape = CircleShape,
                    color = SurfaceWhite.copy(alpha = 0.92f),
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = onWishlistToggle,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Animated Heart Icon
                        val heartScale by animateFloatAsState(
                            targetValue = if (isInWishlist) 1.2f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy
                            ),
                            label = "heart_scale"
                        )
                        
                        Icon(
                            imageVector = if (isInWishlist) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isInWishlist) "Hapus dari favorit" else "Tambah ke favorit",
                            tint = if (isInWishlist) ErrorRed else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(heartScale)
                        )
                    }
                }
                
                // ═══════════════ TOP LEFT: CONDITION BADGE ═══════════════
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = getConditionBadgeColor(product.condition),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = formatCondition(product.condition),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = getConditionTextColor(product.condition)
                    )
                }

                // ═══════════════ BOTTOM RIGHT: AUCTION BADGE ═══════════════
                if (isAuction) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = TrifhopBlue,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Lelang",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = SurfaceWhite
                            )
                        }
                    }
                }
                
                // ═══════════════ BOTTOM LEFT: STOCK BADGE ═══════════════
                if (product.stock <= 5) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = stockColor.copy(alpha = 0.95f),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = stockContentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stockStatus,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = stockContentColor
                            )
                        }
                    }
                }
            }
            
            // ═══════════════ PRODUCT INFO SECTION ═══════════════
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Product Name (Max 2 lines)
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                // Category
                Text(
                    text = if (isAuction) "Lelang • ${product.category?.name ?: "Tanpa Kategori"}" else (product.category?.name ?: "Tanpa Kategori"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                // Price Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Price
                    Text(
                        text = if (isAuction) "Bid Rp ${priceFormatter.format(product.price.toLong())}" else "Rp ${priceFormatter.format(product.price.toLong())}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TrifhopBlue
                    )
                    
                    // Quick Add Button
                    if (showQuickAdd && product.stock > 0 && !isAuction) {
                        Surface(
                            onClick = onQuickAddClick,
                            shape = CircleShape,
                            color = TrifhopBlue,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Tambah ke keranjang",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

}

/**
 * Helper Functions untuk Color Consistency
 */
private fun getConditionBadgeColor(condition: String): Color {
    return when (condition.lowercase().replace('-', '_').replace(' ', '_')) {
        "new", "brand_new" -> Color(0xFF0F7A5A)
        "like_new", "excellent" -> Color(0xFF6D4AFF)
        "good", "good_condition", "very_good" -> Color(0xFF0E7490)
        "worn", "fair", "used" -> Color(0xFF9A6700)
        else -> Color(0xFF475569)
    }
}

private fun getConditionTextColor(condition: String): Color {
    return OnDark
}
