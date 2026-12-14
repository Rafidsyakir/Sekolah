package com.example.trifhop.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trifhop.ui.theme.AccentMint
import com.example.trifhop.ui.theme.OnDark
import com.example.trifhop.ui.theme.SurfaceWhite
import com.example.trifhop.ui.theme.TrifhopForest
import com.example.trifhop.ui.theme.CardBorder
import com.example.trifhop.ui.theme.Charcoal
import com.example.trifhop.ui.theme.Emerald
import com.example.trifhop.ui.theme.ErrorRed
import com.example.trifhop.ui.theme.IndigoPrimary
import com.example.trifhop.ui.theme.InputFill
import com.example.trifhop.ui.theme.MutedSlate
import com.example.trifhop.ui.theme.SoftNeutral
import com.example.trifhop.ui.theme.StudioMintOnDark
import com.example.trifhop.ui.theme.SuccessGreen
import com.example.trifhop.ui.theme.WarningOrange

/**
 * 8dp-grid spacing tokens used across the new screens.
 */
object TrifhopDimens {
    val screenPadding = 16.dp
    val cardGap = 16.dp
    val sectionGap = 24.dp
    val cardRadius = 16.dp
    val inputRadius = 12.dp
    val cardElevation = 2.dp
}

/**
 * Animated segmented rail used for secondary navigation.
 * Selected state uses the lavender/violet primary with a soft press response.
 */
@Composable
fun StudioTabRail(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = selectedIndex == index
            val interaction = remember { MutableInteractionSource() }
            val background by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.surface,
                animationSpec = androidx.compose.animation.core.tween(220),
                label = "tab_rail_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.onPrimary
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = androidx.compose.animation.core.tween(220),
                label = "tab_rail_content"
            )
            Box(
                modifier = Modifier
                    .pressScale(interaction, pressedScale = 0.95f)
                    .clip(RoundedCornerShape(50))
                    .background(background)
                    .border(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        RoundedCornerShape(50)
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current
                    ) { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = label,
                    color = contentColor,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Obsidian top bar used by every inner screen.
 * It replaces the stock Material [TopAppBar] with the same flat, hairline
 * header language as the admin studio while keeping every existing title,
 * navigation icon and action slot intact.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrifhopTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 62.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navigationIcon()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                title()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            thickness = 1.dp
        )
    }
}

@Composable
fun StudioEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AccentMint
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.35.sp
    )
}

@Composable
fun TrifhopCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (pressed && onClick != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.48f) else CardBorder,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "card_border"
    )

    val base = modifier
        .fillMaxWidth()
        .pressScale(interaction, pressedScale = 0.985f)
        .background(SurfaceWhite, RoundedCornerShape(TrifhopDimens.cardRadius))
        .border(1.dp, borderColor, RoundedCornerShape(TrifhopDimens.cardRadius))

    val clickableModifier = if (onClick != null) {
        base.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        base
    }
    Column(
        modifier = clickableModifier.padding(padding),
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Charcoal,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.2).sp
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

@Composable
fun TrifhopPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        targetValue = if (selected) IndigoPrimary else SurfaceWhite,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) IndigoPrimary else CardBorder,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "pill_border"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MutedSlate,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "pill_text"
    )

    Box(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.96f)
            .background(color = background, shape = RoundedCornerShape(50))
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = labelColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrifhopTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 13.sp) },
        placeholder = {
            if (placeholder.isNotBlank()) {
                Text(placeholder, color = MutedSlate, fontSize = 13.sp)
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = MutedSlate,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        isError = isError,
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let {
            {
                Text(it, fontSize = 11.sp, color = if (isError) MaterialTheme.colorScheme.error else MutedSlate)
            }
        },
        shape = RoundedCornerShape(TrifhopDimens.inputRadius),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = InputFill,
            unfocusedContainerColor = InputFill,
            disabledContainerColor = InputFill.copy(alpha = 0.6f),
            errorContainerColor = InputFill,
            focusedBorderColor = Emerald,
            unfocusedBorderColor = CardBorder,
            disabledBorderColor = CardBorder.copy(alpha = 0.5f),
            errorBorderColor = MaterialTheme.colorScheme.error,
            focusedLabelColor = Emerald,
            unfocusedLabelColor = MutedSlate,
            cursorColor = Emerald,
            focusedTextColor = Charcoal,
            unfocusedTextColor = Charcoal,
            errorTextColor = Charcoal
        )
    )
}

@Composable
fun TrifhopPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = AccentMint
) {
    val contentColor = if (containerColor == AccentMint) {
        MaterialTheme.colorScheme.onSecondary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pressScale(interaction, pressedScale = 0.985f),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(TrifhopDimens.inputRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.55f),
            disabledContentColor = contentColor.copy(alpha = 0.9f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        interactionSource = interaction
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
            Text("Memproses...", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        } else {
            Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun ModerationStatusChip(status: String) {
    val (bg, fg, label) = when (status.lowercase()) {
        "pending_review" -> Triple(WarningOrange.copy(alpha = 0.15f), WarningOrange, "Menunggu tinjauan")
        "approved" -> Triple(SuccessGreen.copy(alpha = 0.14f), SuccessGreen, "Disetujui")
        "rejected" -> Triple(ErrorRed.copy(alpha = 0.12f), ErrorRed, "Ditolak")
        else -> Triple(SoftNeutral, MutedSlate, status)
    }

    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MiniStatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(7.dp)
            .background(color, CircleShape)
    )
}

@Composable
fun TrifhopEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(SoftNeutral, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = Charcoal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            color = MutedSlate,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentMint,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Text(actionText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SurfaceDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(CardBorder)
    )
}

@Composable
fun SlateBalanceCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = TrifhopForest,
                shape = RoundedCornerShape(20.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        Text(
            label.uppercase(),
            color = StudioMintOnDark,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.3.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(amount, color = OnDark, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp)
        Spacer(Modifier.height(16.dp))
        content()
    }
}
