package app.mailsy.android.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.ui.components.ListeningDot
import app.mailsy.android.ui.components.TideAvatar
import app.mailsy.android.ui.components.FloatingAddressBar
import app.mailsy.shared.model.MessageSummary
import app.mailsy.shared.vm.InboxUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: InboxUiState,
    onRefresh: () -> Unit,
    onOpenMessage: (String) -> Unit,
    onOpenSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    var copiedAddress by remember { mutableStateOf(false) }
    var copiedCodeId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedAddress) {
        if (copiedAddress) {
            delay(1800)
            copiedAddress = false
        }
    }
    LaunchedEffect(copiedCodeId) {
        if (copiedCodeId != null) {
            delay(1800)
            copiedCodeId = null
        }
    }

    val activeAddress = state.activeAccount?.address.orEmpty()
    val isEmpty = state.messages.isEmpty()

    val copyAddress = {
        if (activeAddress.isNotEmpty()) {
            clipboard.setText(AnnotatedString(activeAddress))
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            copiedAddress = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            if (isEmpty) {
                EmptyInboxContent(
                    address = activeAddress,
                    isConnected = state.isConnected,
                    copied = copiedAddress,
                    onNewBurner = onOpenSwitcher,
                    onCopyAddress = copyAddress,
                )
            } else {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val hero = state.heroCodeMessage
                    val remaining = if (hero != null) {
                        state.messages.filterNot { it.id == hero.id }
                    } else {
                        state.messages
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 104.dp),
                    ) {
                        // "Inbox" + "3 unread" header row
                        item(key = "inbox-header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 16.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Inbox",
                                    color = palette.textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (state.unreadCount > 0) {
                                    Text(
                                        text = "${state.unreadCount} unread",
                                        color = palette.textSecondary,
                                        fontSize = 13.5.sp,
                                    )
                                }
                            }
                        }

                        if (hero != null) {
                            item(key = "hero-${hero.id}") {
                                HeroCodeEmailCard(
                                    message = hero,
                                    copied = copiedCodeId == hero.id,
                                    onOpen = { onOpenMessage(hero.id) },
                                    onCopyCode = {
                                        hero.detectedCode?.let { code ->
                                            clipboard.setText(AnnotatedString(code.raw))
                                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                            copiedCodeId = hero.id
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 14.dp)
                                        .padding(bottom = 12.dp),
                                )
                            }
                        }

                        items(remaining, key = { it.id }) { msg ->
                            InboxEmailRow(
                                message = msg,
                                onClick = { onOpenMessage(msg.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingAddressBar(
            address = activeAddress,
            unreadCount = state.unreadCount,
            isConnected = state.isConnected,
            showCopyButton = !isEmpty,
            copied = copiedAddress,
            onOpenSwitcher = onOpenSwitcher,
            onCopyAddress = copyAddress,
            onOpenSettings = onOpenSettings,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}

@Composable
private fun HeroCodeEmailCard(
    message: MessageSummary,
    copied: Boolean,
    onOpen: () -> Unit,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTidePalette.current
    val pillBg by animateColorAsState(
        targetValue = if (copied) palette.live else palette.surfaceRaised,
        label = "hero-pill-bg",
    )
    val pillContent by animateColorAsState(
        targetValue = if (copied) palette.onLive else palette.textPrimary,
        label = "hero-pill-fg",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        TideAvatar(address = message.from, size = 42.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message.from.name,
                    color = palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!message.seen) {
                    Spacer(modifier = Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.unreadDot),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = message.receivedAtLabel,
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                )
            }

            Text(
                text = message.subject,
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = message.preview,
                color = palette.textSecondary,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            message.detectedCode?.let { code ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(
                            width = 1.dp,
                            color = if (copied) palette.live else palette.border,
                            shape = CircleShape,
                        )
                        .clickable(onClick = onCopyCode)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (copied) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Copied",
                            tint = pillContent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Copied",
                            color = pillContent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Text(
                            text = "Copy",
                            color = pillContent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = code.formatted,
                            color = pillContent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxEmailRow(
    message: MessageSummary,
    onClick: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val primaryTextColor = if (message.seen) palette.textRead else palette.textPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        TideAvatar(address = message.from, size = 42.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message.from.name,
                    color = primaryTextColor,
                    fontSize = 15.5.sp,
                    fontWeight = if (message.seen) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!message.seen) {
                    Spacer(modifier = Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.unreadDot),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = message.receivedAtLabel,
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                )
            }

            Text(
                text = message.subject,
                color = primaryTextColor,
                fontSize = 14.5.sp,
                fontWeight = if (message.seen) FontWeight.Normal else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = message.preview,
                color = palette.textSecondary,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyInboxContent(
    address: String,
    isConnected: Boolean,
    copied: Boolean,
    onNewBurner: () -> Unit,
    onCopyAddress: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val copyBg by animateColorAsState(
        targetValue = if (copied) palette.live else palette.accent,
        label = "empty-copy-bg",
    )
    val copyFg by animateColorAsState(
        targetValue = if (copied) palette.onLive else palette.onAccent,
        label = "empty-copy-fg",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            // Room for the floating address bar.
            .padding(bottom = 76.dp)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        // Concentric rings with pulsing mint dot
        Box(
            modifier = Modifier.size(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ringColor = palette.border
                drawCircle(color = ringColor, radius = size.minDimension * 0.48f, style = Stroke(width = 1.dp.toPx()))
                drawCircle(color = ringColor, radius = size.minDimension * 0.34f, style = Stroke(width = 1.dp.toPx()))
                drawCircle(color = ringColor.copy(alpha = 0.7f), radius = size.minDimension * 0.27f, style = Stroke(width = 1.dp.toPx()))
            }
            ListeningDot(isConnected = isConnected, dotSize = 10.dp, showHalo = false)
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Inbox is quiet",
            color = palette.textPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isConnected) "Listening for incoming mail" else "Offline — pull down to retry",
            color = palette.textSecondary,
            fontSize = 14.5.sp,
        )

        Spacer(modifier = Modifier.weight(1.25f))

        // Full address above bottom buttons
        val localPart = address.substringBefore("@")
        val domainPart = if (address.contains("@")) "@${address.substringAfter("@")}" else ""
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = palette.textPrimary, fontWeight = FontWeight.SemiBold)) {
                    append(localPart)
                }
                withStyle(SpanStyle(color = palette.textSecondary, fontWeight = FontWeight.Normal)) {
                    append(domainPart)
                }
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 16.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        // "+ New" and "Copy address" row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .width(114.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .clickable(onClick = onNewBurner),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New",
                    color = palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(copyBg)
                    .clickable(onClick = onCopyAddress),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (copied) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = copyFg,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copied",
                        color = copyFg,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text(
                        text = "Copy address",
                        color = copyFg,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
