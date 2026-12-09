package app.mailsy.android.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.shared.logic.BurnerNameGenerator
import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.vm.InboxUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurnerSwitcherSheet(
    state: InboxUiState,
    onDismiss: () -> Unit,
    onCreateBurner: (username: String, domain: MailDomain) -> Unit,
    onClearError: () -> Unit,
    onSelectBurner: (String) -> Unit,
    onDisposeBurner: (BurnerAccount) -> Unit,
    onUpdateLabel: (accountId: String, label: String?) -> Unit,
    onConnectGmailOrImap: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var username by remember { mutableStateOf("loud.heron63") }
    var selectedDomain by remember(state.domains) {
        mutableStateOf(state.domains.firstOrNull() ?: MailDomain("d1", "mailsy.app"))
    }
    var domainMenuExpanded by remember { mutableStateOf(false) }
    var editingLabelAccount by remember { mutableStateOf<BurnerAccount?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceCard,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.border),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "New burner",
                color = palette.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Split username + @domain input matching screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .background(palette.surfaceInput)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            if (state.burnerCreationError != null) onClearError()
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(palette.accentSoft),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.border),
                )

                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .background(palette.surfaceRaised)
                        .clickable { domainMenuExpanded = true }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "@${selectedDomain.domain}",
                            color = palette.textSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Choose domain",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = domainMenuExpanded,
                        onDismissRequest = { domainMenuExpanded = false },
                        containerColor = palette.surfaceRaised,
                    ) {
                        state.domains.forEach { domain ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "@${domain.domain}",
                                        color = palette.textPrimary,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                },
                                onClick = {
                                    selectedDomain = domain
                                    domainMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            state.burnerCreationError?.let { error ->
                Text(
                    text = error,
                    color = palette.destructiveText,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Random + Create buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .width(130.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceRaised)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable {
                            username = BurnerNameGenerator.generate()
                            onClearError()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Random",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent)
                        .clickable(enabled = !state.isCreatingBurner) {
                            onCreateBurner(username, selectedDomain)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (state.isCreatingBurner) "Creating..." else "Create",
                        color = palette.onAccent,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Active burners",
                color = palette.textSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                state.accounts.forEach { account ->
                    SwipeableBurnerRow(
                        account = account,
                        isActive = account.id == state.activeAccount?.id,
                        onSelect = {
                            onSelectBurner(account.id)
                            onDismiss()
                        },
                        onLongPress = { editingLabelAccount = account },
                        onDispose = { onDisposeBurner(account) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Connect Gmail or IMAP row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceInput)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onConnectGmailOrImap)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MailOutline,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Connect Gmail or IMAP",
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    editingLabelAccount?.let { account ->
        var draftLabel by remember(account.id) { mutableStateOf(account.label.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingLabelAccount = null },
            containerColor = palette.surfaceRaised,
            title = { Text("Burner label", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    placeholder = { Text("e.g. Dev trials") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateLabel(account.id, draftLabel)
                        editingLabelAccount = null
                    },
                ) {
                    Text("Save", color = palette.accentSoft)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLabelAccount = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SwipeableBurnerRow(
    account: BurnerAccount,
    isActive: Boolean,
    onSelect: () -> Unit,
    onLongPress: () -> Unit,
    onDispose: () -> Unit,
) {
    val palette = LocalTidePalette.current
    val density = LocalDensity.current
    val maxRevealPx = with(density) { 96.dp.toPx() }
    var offsetX by remember(account.id) { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        // Red Dispose action revealed on left swipe
        if (offsetX < -4f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(palette.destructiveBg)
                    .clickable {
                        offsetX = 0f
                        onDispose()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Dispose",
                        tint = palette.destructiveText,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Dispose",
                        color = palette.destructiveText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Foreground row
        Row(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .fillMaxWidth()
                .fillMaxHeight()
                .background(palette.surfaceCard)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        offsetX = (offsetX + delta).coerceIn(-maxRevealPx, 0f)
                    },
                    onDragStopped = {
                        offsetX = if (offsetX < -maxRevealPx * 0.45f) -maxRevealPx else 0f
                    },
                )
                .combinedClickable(
                    onClick = {
                        if (offsetX < 0f) {
                            offsetX = 0f
                        } else {
                            onSelect()
                        }
                    },
                    onLongClick = onLongPress,
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = account.displayLabel,
                    color = if (account.label.isNullOrBlank()) palette.textSecondary else palette.textPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = if (account.label.isNullOrBlank()) FontWeight.Normal else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = account.address,
                    color = palette.textSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (account.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.accentBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${account.unreadCount}",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active burner",
                    tint = palette.accentSoft,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
