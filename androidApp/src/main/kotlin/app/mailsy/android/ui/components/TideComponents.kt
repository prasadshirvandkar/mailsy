package app.mailsy.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.theme.TideAvatarColors
import app.mailsy.shared.model.MailAddress

@Composable
fun TideAvatar(
    address: MailAddress,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTidePalette.current
    val bg = TideAvatarColors.forDomain(address.domain)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = address.initial,
            color = palette.avatarInk,
            fontSize = (size.value * 0.43f).sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun ListeningDot(
    isConnected: Boolean,
    dotSize: Dp = 7.dp,
    showHalo: Boolean = true,
) {
    val palette = LocalTidePalette.current
    val infinite = rememberInfiniteTransition(label = "listening-pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse-alpha",
    )

    val dotColor = if (isConnected) palette.live else palette.textMuted
    val alpha = if (isConnected) pulseAlpha else 1f

    if (showHalo) {
        Box(
            modifier = Modifier
                .size(dotSize + 11.dp)
                .clip(CircleShape)
                .background(if (isConnected) palette.liveRingBg else palette.surfaceRaised),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(dotSize)
                .alpha(alpha)
                .clip(CircleShape)
                .background(dotColor),
        )
    }
}

/**
 * Floating address bar pinned above the navigation bar, like a tab bar: the burner pill opens
 * the switcher, then copy (only when there's mail to show) and settings as round buttons.
 */
@Composable
fun FloatingAddressBar(
    address: String,
    unreadCount: Int,
    isConnected: Boolean,
    showCopyButton: Boolean,
    copied: Boolean,
    onOpenSwitcher: () -> Unit,
    onCopyAddress: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTidePalette.current
    val copyBg by animateColorAsState(
        targetValue = if (copied) palette.live else palette.accent,
        label = "copy-bg",
    )
    val copyIconTint by animateColorAsState(
        targetValue = if (copied) palette.onLive else palette.onAccent,
        label = "copy-tint",
    )
    val barShadow = Modifier.shadow(elevation = 14.dp, shape = CircleShape, clip = false)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Address selector pill
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .then(barShadow)
                .clip(CircleShape)
                .background(palette.surfaceRaised)
                .border(1.dp, palette.border, CircleShape)
                .clickable(onClick = onOpenSwitcher)
                .padding(start = 16.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ListeningDot(isConnected = isConnected, dotSize = 7.dp, showHalo = true)

            Text(
                text = if (isConnected) address else "Offline · $address",
                color = palette.textPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (unreadCount > 0 && showCopyButton) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(palette.accentBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$unreadCount",
                        color = palette.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Switch burner",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }

        if (showCopyButton) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .then(barShadow)
                    .clip(CircleShape)
                    .background(copyBg)
                    .clickable(onClick = onCopyAddress),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                    contentDescription = if (copied) "Address copied" else "Copy address",
                    tint = copyIconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .then(barShadow)
                .clip(CircleShape)
                .background(palette.surfaceRaised)
                .border(1.dp, palette.border, CircleShape)
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Settings",
                tint = palette.textPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotAvailableYetSheet(
    onDismiss: () -> Unit,
) {
    val palette = LocalTidePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surfaceCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Not available yet",
                color = palette.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Gmail and IMAP support is planned for a future release. Version 1 focuses on fast disposable burners.",
                color = palette.textSecondary,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accent)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Got it",
                    color = palette.onAccent,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
