package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ChatSession
import com.example.data.UserProfile
import com.example.data.VOICE_CHARACTERS
import com.example.ui.theme.ZiaraxTheme

@Composable
fun ZiaraxDrawerContent(
    chats: List<ChatSession>,
    activeChatId: String?,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onProfile: () -> Unit,
    onSwitchAccount: () -> Unit,
    onCustomize: () -> Unit,
    onSettings: () -> Unit,
    onReplayIntro: () -> Unit,
    onOpenChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
) {
    val palette = ZiaraxTheme.palette

    ModalDrawerSheet(
        drawerContainerColor = palette.bgCard,
        drawerContentColor = palette.textPrimary,
        modifier = Modifier.width(300.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Settings & Menu",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("drawer_close_button"),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Close menu", tint = palette.textPrimary)
            }
        }
        HorizontalDivider(color = palette.border)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                DrawerRow(Icons.Outlined.Edit, "New chat", "drawer_new_chat", onNewChat)
                DrawerRow(Icons.Outlined.PersonOutline, "Account & Profile", "drawer_profile", onProfile)
                DrawerRow(Icons.Outlined.SwapHoriz, "Switch Google account", "drawer_switch_account", onSwitchAccount)
                DrawerRow(Icons.Outlined.AutoAwesome, "Customization & Voices", "drawer_customize", onCustomize)
                DrawerRow(Icons.Outlined.Settings, "Settings", "drawer_settings", onSettings)
                DrawerRow(Icons.Outlined.PlayCircleOutline, "Replay Ziarax intro", "drawer_replay_intro", onReplayIntro)
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = palette.border)
                Text(
                    text = "CHAT HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            if (chats.isEmpty()) {
                item {
                    Text(
                        text = "No chats yet — start a conversation!",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            } else {
                items(chats, key = { it.id }) { chat ->
                    val isSelected = chat.id == activeChatId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) palette.accentSoft else Color.Transparent)
                            .clickable { onOpenChat(chat.id) }
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = if (isSelected) palette.accentText else palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = chat.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) palette.accentText else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDeleteChat(chat.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete chat",
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwitchAccountSheet(
    profile: UserProfile,
    email: String?,
    onDismiss: () -> Unit,
    onSignOutAndSwitch: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgCard,
        contentColor = palette.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Account",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.bgSurface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ziarax_logo),
                    contentDescription = "Account avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.dp, palette.border, CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = email ?: profile.handle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Active account",
                    tint = palette.accent,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSignOutAndSwitch)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .testTag("switch_account_signout_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(palette.accentSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = "Sign out", tint = palette.accentText)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Sign out / Switch Google account",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Choose another Google account on next sign-in",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (ttsEnabled: Boolean, autoCanvas: Boolean, voiceCharId: String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val palette = ZiaraxTheme.palette
    var ttsEnabled by remember(profile.ttsEnabled) { mutableStateOf(profile.ttsEnabled) }
    var autoCanvas by remember(profile.autoCanvas) { mutableStateOf(profile.autoCanvas) }
    var voiceCharId by remember(profile.voiceCharId) { mutableStateOf(profile.voiceCharId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.bgCard,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.border, RoundedCornerShape(26.dp)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Settings", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                Text(
                    text = "AI runs securely via Firebase AI Logic — no API key needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Voice Character", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VOICE_CHARACTERS.take(3).forEach { vc ->
                            val selected = voiceCharId == vc.id
                            Surface(
                                onClick = { voiceCharId = vc.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accentSoft else palette.bgSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = vc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.accentText else palette.textPrimary,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VOICE_CHARACTERS.drop(3).forEach { vc ->
                            val selected = voiceCharId == vc.id
                            Surface(
                                onClick = { voiceCharId = vc.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accentSoft else palette.bgSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = vc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.accentText else palette.textPrimary,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Spoken voice replies", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Switch(checked = ttsEnabled, onCheckedChange = { ttsEnabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Stream code into Canvas", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Switch(checked = autoCanvas, onCheckedChange = { autoCanvas = it })
                }

                HorizontalDivider(color = palette.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("settings_clear_history_button"),
                    ) {
                        Text("Clear history", color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onSave(ttsEnabled, autoCanvas, voiceCharId) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.testTag("settings_save_button"),
                    ) {
                        Text("Save", color = if (palette.isLight || palette.accent != Color(0xFFE8B948)) Color.White else Color.Black)
                    }
                }
            }
        }
    }
}
