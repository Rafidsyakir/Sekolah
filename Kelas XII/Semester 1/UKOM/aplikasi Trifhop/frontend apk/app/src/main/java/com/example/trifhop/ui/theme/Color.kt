package com.example.trifhop.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Trifhop "Obsidian Thrift & Bids" design system.
 *
 * Shared source of truth with the Laravel admin studio:
 * - Dark canvas     : #051424
 * - Panel           : #0B1A2A / #122131
 * - Lavender accent : #CEBDFF (primary actions and active navigation)
 * - Mint accent     : #45DFA4 (success, live stock, primary CTA)
 * - Amber / rose    : auction urgency and destructive states
 * - Light canvas    : #F4F7FB with white panels and deep violet actions
 *
 * Legacy names (Emerald, IndigoPrimary, TrifhopBlue, ...) are kept as
 * compatibility aliases so every existing screen follows the new palette.
 */

// ═══════════════ OBSIDIAN REFERENCE PALETTE ═══════════════
val ObsidianBg = Color(0xFF051424)
val ObsidianPanel = Color(0xFF0B1A2A)
val ObsidianPanel2 = Color(0xFF122131)
val ObsidianPanel3 = Color(0xFF1C2B3C)
val ObsidianLine = Color(0xFF213348)
val ObsidianText = Color(0xFFF2F7FF)
val ObsidianMuted = Color(0xFF8AA0B8)
val ObsidianLavender = Color(0xFFCEBDFF)
val ObsidianViolet = Color(0xFFA78BFA)
val ObsidianMint = Color(0xFF45DFA4)
val ObsidianAmber = Color(0xFFF9BD22)
val ObsidianRose = Color(0xFFFFB4AB)

val StudioCanvasLight = Color(0xFFF4F7FB)
val StudioPanelLight = Color(0xFFFFFFFF)
val StudioPanel2Light = Color(0xFFEEF3F9)
val StudioLineLight = Color(0xFFDDE5F0)
val StudioTextLight = Color(0xFF101828)
val StudioMutedLight = Color(0xFF667085)
val StudioVioletLight = Color(0xFF5B3DF0)
val StudioLavenderLight = Color(0xFFEDE7FF)
val StudioMintLight = Color(0xFF087A59)
val StudioAmberLight = Color(0xFF9A6700)
val StudioRoseLight = Color(0xFFC01048)

// ═══════════════ DESIGN SYSTEM TOKENS ═══════════════
val SlateDark = ObsidianBg
val SlateDarker = Color(0xFF010F1F)

// These state-backed tokens are repainted whenever light/dark changes.
var IndigoPrimary by mutableStateOf(ObsidianLavender)
    private set
var IndigoDark by mutableStateOf(ObsidianViolet)
    private set
var IndigoLight by mutableStateOf(Color(0xFFE8DDFF))
    private set
val Emerald get() = IndigoPrimary
val EmeraldDark get() = IndigoDark
val EmeraldLight get() = IndigoLight

var Charcoal by mutableStateOf(ObsidianText)
    private set
var MutedSlate by mutableStateOf(ObsidianMuted)
    private set
var SoftNeutral by mutableStateOf(ObsidianBg)
    private set
var CardBorder by mutableStateOf(ObsidianLine)
    private set
var InputFill by mutableStateOf(ObsidianPanel2)
    private set
var SurfaceWhite by mutableStateOf(ObsidianPanel)
    private set

/** Text and icons placed on intentionally dark artwork (never inverted). */
val OnDark = Color(0xFFFFFFFF)

/** Accents for dark promotional panels that stay dark in both themes. */
val StudioMintOnDark = ObsidianMint
val StudioLavenderOnDark = ObsidianLavender
val StudioAmberOnDark = ObsidianAmber
val OnLight = StudioTextLight

var ErrorRed by mutableStateOf(ObsidianRose)
    private set
var SuccessGreen by mutableStateOf(ObsidianMint)
    private set
var WarningOrange by mutableStateOf(ObsidianAmber)
    private set

/** Mint CTA / live accent that adapts to the current theme. */
var AccentMint by mutableStateOf(ObsidianMint)
    private set

/**
 * Apply the Obsidian palette to the legacy tokens. Called once per theme
 * change so screens built with the old tokens stay visually consistent.
 */
