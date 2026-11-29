package com.example.trifhop.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Trifhop minimalist design system.
 *
 * Palette:
 * - Window background : #F8F9FF
 * - Cards             : #FFFFFF, radius 16dp, border #F1F5F9
 * - Primary action    : Indigo #4338CA
 * - Strong surface    : Slate Dark #0F172A
 * - Text              : #1E293B / #64748B
 */

// ═══════════════ DESIGN SYSTEM TOKENS ═══════════════
val SlateDark = Color(0xFF0F172A)
val SlateDarker = Color(0xFF020617)

// Warna dasar ini dapat berganti saat mode gelap aktif. Compose akan
// menggambar ulang layar yang memakai token ini karena berupa snapshot state.
var IndigoPrimary by mutableStateOf(Color(0xFF4338CA))
    private set
var IndigoDark by mutableStateOf(Color(0xFF3730A3))
    private set
var IndigoLight by mutableStateOf(Color(0xFF6366F1))
    private set
val Emerald get() = IndigoPrimary
val EmeraldDark get() = IndigoDark
val EmeraldLight get() = IndigoLight
var Charcoal by mutableStateOf(Color(0xFF0B1C30))
    private set
var MutedSlate by mutableStateOf(Color(0xFF334155))
    private set
var SoftNeutral by mutableStateOf(Color(0xFFF8F9FF))
    private set
var CardBorder by mutableStateOf(Color(0xFFE6E7F0))
    private set
var InputFill by mutableStateOf(Color(0xFFEFF4FF))
    private set
var SurfaceWhite by mutableStateOf(Color(0xFFFFFFFF))
    private set

/**
 * Teks/ikon di atas permukaan gelap yang selalu gelap (mis. SlateBalanceCard,
 * overlay foto, dialog Midtrans). Token ini sengaja tidak berubah di mode gelap.
 */
val OnDark = Color(0xFFFFFFFF)
var ErrorRed by mutableStateOf(Color(0xFFDC2626))
    private set
var SuccessGreen by mutableStateOf(Color(0xFF059669))
    private set
var WarningOrange by mutableStateOf(Color(0xFFD97706))
    private set

/**
 * Terapkan palet terang/gelap ke token desain lama yang masih dipakai layar.
 * Dipanggil sekali setiap tema berubah, bukan pada setiap komposisi.
 */
fun applyTrifhopPalette(dark: Boolean) {
    if (dark) {
        IndigoPrimary = Color(0xFF818CF8)
        IndigoDark = Color(0xFF6366F1)
        IndigoLight = Color(0xFFA5B4FC)
        Charcoal = Color(0xFFF1F5F9)
        MutedSlate = Color(0xFF94A3B8)
        SoftNeutral = Color(0xFF0B1220)
        SurfaceWhite = Color(0xFF111827)
        CardBorder = Color(0xFF334155)
        InputFill = Color(0xFF1E293B)
        ErrorRed = Color(0xFFF87171)
        SuccessGreen = Color(0xFF34D399)
        WarningOrange = Color(0xFFFBBF24)
        ShimmerBaseLight = Color(0xFF1E293B)
        ShimmerHighlightLight = Color(0xFF334155)
    } else {
        IndigoPrimary = Color(0xFF4338CA)
        IndigoDark = Color(0xFF3730A3)
        IndigoLight = Color(0xFF6366F1)
        Charcoal = Color(0xFF0B1C30)
        MutedSlate = Color(0xFF334155)
        SoftNeutral = Color(0xFFF8F9FF)
        SurfaceWhite = Color(0xFFFFFFFF)
        CardBorder = Color(0xFFE6E7F0)
        InputFill = Color(0xFFEFF4FF)
        ErrorRed = Color(0xFFDC2626)
        SuccessGreen = Color(0xFF059669)
        WarningOrange = Color(0xFFD97706)
        ShimmerBaseLight = Color(0xFFE2E8F0)
        ShimmerHighlightLight = Color(0xFFF8FAFC)
    }
}

