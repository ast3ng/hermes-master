package moe.okay.hermes_master.feature.files

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesCompactSpinner
import moe.okay.hermes_master.core.designsystem.components.HermesEmptyStateView
import moe.okay.hermes_master.core.designsystem.components.HermesErrorRecoveryView
import moe.okay.hermes_master.core.designsystem.components.HermesLoadingMorph
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.formatAttachmentSize
import moe.okay.hermes_master.core.storage.AttachmentReader
import moe.okay.hermes_master.feature.chat.ChatMarkdownParser
import moe.okay.hermes_master.feature.chat.CodeTokenKind
import moe.okay.hermes_master.feature.chat.components.ChatMarkdownView

/**
 * Shared file preview surface used by both [WorkspaceFilesScreen] and [ChatScreen] file preview dialogs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceFilePreviewCard(
    previewState: WorkspaceFilePreviewState,
    isSavingOrSharing: Boolean,
    onToggleMarkdownMode: () -> Unit,
    onSaveToDownloads: () -> Unit,
    onShareFile: () -> Unit,
    onCopiedNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        when (previewState) {
            WorkspaceFilePreviewState.Idle -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    HermesEmptyStateView(
                        title = stringResource(R.string.files_preview_placeholder_title),
                        body = stringResource(R.string.files_preview_placeholder_body),
                        icon = HermesIcons.FolderOpen,
                        primaryActionLabel = stringResource(R.string.files_refresh),
                        onPrimaryAction = onRetry ?: {},
                    )
                }
            }

            is WorkspaceFilePreviewState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HermesLoadingMorph(
                        contentDescription = stringResource(R.string.loading_morph_a11y),
                        size = 56.dp,
                        contained = true,
                    )
                    Text(
                        text = previewState.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 14.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = previewState.path,
                        style = HermesTheme.codeTypography.telemetry,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            is WorkspaceFilePreviewState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    HermesErrorRecoveryView(
                        surfaceBadge = previewState.fileName,
                        title = stringResource(R.string.error_default_title),
                        body = previewState.message,
                        retryLabel = stringResource(R.string.error_retry_action),
                        onRetry = onRetry ?: onSaveToDownloads,
                        diagnoseLabel = if (onClose != null) stringResource(R.string.attach_preview_close) else null,
                        onDiagnose = onClose,
                    )
                }
            }

            is WorkspaceFilePreviewState.Text,
            is WorkspaceFilePreviewState.Image,
            is WorkspaceFilePreviewState.Binary,
            -> {
                val headerName = when (previewState) {
                    is WorkspaceFilePreviewState.Text -> previewState.preview.fileName
                    is WorkspaceFilePreviewState.Image -> previewState.fileName
                    is WorkspaceFilePreviewState.Binary -> previewState.fileName
                }
                val headerPath = when (previewState) {
                    is WorkspaceFilePreviewState.Text -> previewState.preview.path
                    is WorkspaceFilePreviewState.Image -> previewState.path
                    is WorkspaceFilePreviewState.Binary -> previewState.path
                }
                val metaSummary = when (previewState) {
                    is WorkspaceFilePreviewState.Text -> {
                        "${previewState.preview.language} · ${formatAttachmentSize(previewState.preview.byteSize)}"
                    }
                    is WorkspaceFilePreviewState.Image -> {
                        "${previewState.mimeType} · ${formatAttachmentSize(previewState.bytes.size.toLong())}"
                    }
                    is WorkspaceFilePreviewState.Binary -> {
                        val sizePart = previewState.byteSize?.takeIf { it > 0L }?.let { " · ${formatAttachmentSize(it)}" }.orEmpty()
                        "${previewState.mimeType}$sizePart"
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$metaSummary · $headerPath",
                                style = HermesTheme.codeTypography.telemetry,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (onClose != null) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Close,
                                    contentDescription = stringResource(R.string.attach_preview_close),
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (previewState is WorkspaceFilePreviewState.Text) {
                            val isMarkdown = previewState.preview.language.equals("markdown", ignoreCase = true) ||
                                previewState.preview.fileName.endsWith(".md", ignoreCase = true)
                            if (isMarkdown) {
                                FilledTonalButton(
                                    onClick = onToggleMarkdownMode,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = HermesIcons.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (previewState.renderMarkdown) {
                                                R.string.files_preview_markdown_source
                                            } else {
                                                R.string.files_preview_markdown_rendered
                                            },
                                        ),
                                        modifier = Modifier.padding(start = 6.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText(headerName, previewState.preview.text))
                                    onCopiedNotice(headerName)
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Copy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.files_copy_content),
                                    modifier = Modifier.padding(start = 6.dp),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        Button(
                            onClick = onSaveToDownloads,
                            enabled = !isSavingOrSharing,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            if (isSavingOrSharing) {
                                HermesCompactSpinner(size = 16.dp)
                            } else {
                                Icon(
                                    imageVector = HermesIcons.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.attach_save_downloads),
                                modifier = Modifier.padding(start = 6.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        OutlinedButton(
                            onClick = onShareFile,
                            enabled = !isSavingOrSharing,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = HermesIcons.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.attach_share_action),
                                modifier = Modifier.padding(start = 6.dp),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    when (previewState) {
                        is WorkspaceFilePreviewState.Text -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (previewState.preview.truncated) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = HermesTheme.extendedColors.warningContainer,
                                        contentColor = HermesTheme.extendedColors.onWarningContainer,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.files_preview_truncated,
                                                formatAttachmentSize(previewState.preview.byteSize),
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }

                                if (previewState.renderMarkdown) {
                                    ChatMarkdownView(markdown = previewState.preview.text)
                                } else {
                                    SourceCodePreviewSurface(
                                        text = previewState.preview.text,
                                        language = previewState.preview.language,
                                    )
                                }
                            }
                        }

                        is WorkspaceFilePreviewState.Image -> {
                            val bitmap by produceState<Bitmap?>(initialValue = null, previewState.bytes) {
                                value = AttachmentReader.decodeSampledBitmapFromBytes(previewState.bytes, maxSidePx = 2048)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val bmp = bitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = previewState.fileName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    HermesCompactSpinner(
                                        size = 24.dp,
                                        contentDescription = stringResource(R.string.attach_remote_loading),
                                    )
                                }
                            }
                        }

                        is WorkspaceFilePreviewState.Binary -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = HermesIcons.InsertDriveFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.files_binary_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = stringResource(R.string.files_binary_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceCodePreviewSurface(
    text: String,
    language: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = HermesTheme.extendedColors
    val codeStyle = HermesTheme.codeTypography.codeBlock

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        SelectionContainer {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                val annotated = buildAnnotatedString {
                    val lines = text.split('\n')
                    lines.forEachIndexed { idx, line ->
                        withStyle(SpanStyle(color = colorScheme.onSurfaceVariant.copy(alpha = 0.55f))) {
                            append("${(idx + 1).toString().padStart(4)}  ")
                        }
                        val tokens = ChatMarkdownParser.tokenizeCodeLine(line, language)
                        tokens.forEach { token ->
                            val color = when (token.kind) {
                                CodeTokenKind.KEYWORD -> colorScheme.primary
                                CodeTokenKind.STRING -> extended.success
                                CodeTokenKind.COMMENT -> colorScheme.onSurfaceVariant
                                CodeTokenKind.NUMBER -> colorScheme.tertiary
                                CodeTokenKind.TYPE -> extended.thinkingAccent
                                CodeTokenKind.PLAIN -> colorScheme.onSurface
                            }
                            withStyle(SpanStyle(color = color)) {
                                append(token.text)
                            }
                        }
                        if (idx < lines.lastIndex) append('\n')
                    }
                }
                Text(
                    text = annotated,
                    style = codeStyle,
                )
            }
        }
    }
}