fun applyTrifhopPalette(dark: Boolean) {
    if (dark) {
        IndigoPrimary = ObsidianLavender
        IndigoDark = ObsidianViolet
        IndigoLight = Color(0xFFE8DDFF)
        Charcoal = ObsidianText
        MutedSlate = ObsidianMuted
        SoftNeutral = ObsidianBg
        SurfaceWhite = ObsidianPanel
        CardBorder = ObsidianLine
        InputFill = ObsidianPanel2
        ErrorRed = ObsidianRose
        SuccessGreen = ObsidianMint
        WarningOrange = ObsidianAmber
        AccentMint = ObsidianMint
        ShimmerBaseLight = Color(0xFF122131)
        ShimmerHighlightLight = Color(0xFF1C2B3C)
    } else {
        IndigoPrimary = StudioVioletLight
        IndigoDark = Color(0xFF4A2ED0)
        IndigoLight = Color(0xFF7C5CFA)
        Charcoal = StudioTextLight
        MutedSlate = StudioMutedLight
        SoftNeutral = StudioCanvasLight
        SurfaceWhite = StudioPanelLight
        CardBorder = StudioLineLight
        InputFill = StudioPanel2Light
        ErrorRed = StudioRoseLight
        SuccessGreen = StudioMintLight
        WarningOrange = StudioAmberLight
        AccentMint = StudioMintLight
        ShimmerBaseLight = Color(0xFFE2E8F0)
        ShimmerHighlightLight = Color(0xFFF8FAFC)
    }
}

// ═══════════════ PRIMARY BRAND COLORS ═══════════════
val TrifhopBlue get() = IndigoPrimary
val TrifhopBlueLight get() = IndigoLight
val TrifhopBlueDark get() = IndigoDark
val TrifhopBlueVeryDark = ObsidianBg

/** Mint is reserved for primary CTAs, success and live signals. */
val TrifhopLime get() = AccentMint
val TrifhopLimeSoft get() = AccentMint.copy(alpha = 0.14f)

/** Deliberately dark promotional surface in both themes. */
val TrifhopForest = ObsidianPanel
val TrifhopForestLight = ObsidianPanel3
val TrifhopPeach = Color(0xFFF8D8B9)
val TrifhopCream = Color(0xFFF7F4EC)

// ═══════════════ BACKGROUND & SURFACES ═══════════════
val BackgroundDark = ObsidianBg
val SurfaceDark = ObsidianPanel
val SurfaceVariantDark = ObsidianPanel3
val SurfaceElevatedDark = ObsidianPanel2

val BackgroundLight get() = SoftNeutral
val SurfaceLight get() = SurfaceWhite
val SurfaceVariantLight get() = CardBorder
val SurfaceElevatedLight = StudioPanelLight

// ═══════════════ TEXT COLORS ═══════════════
val TextPrimaryDark = ObsidianText
val TextSecondaryDark = ObsidianMuted
val TextTertiaryDark = Color(0xFF647C96)
val TextDisabledDark = Color(0xFF40566D)

val TextPrimaryLight get() = Charcoal
val TextSecondaryLight get() = MutedSlate
val TextTertiaryLight = Color(0xFF98A2B3)
val TextDisabledLight = Color(0xFFCBD5E1)

// ═══════════════ SEMANTIC COLORS ═══════════════
val SuccessLight = StudioMintLight
val SuccessDark = ObsidianMint

val ErrorLight = StudioRoseLight
val ErrorDark = Color(0xFFB4234A)

val WarningLight = StudioAmberLight
val WarningDark = Color(0xFFB27A00)

val InfoBlue get() = IndigoPrimary
val InfoLight get() = IndigoLight
val InfoDark get() = IndigoDark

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
val GoldAccent = ObsidianAmber
val PurpleAccent = ObsidianViolet
val TealAccent = ObsidianMint
val PinkAccent = Color(0xFFEC4899)

// ═══════════════ OVERLAY & SHADOWS ═══════════════
val OverlayDark = Color(0xB3000000)
val OverlayLight = Color(0x66000000)
val ShadowBlue = Color(0x335B3DF0)
val ShadowDark = Color(0x26000000)

// ═══════════════ SHIMMER EFFECT COLORS ═══════════════
var ShimmerBaseLight by mutableStateOf(Color(0xFFE2E8F0))
    private set
var ShimmerHighlightLight by mutableStateOf(Color(0xFFF8FAFC))
    private set
val ShimmerBaseDark = Color(0xFF122131)
val ShimmerHighlightDark = Color(0xFF1C2B3C)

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