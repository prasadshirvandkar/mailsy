package app.mailsy.android.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.ui.components.ListeningDot
import app.mailsy.shared.model.AppThemeMode
import app.mailsy.shared.model.RefreshInterval
import app.mailsy.shared.vm.InboxUiState

@Composable
fun SettingsScreen(
    state: InboxUiState,
    onBack: () -> Unit,
    onOpenBurners: () -> Unit,
    onAddGmailOrImap: () -> Unit,
    onSelectRefreshInterval: (RefreshInterval) -> Unit,
    onToggleBlockRemoteImages: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleRealMailTm: (Boolean) -> Unit,
) {
    val palette = LocalTidePalette.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top header: < Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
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
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Settings",
                color = palette.textPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Section 1: Connected accounts
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Connected accounts")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp)),
                ) {
                    // Row 1: Mailsy burners
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBurners)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "M",
                                color = palette.onAccent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Mailsy burners",
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ListeningDot(isConnected = state.isConnected, dotSize = 7.dp, showHalo = false)
                                Text(
                                    text = "${state.accounts.size} active, ${if (state.isConnected) "listening" else "offline"}",
                                    color = palette.textSecondary,
                                    fontSize = 13.5.sp,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    HorizontalDivider(
                        color = palette.borderSubtle,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    // Row 2: Add Gmail or IMAP
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onAddGmailOrImap)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = palette.border,
                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                    style = Stroke(
                                        width = 1.4.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                    ),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Add Gmail or IMAP",
                                color = palette.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Read a permanent inbox here too",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            // Section 2: Auto-refresh
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Auto-refresh")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RefreshInterval.entries.forEach { option ->
                        val selected = option == state.refreshInterval
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.surfaceSelected else Color.Transparent)
                                .clickable { onSelectRefreshInterval(option) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = option.label,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontSize = 14.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }

                Text(
                    text = state.refreshInterval.description,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Section 3: Privacy
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Privacy")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Block remote images",
                            color = palette.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Stops senders seeing when you open an email",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = state.blockRemoteImages,
                        onCheckedChange = onToggleBlockRemoteImages,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.surfaceRaised,
                        ),
                    )
                }
            }

            // Section 4: Theme
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("Theme")

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        ThemePreviewTile(
                            mode = mode,
                            selected = mode == state.themeMode,
                            onClick = { onSelectThemeMode(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Live mail.tm toggle + Required attribution
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Use live mail.tm server",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (state.useRealMailTm) "Connected to api.mail.tm" else "Showing sample inbox data",
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                    )
                }
                Switch(
                    checked = state.useRealMailTm,
                    onCheckedChange = onToggleRealMailTm,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.accent,
                    ),
                )
            }

            // Required mail.tm attribution
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Mail by mail.tm",
                    color = palette.textMuted,
                    fontSize = 12.5.sp,
                    modifier = Modifier
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.tm")))
                            }
                        }
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    val palette = LocalTidePalette.current
    Text(
        text = text,
        color = palette.textSecondary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun ThemePreviewTile(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTidePalette.current
    val darkBg = Color(0xFF0A0F11)
    val lightBg = Color(0xFFF6F9FA)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) palette.accent else palette.border,
                    shape = RoundedCornerShape(14.dp),
                ),
        ) {
            when (mode) {
                AppThemeMode.DARK -> {
                    Box(modifier = Modifier.fillMaxSize().background(darkBg))
                }
                AppThemeMode.LIGHT -> {
                    Box(modifier = Modifier.fillMaxSize().background(lightBg))
                }
                AppThemeMode.SYSTEM -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(darkBg))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(lightBg))
                    }
                }
            }

            // Mini lines inside preview tile
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (mode == AppThemeMode.LIGHT) Color(0xFFC5D2D6) else Color(0xFF3E4E54)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (mode == AppThemeMode.LIGHT) Color(0xFFDCE5E8) else Color(0xFF283439)),
                )
            }
        }

        Text(
            text = mode.label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
