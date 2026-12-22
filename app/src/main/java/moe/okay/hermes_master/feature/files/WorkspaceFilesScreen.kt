package moe.okay.hermes_master.feature.files

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import moe.okay.hermes_master.AppContainer
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesCompactSpinner
import moe.okay.hermes_master.core.designsystem.components.HermesEmptyStateView
import moe.okay.hermes_master.core.designsystem.components.HermesErrorRecoveryView
import moe.okay.hermes_master.core.designsystem.components.HermesLoadingMorph
import moe.okay.hermes_master.core.designsystem.components.HermesWavyProgress
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.WorkspaceDirEntry
import moe.okay.hermes_master.core.model.WorkspaceShortcut
import moe.okay.hermes_master.core.model.WorkspaceShortcutKind
import moe.okay.hermes_master.core.model.attachmentBaseName
import moe.okay.hermes_master.core.model.formatAttachmentSize
import moe.okay.hermes_master.core.storage.AttachmentSaver
import moe.okay.hermes_master.hermesViewModelFactory

@Composable
fun WorkspaceFilesRoute(
    container: AppContainer,
    initialPath: String?,
    sessionId: String?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: WorkspaceFilesViewModel = viewModel(
        factory = hermesViewModelFactory { WorkspaceFilesViewModel(container.hermesRepository) },
    )
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialPath, sessionId) {
        vm.initialize(initialPath = initialPath, sessionId = sessionId)
    }

    WorkspaceFilesScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onOpenDirectory = vm::openDirectory,
        onNavigateUp = vm::navigateUp,
        onRefresh = vm::refresh,
        onSearchQueryChanged = vm::updateSearchQuery,
        onToggleShowHidden = vm::toggleShowHidden,
        onOpenEntry = vm::openEntry,
        onToggleMarkdownMode = vm::toggleMarkdownRenderMode,
        onClosePreview = vm::closePreview,
        onDownloadFile = vm::downloadFile,
        onSetSavingOrSharing = vm::setSavingOrSharing,
        onReportNotice = vm::reportNotice,
        onReportError = vm::reportError,
        onDismissNotice = vm::dismissNotice,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkspaceFilesScreen(
    uiState: WorkspaceFilesUiState,
    onNavigateBack: () -> Unit,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onToggleShowHidden: () -> Unit,
    onOpenEntry: (WorkspaceDirEntry) -> Unit,
    onToggleMarkdownMode: () -> Unit,
    onClosePreview: () -> Unit,
    onDownloadFile: suspend (String) -> Result<moe.okay.hermes_master.core.model.DownloadedFilePayload>,
    onSetSavingOrSharing: (Boolean) -> Unit,
    onReportNotice: (String) -> Unit,
    onReportError: (String) -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val showSplitPane = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )

    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var showWorkspacesSheet by rememberSaveable { mutableStateOf(false) }

    val searchState = rememberTextFieldState(initialText = uiState.searchQuery)
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }
            .distinctUntilChanged()
            .collect { query -> onSearchQueryChanged(query) }
    }

    fun resolvePreviewTarget(): Pair<String, String>? = when (val p = uiState.previewState) {
        is WorkspaceFilePreviewState.Text -> p.preview.path to p.preview.fileName
        is WorkspaceFilePreviewState.Image -> p.path to p.fileName
        is WorkspaceFilePreviewState.Binary -> p.path to p.fileName
        is WorkspaceFilePreviewState.Error -> p.path to p.fileName
        is WorkspaceFilePreviewState.Loading -> p.path to p.fileName
        WorkspaceFilePreviewState.Idle -> uiState.selectedEntry?.let { it.path to it.name }
    }

    fun saveSelectedToDownloads() {
        val (path, fileName) = resolvePreviewTarget() ?: return
        if (uiState.isSavingOrSharing) return
        scope.launch {
            onSetSavingOrSharing(true)
            try {
                val payload = onDownloadFile(path).getOrElse { err ->
                    onReportError(err.message ?: resources.getString(R.string.attach_download_failed, fileName))
                    return@launch
                }
                AttachmentSaver.saveToDownloads(
                    context = context,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    bytes = payload.bytes,
                ).onSuccess { savedName ->
                    onReportNotice(resources.getString(R.string.attach_saved_notice, savedName))
                }.onFailure { err ->
                    onReportError(err.message ?: resources.getString(R.string.attach_download_failed, fileName))
                }
            } finally {
                onSetSavingOrSharing(false)
            }
        }
    }

    fun shareSelectedFile() {
        val (path, fileName) = resolvePreviewTarget() ?: return
        if (uiState.isSavingOrSharing) return
        scope.launch {
            onSetSavingOrSharing(true)
            try {
                val payload = onDownloadFile(path).getOrElse { err ->
                    onReportError(err.message ?: resources.getString(R.string.attach_download_failed, fileName))
                    return@launch
                }
                AttachmentSaver.openOrShareFile(
                    context = context,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    bytes = payload.bytes,
                    shareOnly = true,
                ).onFailure { err ->
                    onReportError(err.message ?: resources.getString(R.string.attach_download_failed, fileName))
                }
            } finally {
                onSetSavingOrSharing(false)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = HermesIcons.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    }
                },
                title = {
                    val titleText = uiState.currentPath.takeIf { it.isNotBlank() }?.let {
                        attachmentBaseName(it, fallback = stringResource(R.string.files_title))
                    } ?: stringResource(R.string.files_title)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (!uiState.gitBranch.isNullOrBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                ) {
                                    Text(
                                        text = uiState.gitBranch,
                                        style = HermesTheme.codeTypography.telemetry,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (uiState.currentPath.isNotBlank()) {
                            Text(
                                text = uiState.currentPath,
                                style = HermesTheme.codeTypography.telemetry,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showWorkspacesSheet = true }) {
                        Icon(
                            imageVector = HermesIcons.Hub,
                            contentDescription = stringResource(R.string.files_switch_workspace),
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoadingDirectory,
                    ) {
                        if (uiState.isLoadingDirectory) {
                            HermesCompactSpinner(
                                size = 18.dp,
                                contentDescription = stringResource(R.string.files_refresh),
                            )
                        } else {
                            Icon(
                                imageVector = HermesIcons.Reconnecting,
                                contentDescription = stringResource(R.string.files_refresh),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.isLoadingDirectory || uiState.isLoadingCatalog) {
                HermesWavyProgress(
                    linear = true,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            AnimatedVisibility(visible = uiState.errorBanner != null || uiState.statusNotice != null) {
                val notice = uiState.errorBanner ?: uiState.statusNotice.orEmpty()
                val isError = uiState.errorBanner != null
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isError) HermesIcons.Error else HermesIcons.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissNotice) {
                            Text(
                                text = stringResource(R.string.chat_slash_dismiss),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            val directoryPane: @Composable (Modifier) -> Unit = { paneModifier ->
                DirectoryBrowserPane(
                    uiState = uiState,
                    searchState = searchState,
                    onOpenDirectory = onOpenDirectory,
                    onNavigateUp = onNavigateUp,
                    onRefresh = onRefresh,
                    onToggleShowHidden = onToggleShowHidden,
                    onOpenEntry = onOpenEntry,
                    modifier = paneModifier,
                )
            }

            if (showSplitPane) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    directoryPane(
                        Modifier
                            .width(340.dp)
                            .fillMaxHeight(),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        WorkspaceFilePreviewCard(
                            previewState = uiState.previewState,
                            isSavingOrSharing = uiState.isSavingOrSharing,
                            onToggleMarkdownMode = onToggleMarkdownMode,
                            onSaveToDownloads = ::saveSelectedToDownloads,
                            onShareFile = ::shareSelectedFile,
                            onCopiedNotice = { fileName ->
                                onReportNotice(resources.getString(R.string.files_copied_notice, fileName))
                            },
                            onRetry = {
                                val selected = uiState.selectedEntry
                                if (selected != null) onOpenEntry(selected) else onRefresh()
                            },
                        )
                    }
                }
            } else {
                directoryPane(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )

                if (uiState.previewState !is WorkspaceFilePreviewState.Idle) {
                    Dialog(
                        onDismissRequest = onClosePreview,
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 18.dp),
                        ) {
                            WorkspaceFilePreviewCard(
                                previewState = uiState.previewState,
                                isSavingOrSharing = uiState.isSavingOrSharing,
                                onToggleMarkdownMode = onToggleMarkdownMode,
                                onSaveToDownloads = ::saveSelectedToDownloads,
                                onShareFile = ::shareSelectedFile,
                                onCopiedNotice = { fileName ->
                                    onReportNotice(resources.getString(R.string.files_copied_notice, fileName))
                                },
                                onClose = onClosePreview,
                                onRetry = { uiState.selectedEntry?.let(onOpenEntry) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWorkspacesSheet) {
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded)
        ModalBottomSheet(
            onDismissRequest = { showWorkspacesSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.files_workspaces_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (uiState.shortcuts.isEmpty()) {
                    Text(
                        text = uiState.currentPath.ifBlank { "~" },
                        style = HermesTheme.codeTypography.telemetry,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(uiState.shortcuts, key = { "${it.kind}:${it.path}" }) { shortcut ->
                            WorkspaceShortcutRow(
                                shortcut = shortcut,
                                selected = shortcut.path == uiState.currentPath,
                                onClick = {
                                    showWorkspacesSheet = false
                                    onOpenDirectory(shortcut.path)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryBrowserPane(
    uiState: WorkspaceFilesUiState,
    searchState: androidx.compose.foundation.text.input.TextFieldState,
    onOpenDirectory: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onToggleShowHidden: () -> Unit,
    onOpenEntry: (WorkspaceDirEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val breadcrumbs = remember(uiState.currentPath) { buildPathBreadcrumbs(uiState.currentPath) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onNavigateUp,
                enabled = uiState.parentPath != null,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.ArrowUpward,
                    contentDescription = stringResource(R.string.files_navigate_up),
                )
            }

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(breadcrumbs, key = { it.second }) { (label, targetPath) ->
                    AssistChip(
                        onClick = { onOpenDirectory(targetPath) },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            FilterChip(
                selected = uiState.showHidden,
                onClick = onToggleShowHidden,
                label = {
                    Text(
                        text = stringResource(R.string.files_toggle_hidden),
                        maxLines = 1,
                        softWrap = false,
                    )
                },
            )
        }

        OutlinedTextField(
            state = searchState,
            lineLimits = TextFieldLineLimits.SingleLine,
            placeholder = { Text(stringResource(R.string.files_search_hint)) },
            leadingIcon = { Icon(imageVector = HermesIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (searchState.text.isNotEmpty()) {
                    IconButton(onClick = { searchState.clearText() }) {
                        Icon(
                            imageVector = HermesIcons.Close,
                            contentDescription = stringResource(R.string.chat_slash_dismiss),
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val entries = uiState.visibleEntries
            when {
                uiState.isLoadingDirectory && entries.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        HermesLoadingMorph(
                            contentDescription = stringResource(R.string.loading_morph_a11y),
                            size = 52.dp,
                            contained = true,
                        )
                    }
                }

                uiState.directoryError != null && entries.isEmpty() -> {
                    HermesErrorRecoveryView(
                        surfaceBadge = uiState.currentPath.ifBlank { "~" },
                        title = stringResource(R.string.error_default_title),
                        body = uiState.directoryError,
                        retryLabel = stringResource(R.string.error_retry_action),
                        onRetry = onRefresh,
                    )
                }

                entries.isEmpty() -> {
                    HermesEmptyStateView(
                        title = stringResource(R.string.files_empty_title),
                        body = stringResource(R.string.files_empty_body),
                        icon = HermesIcons.FolderOpen,
                        primaryActionLabel = stringResource(R.string.files_refresh),
                        onPrimaryAction = onRefresh,
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(entries, key = { it.path }) { entry ->
                            WorkspaceDirEntryCard(
                                entry = entry,
                                selected = uiState.selectedEntry?.path == entry.path,
                                onClick = { onOpenEntry(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceDirEntryCard(
    entry: WorkspaceDirEntry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = entryIcon(entry),
                contentDescription = null,
                tint = if (entry.isDirectory) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.sizeBytes?.takeIf { !entry.isDirectory && it >= 0L }?.let { bytes ->
                    Text(
                        text = formatAttachmentSize(bytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (entry.isDirectory) {
                Icon(
                    imageVector = HermesIcons.ArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun WorkspaceShortcutRow(
    shortcut: WorkspaceShortcut,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val subtitle = when (shortcut.kind) {
        WorkspaceShortcutKind.SESSION_CWD -> stringResource(R.string.files_shortcut_session)
        WorkspaceShortcutKind.DEFAULT_CWD -> stringResource(R.string.files_shortcut_default)
        WorkspaceShortcutKind.PROJECT -> stringResource(R.string.files_shortcut_project)
        WorkspaceShortcutKind.REPO -> stringResource(R.string.files_shortcut_repo, shortcut.sessionCount)
        WorkspaceShortcutKind.HOME -> stringResource(R.string.files_shortcut_home)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = HermesIcons.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$subtitle · ${shortcut.path}",
                    style = HermesTheme.codeTypography.telemetry,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

private fun entryIcon(entry: WorkspaceDirEntry): ImageVector {
    if (entry.isDirectory) return HermesIcons.Folder
    val lower = entry.name.lowercase()
    return when {
        lower.endsWith(".png") ||
            lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".gif") ||
            lower.endsWith(".webp") ||
            lower.endsWith(".bmp") -> HermesIcons.Image
        lower.endsWith(".pdf") -> HermesIcons.PictureAsPdf
        lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".m4a") ->
            HermesIcons.AudioFile
        lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".mkv") ->
            HermesIcons.VideoFile
        lower.endsWith(".zip") || lower.endsWith(".tar") || lower.endsWith(".gz") || lower.endsWith(".7z") ->
            HermesIcons.FolderZip
        lower.endsWith(".md") || lower.endsWith(".txt") || lower.endsWith(".json") ||
            lower.endsWith(".kt") || lower.endsWith(".py") || lower.endsWith(".ts") ||
            lower.endsWith(".yaml") || lower.endsWith(".yml") || lower.endsWith(".toml") ->
            HermesIcons.Document
        else -> HermesIcons.InsertDriveFile
    }
}

internal fun buildPathBreadcrumbs(path: String): List<Pair<String, String>> {
    val trimmed = path.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (trimmed == "~") return listOf("~" to "~")
    if (trimmed == "/") return listOf("/" to "/")

    val crumbs = mutableListOf<Pair<String, String>>()
    val isAbsUnix = trimmed.startsWith("/")
    val isHomeRel = trimmed.startsWith("~/")
    val body = when {
        isAbsUnix -> {
            crumbs.add("/" to "/")
            trimmed.trimStart('/')
        }
        isHomeRel -> {
            crumbs.add("~" to "~")
            trimmed.removePrefix("~/")
        }
        else -> trimmed
    }

    var acc = when {
        isAbsUnix -> ""
        isHomeRel -> "~"
        else -> ""
    }
    body.split('/', '\\')
        .filter { it.isNotEmpty() }
        .forEach { segment ->
            acc = if (acc.isEmpty()) "/$segment" else "$acc/$segment"
            crumbs.add(segment to acc)
        }
    return crumbs
}
