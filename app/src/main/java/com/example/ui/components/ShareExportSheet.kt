package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExportFolder
import com.example.data.local.AudioClipEntity
import com.example.export.AudioExportManager
import com.example.export.ShareTarget
import com.example.ui.theme.MailAmber
import com.example.ui.theme.MessagesTeal
import com.example.ui.theme.SignalBlue
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareExportSheet(
    clip: AudioClipEntity,
    defaultFolder: ExportFolder,
    includeCaption: Boolean,
    isExporting: Boolean,
    installedTargets: Set<ShareTarget>,
    onToggleIncludeCaption: (Boolean) -> Unit,
    onDownload: (ExportFolder) -> Unit,
    onSaveAs: () -> Unit,
    onShareTarget: (ShareTarget) -> Unit,
    onCopyText: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Export & Share MP3",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_share_sheet"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close share options")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // File metadata summary card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clip.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${clip.targetLanguage} • ${AudioExportManager.formatDuration(clip.durationMs)} • ${AudioExportManager.formatFileSize(clip.fileSizeBytes)} • ${clip.bitrateKbps} kbps MP3",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = clip.fileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (clip.savedToDevicePath != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Saved to ${clip.savedToDevicePath}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Download & Save As buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onDownload(defaultFolder) },
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("sheet_download_mp3_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSecondary,
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download MP3")
                    }
                }
                OutlinedButton(
                    onClick = onSaveAs,
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("sheet_save_as_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save As…")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Direct Messaging Share",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Row 1: WhatsApp, Telegram, Signal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MessagingShareTile(
                    label = "WhatsApp",
                    icon = Icons.Rounded.Chat,
                    badgeColor = WhatsAppGreen,
                    isAvailable = installedTargets.contains(ShareTarget.WHATSAPP),
                    onClick = { onShareTarget(ShareTarget.WHATSAPP) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_whatsapp_tile"),
                )
                MessagingShareTile(
                    label = "Telegram",
                    icon = Icons.Rounded.Send,
                    badgeColor = TelegramBlue,
                    isAvailable = installedTargets.contains(ShareTarget.TELEGRAM),
                    onClick = { onShareTarget(ShareTarget.TELEGRAM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_telegram_tile"),
                )
                MessagingShareTile(
                    label = "Signal",
                    icon = Icons.Rounded.Lock,
                    badgeColor = SignalBlue,
                    isAvailable = installedTargets.contains(ShareTarget.SIGNAL),
                    onClick = { onShareTarget(ShareTarget.SIGNAL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_signal_tile"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 2: Messages, Email, More Apps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MessagingShareTile(
                    label = "Messages",
                    icon = Icons.Rounded.Sms,
                    badgeColor = MessagesTeal,
                    isAvailable = true,
                    onClick = { onShareTarget(ShareTarget.MESSAGES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_messages_tile"),
                )
                MessagingShareTile(
                    label = "Email",
                    icon = Icons.Rounded.Email,
                    badgeColor = MailAmber,
                    isAvailable = true,
                    onClick = { onShareTarget(ShareTarget.EMAIL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_email_tile"),
                )
                MessagingShareTile(
                    label = "More Apps",
                    icon = Icons.Rounded.MoreHoriz,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    isAvailable = true,
                    onClick = { onShareTarget(ShareTarget.MORE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_more_tile"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Caption toggle + Copy text row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Attach script caption",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Include spoken text along with MP3",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = includeCaption,
                        onCheckedChange = onToggleIncludeCaption,
                        modifier = Modifier.testTag("toggle_include_caption"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onCopyText,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_copy_text_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Copy Spoken Script")
            }
        }
    }
}

@Composable
fun MessagingShareTile(
    label: String,
    icon: ImageVector,
    badgeColor: Color,
    isAvailable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = if (isAvailable) 0.14f else 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Share via $label",
                    tint = if (isAvailable) badgeColor else badgeColor.copy(alpha = 0.65f),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isAvailable) "Ready" else "Via Share",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
