package moe.okay.hermes_master.feature.chat.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesMorphSendStopButton
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesMotion
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.ComposerAttachment
import moe.okay.hermes_master.core.model.SlashCommandItem
import moe.okay.hermes_master.feature.chat.EditingMessageTarget
import moe.okay.hermes_master.feature.chat.SlashCommandHelper

@Composable
fun ChatComposerBar(
    textFieldState: TextFieldState,
    isStreaming: Boolean,
    showSlashPalette: Boolean,
    slashSuggestions: List<SlashCommandItem>,
    onToggleSlashPalette: () -> Unit,
    onDismissSlashPalette: () -> Unit,
    onSend: (String) -> Unit,
    onSteer: (String) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    pendingAttachments: List<ComposerAttachment> = emptyList(),
    isUploadingAttachments: Boolean = false,
    isBusy: Boolean = isUploadingAttachments,
    editingMessage: EditingMessageTarget? = null,
    onCancelEdit: () -> Unit = {},
    onPickImages: () -> Unit = {},
    onPickFiles: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
) {
    val currentText = textFieldState.text.toString()
    val hasInput = currentText.isNotBlank()
    val canSend = (hasInput || pendingAttachments.isNotEmpty()) && !isBusy
    val isEditing = editingMessage != null
    var showAttachMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(
            visible = showSlashPalette && slashSuggestions.isNotEmpty(),
            enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.fastSpatialSpec()),
            exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.fastSpatialSpec()),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.chat_slash_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        TextButton(onClick = onDismissSlashPalette) {
                            Text(
                                text = stringResource(R.string.chat_slash_dismiss),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        slashSuggestions.take(30).forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        textFieldState.setTextAndPlaceCursorAtEnd(
                                            SlashCommandHelper.applySuggestion(item),
                                        )
                                        onDismissSlashPalette()
                                    }
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = HermesIcons.SlashCommand,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.display,
                                        style = HermesTheme.codeTypography.inlineCode,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (item.category.isNotBlank() && item.category != "general") {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = pendingAttachments.isNotEmpty(),
            enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.fastSpatialSpec()),
            exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.fastSpatialSpec()),
        ) {
            ComposerAttachmentStrip(
                attachments = pendingAttachments,
                isUploading = isUploadingAttachments,
                onRemove = onRemoveAttachment,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = 1.dp,
                color = if (isEditing) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                },
            ),
            tonalElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = isEditing,
                    enter = fadeIn(HermesMotion.fastEffectsSpec()) + expandVertically(HermesMotion.fastSpatialSpec()),
                    exit = fadeOut(HermesMotion.fastEffectsSpec()) + shrinkVertically(HermesMotion.fastSpatialSpec()),
                ) {
                    val target = editingMessage
                    if (target != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = HermesIcons.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (target.affectedMessageCount > 0) {
                                    stringResource(
                                        R.string.chat_edit_mode_banner_with_count,
                                        target.affectedMessageCount,
                                    )
                                } else {
                                    stringResource(R.string.chat_edit_mode_banner)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onCancelEdit,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Close,
                                    contentDescription = stringResource(R.string.chat_edit_cancel_a11y),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                BasicTextField(
                    state = textFieldState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 6),
                    decorator = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 28.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (currentText.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.composer_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        IconButton(
                            onClick = { showAttachMenu = true },
                            enabled = !isUploadingAttachments,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = HermesIcons.AttachFile,
                                contentDescription = stringResource(R.string.action_attach),
                            )
                        }
                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.attach_menu_photos)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = HermesIcons.Image,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    onPickImages()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.attach_menu_files)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = HermesIcons.Document,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    onPickFiles()
                                },
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleSlashPalette,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = HermesIcons.SlashCommand,
                            contentDescription = stringResource(R.string.action_slash_commands),
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (isStreaming && hasInput && !isEditing) {
                            FilledTonalIconButton(
                                onClick = {
                                    val prompt = textFieldState.text.toString()
                                    textFieldState.setTextAndPlaceCursorAtEnd("")
                                    onSteer(prompt)
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Steer,
                                    contentDescription = stringResource(R.string.chat_steer_action),
                                )
                            }
                        }

                        HermesMorphSendStopButton(
                            isStreaming = isStreaming && !isEditing,
                            enabled = canSend,
                            isBusy = isBusy,
                            onSend = {
                                val prompt = textFieldState.text.toString()
                                if (isEditing || pendingAttachments.isNotEmpty()) {
                                    onSend(prompt)
                                } else if (prompt.isNotBlank()) {
                                    textFieldState.setTextAndPlaceCursorAtEnd("")
                                    onSend(prompt)
                                }
                            },
                            onStop = onStop,
                        )
                    }
                }
            }
        }
    }
}
