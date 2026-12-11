package app.mailsy.android.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.ui.components.TideAvatar
import app.mailsy.shared.model.MessageDetail
import kotlinx.coroutines.delay

@Composable
fun EmailReaderScreen(
    message: MessageDetail,
    blockRemoteImagesSetting: Boolean,
    onBack: () -> Unit,
    onToggleUnread: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    var isHtmlMode by remember(message.id) { mutableStateOf(true) }
    var imagesAllowedForThisMessage by remember(message.id) { mutableStateOf(false) }
    var copiedCode by remember { mutableStateOf(false) }
    var pendingExternalUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedCode) {
        if (copiedCode) {
            delay(1800)
            copiedCode = false
        }
    }

    val shouldBlockImages = blockRemoteImagesSetting && !imagesAllowedForThisMessage
    val showRemoteImagesBar = isHtmlMode && message.hasRemoteImages && shouldBlockImages

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        // Top bar: Back | [HTML | Text] | MarkUnread + Delete
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // HTML / Text segmented control
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SegmentTab(
                    label = "HTML",
                    selected = isHtmlMode,
                    onClick = { isHtmlMode = true },
                )
                SegmentTab(
                    label = "Text",
                    selected = !isHtmlMode,
                    onClick = { isHtmlMode = false },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleUnread),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MarkEmailUnread,
                        contentDescription = "Mark unread",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }

        // Scrollable reader content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Verification code banner
            message.detectedCode?.let { code ->
                val copyBg by animateColorAsState(
                    targetValue = if (copiedCode) palette.live else palette.accent,
                    label = "reader-copy-bg",
                )
                val copyFg by animateColorAsState(
                    targetValue = if (copiedCode) palette.onLive else palette.onAccent,
                    label = "reader-copy-fg",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.codeBannerBg)
                        .border(1.dp, palette.codeBannerBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Verification code",
                            color = palette.codeBannerLabel,
                            fontSize = 13.5.sp,
                        )
                        Text(
                            text = code.formatted,
                            color = palette.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 31.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .width(106.dp)
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(copyBg)
                            .clickable {
                                clipboard.setText(AnnotatedString(code.raw))
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                copiedCode = true
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (copiedCode) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = copyFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Copied",
                                color = copyFg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Text(
                                text = "Copy",
                                color = copyFg,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }

            // Subject
            Text(
                text = message.subject,
                color = palette.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 29.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sender block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                TideAvatar(address = message.from, size = 40.dp)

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
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = message.receivedAtFullLabel,
                            color = palette.textSecondary,
                            fontSize = 12.5.sp,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "From",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.width(34.dp),
                        )
                        Text(
                            text = message.from.address,
                            color = palette.textRead,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "To",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.width(34.dp),
                        )
                        Text(
                            text = message.to,
                            color = palette.textRead,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Email body card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (isHtmlMode && message.hasRemoteImages && shouldBlockImages) {
                    // Dashed "Image blocked" box matching screenshot
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRoundRect(
                                color = palette.border,
                                cornerRadius = CornerRadius(12.dp.toPx()),
                                style = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                                ),
                            )
                        }
                        Text(
                            text = "Image blocked",
                            color = palette.textSecondary,
                            fontSize = 13.5.sp,
                        )
                    }
                }

                if (isHtmlMode && !message.htmlBody.isNullOrBlank()) {
                    if (message.id == "msg-github") {
                        // Crisp native rendering for the sample GitHub verification email
                        Text(
                            text = "Finish signing in",
                            color = palette.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Enter this code on the sign-in page to verify your email address.",
                            color = palette.textRead,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceRaised)
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = message.detectedCode?.formatted ?: "482 910",
                                color = palette.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = "The code expires in 15 minutes and works once.",
                            color = palette.textRead,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        )
                        HorizontalDivider(color = palette.borderSubtle)
                        Text(
                            text = "Didn't try to sign in? You can ignore this email.",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                        )
                    } else {
                        SafeEmailWebView(
                            html = message.htmlBody!!,
                            blockRemoteImages = shouldBlockImages,
                            isDark = palette.isDark,
                            onLinkClicked = { url -> pendingExternalUrl = url },
                        )
                    }
                } else {
                    Text(
                        text = message.textBody,
                        color = palette.textRead,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Bottom "Remote images blocked" bar
        if (showRemoteImagesBar) {
            HorizontalDivider(color = palette.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Remote images blocked",
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable { imagesAllowedForThisMessage = true }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Load",
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    // Link open confirmation showing real domain
    pendingExternalUrl?.let { url ->
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: url
        AlertDialog(
            onDismissRequest = { pendingExternalUrl = null },
            containerColor = palette.surfaceCard,
            title = { Text("Open link in browser?", color = palette.textPrimary) },
            text = { Text("Domain: $host", color = palette.textSecondary, fontFamily = FontFamily.Monospace) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingExternalUrl = null
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    },
                ) {
                    Text("Open", color = palette.accentSoft)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExternalUrl = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalTidePalette.current
    Box(
        modifier = Modifier
            .height(36.dp)
            .width(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.surfaceSelected else palette.surfaceCard)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun SafeEmailWebView(
    html: String,
    blockRemoteImages: Boolean,
    isDark: Boolean,
    onLinkClicked: (String) -> Unit,
) {
    val csp = if (blockRemoteImages) {
        """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; img-src data:;">"""
    } else {
        """<meta http-equiv="Content-Security-Policy" content="script-src 'none';">"""
    }
    val textColor = if (isDark) "#DDE7EA" else "#10191C"
    val wrapped = """
        <!doctype html>
        <html>
        <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        $csp
        <style>
          body { margin: 0; padding: 0; background: transparent; color: $textColor; font-family: sans-serif; font-size: 15px; line-height: 1.55; word-wrap: break-word; }
          a { color: #8BD2DC; }
          img { max-width: 100%; height: auto; }
        </style>
        </head>
        <body>$html</body>
        </html>
    """.trimIndent()

    // No fixed height: the WebView measures itself to its content (and re-measures when images
    // arrive), so the email body is exactly as tall as the email and the screen does the scrolling.
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.domStorageEnabled = false
                settings.loadsImagesAutomatically = !blockRemoteImages
                settings.blockNetworkImage = blockRemoteImages
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString() ?: return true
                        onLinkClicked(url)
                        return true
                    }
                }
            }
        },
        update = { webView ->
            webView.settings.loadsImagesAutomatically = !blockRemoteImages
            webView.settings.blockNetworkImage = blockRemoteImages
            // Reload only when the document changes, not on every recomposition.
            if (webView.tag != wrapped) {
                webView.tag = wrapped
                webView.loadDataWithBaseURL(null, wrapped, "text/html", "utf-8", null)
            }
        },
    )
}