// ═══════════════ PRIMARY BRAND COLORS ═══════════════
val TrifhopBlue get() = IndigoPrimary
val TrifhopBlueLight get() = IndigoLight
val TrifhopBlueDark get() = IndigoDark
val TrifhopBlueVeryDark = Color(0xFF312E81)

// ═══════════════ BACKGROUND & SURFACES ═══════════════
val BackgroundDark = SlateDarker
val SurfaceDark = Color(0xFF0B1220)
val SurfaceVariantDark = SlateDark
val SurfaceElevatedDark = Color(0xFF1E293B)

val BackgroundLight get() = SoftNeutral
val SurfaceLight get() = SurfaceWhite
val SurfaceVariantLight get() = CardBorder
val SurfaceElevatedLight = Color(0xFFFFFFFF)

// ═══════════════ TEXT COLORS ═══════════════
val TextPrimaryDark = Color(0xFFF8FAFC)
val TextSecondaryDark = Color(0xFF94A3B8)
val TextTertiaryDark = Color(0xFF64748B)
val TextDisabledDark = Color(0xFF475569)

val TextPrimaryLight get() = Charcoal
val TextSecondaryLight get() = MutedSlate
val TextTertiaryLight = Color(0xFF94A3B8)
val TextDisabledLight = Color(0xFFCBD5E1)

// ═══════════════ SEMANTIC COLORS ═══════════════
val SuccessLight = Color(0xFF10B981)
val SuccessDark = Color(0xFF047857)

val ErrorLight = Color(0xFFF87171)
val ErrorDark = Color(0xFFB91C1C)

val WarningLight = Color(0xFFFBBF24)
val WarningDark = Color(0xFFB45309)

val InfoBlue = Color(0xFF2563EB)
val InfoLight = Color(0xFF60A5FA)
val InfoDark = Color(0xFF1D4ED8)

// ═══════════════ NEUTRAL PALETTE ═══════════════
val Gray50 = Color(0xFFF8FAFC)
val Gray100 = Color(0xFFF1F5F9)
val Gray200 = Color(0xFFE2E8F0)
val Gray300 = Color(0xFFCBD5E1)
val Gray400 = Color(0xFF94A3B8)
val Gray500 = Color(0xFF64748B)
val Gray600 = Color(0xFF475569)
val Gray700 = Color(0xFF334155)
val Gray800 = Color(0xFF1E293B)
val Gray900 = SlateDark

// ═══════════════ ACCENT COLORS ═══════════════
val GoldAccent = Color(0xFFF59E0B)
val PurpleAccent = Color(0xFF8B5CF6)
val TealAccent = Color(0xFF0D9488)
val PinkAccent = Color(0xFFEC4899)

// ═══════════════ OVERLAY & SHADOWS ═══════════════
val OverlayDark = Color(0x99000000)
val OverlayLight = Color(0x66000000)
val ShadowBlue = Color(0x1A4338CA)
val ShadowDark = Color(0x0F0F172A)

// ═══════════════ SHIMMER EFFECT COLORS ═══════════════
var ShimmerBaseLight by mutableStateOf(Color(0xFFE2E8F0))
    private set
var ShimmerHighlightLight by mutableStateOf(Color(0xFFF8FAFC))
    private set
val ShimmerBaseDark = Color(0xFF1E293B)
val ShimmerHighlightDark = Color(0xFF334155)

// ═══════════════ STATUS COLORS ═══════════════
val OnlineGreen get() = SuccessGreen
val OfflineGray get() = MutedSlate
val PendingYellow get() = WarningOrange
val CompletedBlue get() = IndigoPrimary

// Legacy colors for compatibility
val Primary get() = TrifhopBlue
val PrimaryVariant get() = TrifhopBlueDark
val ErrorColor get() = ErrorRed
val SuccessColor get() = SuccessGreen
val WarningColor get() = WarningOrange