package moe.okay.hermes_master.feature.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import moe.okay.hermes_master.AppContainer
import moe.okay.hermes_master.BuildConfig
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesApprovalDecision
import moe.okay.hermes_master.core.designsystem.components.HermesDangerApprovalCard
import moe.okay.hermes_master.core.designsystem.components.HermesEmptyStateView
import moe.okay.hermes_master.core.designsystem.components.HermesErrorRecoveryView
import moe.okay.hermes_master.core.designsystem.components.HermesInlineStatusIndicator
import moe.okay.hermes_master.core.designsystem.components.HermesLoadingMorph
import moe.okay.hermes_master.core.designsystem.components.HermesReconnectingBanner
import moe.okay.hermes_master.core.designsystem.components.HermesStatusBadge
import moe.okay.hermes_master.core.designsystem.components.HermesWavyProgress
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.ApprovalMode
import moe.okay.hermes_master.core.model.ApprovalStatus
import moe.okay.hermes_master.core.model.AttachmentKind
import moe.okay.hermes_master.core.model.ChatAttachment
import moe.okay.hermes_master.core.model.ChatMessage
import moe.okay.hermes_master.core.model.ChatRole
import moe.okay.hermes_master.core.model.ComposerAttachment
import moe.okay.hermes_master.core.model.ConnectionState
import moe.okay.hermes_master.core.model.DownloadedFilePayload
import moe.okay.hermes_master.core.model.MessageStatus
import moe.okay.hermes_master.core.model.OutgoingAttachmentPayload
import moe.okay.hermes_master.core.model.WorkspaceFileTextPreview
import moe.okay.hermes_master.core.model.isPreviewableTextAttachment
import moe.okay.hermes_master.core.storage.AttachmentReader
import moe.okay.hermes_master.core.storage.AttachmentSaver
import moe.okay.hermes_master.feature.chat.components.ApprovalInspectorPane
import moe.okay.hermes_master.feature.chat.components.ApprovalPolicyPanel
import moe.okay.hermes_master.feature.chat.components.ChatComposerBar
import moe.okay.hermes_master.feature.chat.components.ChatMarkdownView
import moe.okay.hermes_master.feature.chat.components.ImagePreviewDialog
import moe.okay.hermes_master.feature.chat.components.MessageAttachmentsStrip
import moe.okay.hermes_master.feature.chat.components.NodeSwitcherSection
import moe.okay.hermes_master.feature.chat.components.SessionListPane
import moe.okay.hermes_master.feature.chat.components.ThinkingSectionCard
import moe.okay.hermes_master.feature.chat.components.ToolCallGroupSection
import moe.okay.hermes_master.feature.files.WorkspaceFilePreviewCard
import moe.okay.hermes_master.feature.files.WorkspaceFilePreviewState
import moe.okay.hermes_master.hermesViewModelFactory

@Composable
fun ChatRoute(
    container: AppContainer,
    initialSessionId: String?,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: (String?) -> Unit,
    onOpenWorkspaceFiles: (String?, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val chatViewModel: ChatViewModel = viewModel(
        factory = hermesViewModelFactory { ChatViewModel(container.hermesRepository) },
    )
    val uiState by chatViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        chatViewModel.ensureConnected()
    }

    LaunchedEffect(initialSessionId) {
        if (!initialSessionId.isNullOrBlank()) {
            chatViewModel.selectSession(initialSessionId)
        }
    }

    ChatScreen(
        uiState = uiState,
        onSelectSession = chatViewModel::selectSession,
        onCreateSession = { chatViewModel.createSession() },
        onRefreshSessions = chatViewModel::refreshSessions,
        onRefreshSessionsIfStale = chatViewModel::refreshSessionsIfStale,
        onTogglePinSession = chatViewModel::togglePinSession,
        onDeleteSession = chatViewModel::deleteSession,
        onSelectNode = chatViewModel::selectNode,
        onToggleMockMode = chatViewModel::setMockMode,
        onReconnect = chatViewModel::reconnect,
        onComposerChanged = chatViewModel::onComposerChanged,
        onToggleSlashPalette = chatViewModel::toggleSlashPalette,
        onDismissSlashPalette = chatViewModel::dismissSlashPalette,
        onDismissNotice = chatViewModel::dismissNotice,
        onConsumeComposerPrefill = chatViewModel::consumeComposerPrefill,
        onSendPrompt = chatViewModel::sendOrDispatch,
        onSteerTurn = chatViewModel::steerActiveTurn,
        onStopStreaming = chatViewModel::interruptActiveTurn,
        onApprovalDecision = chatViewModel::respondApproval,
        onToggleSessionYolo = { enabled, notice -> chatViewModel.setSessionYolo(enabled, notice) },
        onSelectApprovalMode = { mode, notice -> chatViewModel.setApprovalMode(mode, notice) },
        onAddAttachments = chatViewModel::addAttachments,
        onRemoveAttachment = chatViewModel::removeAttachment,
        onReportAttachmentError = chatViewModel::reportAttachmentError,
        onReportActionNotice = chatViewModel::reportActionNotice,
        onSetUploadingAttachments = chatViewModel::setUploadingAttachments,
        onSendWithPayloads = chatViewModel::sendPromptWithPayloads,
        onStartEditMessage = chatViewModel::startEditingMessage,
        onCancelEditMessage = chatViewModel::cancelEditingMessage,
        onRewindToMessage = chatViewModel::rewindToMessage,
        onSubmitEditedMessage = chatViewModel::submitEditedMessage,
        onRegenerateMessage = chatViewModel::regenerateAssistantMessage,
        onLoadRemoteMedia = chatViewModel::loadRemoteMediaBytes,
        onDownloadRemoteFile = chatViewModel::downloadRemoteFile,
        onReadRemoteTextPreview = chatViewModel::readRemoteTextPreview,
        onOpenWorkspaceFiles = onOpenWorkspaceFiles,
        onOpenSettings = onOpenSettings,
        onOpenDiagnostics = { onOpenDiagnostics(uiState.activeNode?.id) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ChatScreen(
    uiState: ChatUiState,
    onSelectSession: (String) -> Unit,
    onCreateSession: () -> Unit,
    onTogglePinSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSelectNode: (String) -> Unit,
    onToggleMockMode: (Boolean) -> Unit,
    onReconnect: () -> Unit,
    onComposerChanged: (String) -> Unit,
    onToggleSlashPalette: () -> Unit,
    onDismissSlashPalette: () -> Unit,
    onDismissNotice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onSteerTurn: (String) -> Unit,
    onStopStreaming: () -> Unit,
    onApprovalDecision: (String, HermesApprovalDecision) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
    onRefreshSessions: () -> Unit = {},
    onRefreshSessionsIfStale: () -> Unit = onRefreshSessions,
    onConsumeComposerPrefill: () -> Unit = {},
    onToggleSessionYolo: (Boolean, String) -> Unit = { _, _ -> },
    onSelectApprovalMode: (ApprovalMode, String) -> Unit = { _, _ -> },
    onAddAttachments: (List<ComposerAttachment>, String) -> Unit = { _, _ -> },
    onRemoveAttachment: (String) -> Unit = {},
    onReportAttachmentError: (String) -> Unit = {},
    onReportActionNotice: (String) -> Unit = {},
    onSetUploadingAttachments: (Boolean) -> Unit = {},
    onSendWithPayloads: (String, List<OutgoingAttachmentPayload>, () -> Unit) -> Unit = { prompt, _, clear ->
        clear()
        onSendPrompt(prompt)
    },
    onStartEditMessage: (String) -> String? = { null },
    onCancelEditMessage: () -> Unit = {},
    onRewindToMessage: (String, (String) -> Unit) -> Unit = { _, _ -> },
    onSubmitEditedMessage: (String, List<OutgoingAttachmentPayload>, () -> Unit) -> Unit = { _, _, clear ->
        clear()
    },
    onRegenerateMessage: (String) -> Unit = {},
    onLoadRemoteMedia: suspend (String, String?) -> ByteArray? = { _, _ -> null },
    onDownloadRemoteFile: suspend (String, String?) -> Result<DownloadedFilePayload> = { remotePath, _ ->
        Result.failure(UnsupportedOperationException("Download unavailable for $remotePath"))
    },
    onReadRemoteTextPreview: suspend (String, String?) -> Result<WorkspaceFileTextPreview> = { remotePath, _ ->
        Result.failure(UnsupportedOperationException("Preview unavailable for $remotePath"))
    },
    onOpenWorkspaceFiles: (String?, String?) -> Unit = { _, _ -> },
    showDebugFeatures: Boolean = BuildConfig.DEBUG,
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val widthClass = adaptiveInfo.windowSizeClass
    val isExpanded = widthClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    val isMedium = !isExpanded && widthClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isCompact = !isExpanded && !isMedium

    val context = LocalContext.current
    val resources = LocalResources.current
    val composerState = rememberTextFieldState()
    LaunchedEffect(composerState) {
        snapshotFlow { composerState.text.toString() }
            .distinctUntilChanged()
            .collect { text -> onComposerChanged(text) }
    }

    LaunchedEffect(uiState.pendingComposerPrefill) {
        val prefill = uiState.pendingComposerPrefill ?: return@LaunchedEffect
        composerState.setTextAndPlaceCursorAtEnd(prefill)
        onConsumeComposerPrefill()
    }

    var showInspectorPane by rememberSaveable { mutableStateOf(isExpanded) }
    var showNodeBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showApprovalPolicySheet by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(isCompact, drawerState.currentValue) {
        if (isCompact && drawerState.currentValue == DrawerValue.Open) {
            onRefreshSessionsIfStale()
        }
    }

    val handlePickedUris: (List<android.net.Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val maxReachedMsg = resources.getString(
                    R.string.attach_error_max_count,
                    AttachmentReader.MAX_ATTACHMENTS_PER_MESSAGE,
                )
                val inspected = mutableListOf<ComposerAttachment>()
                var firstError: String? = null
                for (uri in uris) {
                    val result = AttachmentReader.inspectUri(context, uri)
                    result.onSuccess { inspected.add(it) }
                        .onFailure { err ->
                            if (firstError == null) {
                                firstError = err.message
                            }
                        }
                }
                if (inspected.isNotEmpty()) {
                    onAddAttachments(inspected, maxReachedMsg)
                }
                if (firstError != null) {
                    onReportAttachmentError(firstError)
                }
            }
        }
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AttachmentReader.MAX_ATTACHMENTS_PER_MESSAGE),
        onResult = handlePickedUris,
    )
    val pickFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = handlePickedUris,
    )

    val yoloOnNotice = stringResource(R.string.approval_policy_notice_session_yolo_on)
    val yoloOffNotice = stringResource(R.string.approval_policy_notice_session_yolo_off)
    val manualModeNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.MANUAL.wireValue)
    val smartModeNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.SMART.wireValue)
    val offModeNotice = stringResource(R.string.approval_policy_notice_mode_applied, ApprovalMode.OFF.wireValue)
    val modeNotice: (ApprovalMode) -> String = { mode ->
        when (mode) {
            ApprovalMode.MANUAL -> manualModeNotice
            ApprovalMode.SMART -> smartModeNotice
            ApprovalMode.OFF -> offModeNotice
        }
    }

    val detailPaneContent: @Composable () -> Unit = {
        ChatDetailScaffold(
            uiState = uiState,
            composerState = composerState,
            showDrawerMenu = isCompact,
            showInspectorToggle = true,
            onOpenDrawer = { scope.launch { drawerState.open() } },
            onOpenNodeSwitcher = { showNodeBottomSheet = true },
            onOpenApprovalPolicy = { showApprovalPolicySheet = true },
            onToggleInspector = {
                if (isExpanded) {
                    showInspectorPane = !showInspectorPane
                } else {
                    showNodeBottomSheet = true
                }
            },
            onOpenSettings = onOpenSettings,
            onOpenDiagnostics = onOpenDiagnostics,
            onToggleMockMode = onToggleMockMode,
            showDebugFeatures = showDebugFeatures,
            onReconnect = onReconnect,
            onToggleSlashPalette = onToggleSlashPalette,
            onDismissSlashPalette = onDismissSlashPalette,
            onDismissNotice = onDismissNotice,
            onSendPrompt = { prompt ->
                val pending = uiState.pendingAttachments
                val isEditing = uiState.editingMessage != null
                if (pending.isEmpty()) {
                    if (isEditing) {
                        onSubmitEditedMessage(prompt, emptyList()) {
                            composerState.setTextAndPlaceCursorAtEnd("")
                        }
                    } else {
                        onSendPrompt(prompt)
                    }
                } else {
                    scope.launch {
                        onSetUploadingAttachments(true)
                        val payloads = mutableListOf<OutgoingAttachmentPayload>()
                        for (item in pending) {
                            val res = AttachmentReader.readPayload(context, item)
                            if (res.isFailure) {
                                onSetUploadingAttachments(false)
                                onReportAttachmentError(
                                    res.exceptionOrNull()?.message
                                        ?: resources.getString(R.string.attach_error_read_failed, item.displayName),
                                )
                                return@launch
                            }
                            payloads.add(res.getOrThrow())
                        }
                        if (isEditing) {
                            onSubmitEditedMessage(prompt, payloads) {
                                composerState.setTextAndPlaceCursorAtEnd("")
                            }
                        } else {
                            onSendWithPayloads(prompt, payloads) {
                                composerState.setTextAndPlaceCursorAtEnd("")
                            }
                        }
                    }
                }
            },
            onStartEditMessage = onStartEditMessage,
            onCancelEditMessage = {
                composerState.setTextAndPlaceCursorAtEnd("")
                onCancelEditMessage()
            },
            onRewindToMessage = onRewindToMessage,
            onRegenerateMessage = onRegenerateMessage,
            onSteerTurn = onSteerTurn,
            onStopStreaming = onStopStreaming,
            onApprovalDecision = onApprovalDecision,
            onPickImages = {
                pickImagesLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onPickFiles = {
                pickFilesLauncher.launch(arrayOf("*/*"))
            },
            onRemoveAttachment = onRemoveAttachment,
            onLoadRemoteMedia = onLoadRemoteMedia,
            onDownloadRemoteFile = onDownloadRemoteFile,
            onReadRemoteTextPreview = onReadRemoteTextPreview,
            onOpenWorkspaceFiles = {
                onOpenWorkspaceFiles(uiState.activeSession?.cwd, uiState.activeSessionId)
            },
            onReportActionNotice = onReportActionNotice,
            onReportAttachmentError = onReportAttachmentError,
        )
    }

    if (isCompact) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            modifier = modifier.fillMaxSize(),
            drawerContent = {
                ModalDrawerSheet(modifier = Modifier.width(310.dp)) {
                    SessionListPane(
                        sessions = uiState.sessions,
                        activeSessionId = uiState.activeSessionId,
                        mutatingSessionIds = uiState.mutatingSessionIds,
                        isCreatingSession = uiState.isCreatingSession,
                        isRefreshingSessions = uiState.isRefreshingSessions,
                        openingSessionId = uiState.openingSessionId,
                        isLoadingSessions = uiState.isBootstrapping ||
                            uiState.connectionState is ConnectionState.Connecting ||
                            uiState.connectionState is ConnectionState.Handshaking,
                        onRefreshSessions = onRefreshSessions,
                        onSelectSession = { sid ->
                            onSelectSession(sid)
                            scope.launch { drawerState.close() }
                        },
                        onCreateSession = {
                            onCreateSession()
                            scope.launch { drawerState.close() }
                        },
                        onTogglePinSession = onTogglePinSession,
                        onDeleteSession = onDeleteSession,
                    )
                }
            },
            content = detailPaneContent,
        )
    } else {
        val directive = calculatePaneScaffoldDirective(adaptiveInfo).let { base ->
            if (isExpanded && showInspectorPane) {
                base.copy(maxHorizontalPartitions = 3)
            } else {
                base.copy(maxHorizontalPartitions = 2)
            }
        }
        val scaffoldValue = ThreePaneScaffoldValue(
            primary = PaneAdaptedValue.Expanded,
            secondary = PaneAdaptedValue.Expanded,
            tertiary = if (isExpanded && showInspectorPane) {
                PaneAdaptedValue.Expanded
            } else {
                PaneAdaptedValue.Hidden
            },
        )

        ListDetailPaneScaffold(
            directive = directive,
            value = scaffoldValue,
            modifier = modifier.fillMaxSize(),
            listPane = {
                AnimatedPane {
                    Surface(
                        modifier = Modifier.fillMaxHeight(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        SessionListPane(
                            sessions = uiState.sessions,
                            activeSessionId = uiState.activeSessionId,
                            mutatingSessionIds = uiState.mutatingSessionIds,
                            isCreatingSession = uiState.isCreatingSession,
                            isRefreshingSessions = uiState.isRefreshingSessions,
                            openingSessionId = uiState.openingSessionId,
                            isLoadingSessions = uiState.isBootstrapping ||
                                uiState.connectionState is ConnectionState.Connecting ||
                                uiState.connectionState is ConnectionState.Handshaking,
                            onRefreshSessions = onRefreshSessions,
                            onSelectSession = onSelectSession,
                            onCreateSession = onCreateSession,
                            onTogglePinSession = onTogglePinSession,
                            onDeleteSession = onDeleteSession,
                        )
                    }
                }
            },
            detailPane = {
                AnimatedPane {
                    detailPaneContent()
                }
            },
            extraPane = {
                AnimatedPane {
                    Surface(
                        modifier = Modifier.fillMaxHeight(),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        ApprovalInspectorPane(
                            connectionState = uiState.connectionState,
                            nodes = uiState.nodes,
                            activeNode = uiState.activeNode,
                            useMockMode = uiState.useMockMode,
                            pendingApprovals = uiState.pendingApprovals,
                            submittingApprovalKeys = uiState.submittingApprovalKeys,
                            tokenTotals = uiState.sessionTokenTotals,
                            onSelectNode = onSelectNode,
                            onToggleMockMode = onToggleMockMode,
                            onApprovalDecision = onApprovalDecision,
                            onOpenDiagnostics = onOpenDiagnostics,
                            approvalMode = uiState.approvalMode,
                            sessionYolo = uiState.isSessionYolo,
                            isUpdatingApprovalPolicy = uiState.isUpdatingApprovalPolicy,
                            onToggleSessionYolo = { enabled ->
                                onToggleSessionYolo(enabled, if (enabled) yoloOnNotice else yoloOffNotice)
                            },
                            onSelectApprovalMode = { mode ->
                                onSelectApprovalMode(mode, modeNotice(mode))
                            },
                            showMockToggle = showDebugFeatures,
                        )
                    }
                }
            },
        )
    }

    if (showNodeBottomSheet) {
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
        ModalBottomSheet(
            onDismissRequest = { showNodeBottomSheet = false },
            sheetState = sheetState,
        ) {
            Box(modifier = Modifier.padding(bottom = 24.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    NodeSwitcherSection(
                        nodes = uiState.nodes,
                        activeNodeId = uiState.activeNode?.id,
                        useMockMode = uiState.useMockMode,
                        onSelectNode = { nodeId ->
                            onSelectNode(nodeId)
                            showNodeBottomSheet = false
                        },
                        onToggleMockMode = onToggleMockMode,
                        showMockToggle = showDebugFeatures,
                    )
                    OutlinedDiagnosticsBar(
                        nodeName = uiState.activeNode?.name ?: "—",
                        connectionState = uiState.connectionState,
                        onOpenDiagnostics = {
                            showNodeBottomSheet = false
                            onOpenDiagnostics()
                        },
                    )
                }
            }
        }
    }

    if (showApprovalPolicySheet) {
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded)
        ModalBottomSheet(
            onDismissRequest = { showApprovalPolicySheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.approval_policy_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.approval_policy_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ApprovalPolicyPanel(
                    approvalMode = uiState.approvalMode,
                    sessionYolo = uiState.isSessionYolo,
                    isConnected = uiState.connectionState is ConnectionState.Ready,
                    isUpdating = uiState.isUpdatingApprovalPolicy,
                    onToggleSessionYolo = { enabled ->
                        onToggleSessionYolo(enabled, if (enabled) yoloOnNotice else yoloOffNotice)
                    },
                    onSelectApprovalMode = { mode ->
                        onSelectApprovalMode(mode, modeNotice(mode))
                    },
                )
            }
        }
    }
}

@Composable
private fun OutlinedDiagnosticsBar(
    nodeName: String,
    connectionState: ConnectionState,
    onOpenDiagnostics: () -> Unit,
) {
    Surface(
        onClick = onOpenDiagnostics,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = HermesIcons.Diagnostics, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.error_diagnose_action),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = nodeName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HermesStatusBadge(
                status = connectionState.toBadgeStatus(),
                detailText = connectionState.toBadgeDetail(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatDetailScaffold(
    uiState: ChatUiState,
    composerState: TextFieldState,
    showDrawerMenu: Boolean,
    showInspectorToggle: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenNodeSwitcher: () -> Unit,
    onOpenApprovalPolicy: () -> Unit,
    onToggleInspector: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onToggleMockMode: (Boolean) -> Unit,
    onReconnect: () -> Unit,
    onToggleSlashPalette: () -> Unit,
    onDismissSlashPalette: () -> Unit,
    onDismissNotice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onSteerTurn: (String) -> Unit,
    onStopStreaming: () -> Unit,
    onApprovalDecision: (String, HermesApprovalDecision) -> Unit,
    onStartEditMessage: (String) -> String? = { null },
    onCancelEditMessage: () -> Unit = {},
    onRewindToMessage: (String, (String) -> Unit) -> Unit = { _, _ -> },
    onRegenerateMessage: (String) -> Unit = {},
    onPickImages: () -> Unit = {},
    onPickFiles: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
    onLoadRemoteMedia: suspend (String, String?) -> ByteArray? = { _, _ -> null },
    onDownloadRemoteFile: suspend (String, String?) -> Result<DownloadedFilePayload> = { remotePath, _ ->
        Result.failure(UnsupportedOperationException("Download unavailable for $remotePath"))
    },
    onReadRemoteTextPreview: suspend (String, String?) -> Result<WorkspaceFileTextPreview> = { remotePath, _ ->
        Result.failure(UnsupportedOperationException("Preview unavailable for $remotePath"))
    },
    onOpenWorkspaceFiles: () -> Unit = {},
    onReportActionNotice: (String) -> Unit = {},
    onReportAttachmentError: (String) -> Unit = {},
    showDebugFeatures: Boolean = BuildConfig.DEBUG,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var previewImage by remember { mutableStateOf<Pair<ChatAttachment, Bitmap?>?>(null) }
    var previewFileAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var previewFileState by remember { mutableStateOf<WorkspaceFilePreviewState>(WorkspaceFilePreviewState.Idle) }
    var busyAttachmentKeys by remember { mutableStateOf(emptySet<String>()) }
    var pendingRollbackMessage by remember { mutableStateOf<Pair<ChatMessage, Int>?>(null) }
    var pendingRegenerateMessage by remember { mutableStateOf<Pair<ChatMessage, Int>?>(null) }
    val showInlineStatusInTitle = showDrawerMenu || LocalDensity.current.fontScale >= 1.35f

    suspend fun resolveAttachmentPayload(attachment: ChatAttachment): Result<DownloadedFilePayload> {
        val localUri = attachment.localUri
        if (!localUri.isNullOrBlank()) {
            return AttachmentSaver.readLocalUriBytes(context, localUri).map { bytes ->
                DownloadedFilePayload(
                    fileName = attachment.displayName,
                    mimeType = attachment.mimeType,
                    bytes = bytes,
                )
            }
        }
        val remotePath = attachment.remotePath
        if (!remotePath.isNullOrBlank()) {
            return onDownloadRemoteFile(remotePath, uiState.activeSessionId)
        }
        return Result.failure(IllegalStateException("Attachment path unavailable"))
    }

    fun launchDownloadToDevice(attachment: ChatAttachment) {
        val busyKey = attachment.remotePath ?: attachment.localUri ?: attachment.id
        if (busyKey in busyAttachmentKeys) return
        scope.launch {
            busyAttachmentKeys = busyAttachmentKeys + busyKey
            try {
                val payload = resolveAttachmentPayload(attachment).getOrElse { err ->
                    onReportAttachmentError(
                        err.message ?: resources.getString(R.string.attach_download_failed, attachment.displayName),
                    )
                    return@launch
                }
                AttachmentSaver.saveToDownloads(
                    context = context,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    bytes = payload.bytes,
                ).onSuccess { savedName ->
                    onReportActionNotice(resources.getString(R.string.attach_saved_notice, savedName))
                }.onFailure { err ->
                    onReportAttachmentError(
                        err.message ?: resources.getString(R.string.attach_download_failed, attachment.displayName),
                    )
                }
            } finally {
                busyAttachmentKeys = busyAttachmentKeys - busyKey
            }
        }
    }

    fun launchOpenOrShare(attachment: ChatAttachment, shareOnly: Boolean) {
        val busyKey = attachment.remotePath ?: attachment.localUri ?: attachment.id
        if (busyKey in busyAttachmentKeys) return
        scope.launch {
            busyAttachmentKeys = busyAttachmentKeys + busyKey
            try {
                val payload = resolveAttachmentPayload(attachment).getOrElse { err ->
                    onReportAttachmentError(
                        err.message ?: resources.getString(R.string.attach_download_failed, attachment.displayName),
                    )
                    return@launch
                }
                AttachmentSaver.openOrShareFile(
                    context = context,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    bytes = payload.bytes,
                    shareOnly = shareOnly,
                ).onFailure { err ->
                    onReportAttachmentError(
                        err.message ?: resources.getString(R.string.attach_download_failed, attachment.displayName),
                    )
                }
            } finally {
                busyAttachmentKeys = busyAttachmentKeys - busyKey
            }
        }
    }

    fun openFileAttachment(attachment: ChatAttachment) {
        val remotePath = attachment.remotePath
        if (!attachment.isHttpUrl &&
            !remotePath.isNullOrBlank() &&
            isPreviewableTextAttachment(attachment.mimeType, attachment.displayName)
        ) {
            previewFileAttachment = attachment
            previewFileState = WorkspaceFilePreviewState.Loading(remotePath, attachment.displayName)
            scope.launch {
                val previewRes = onReadRemoteTextPreview(remotePath, uiState.activeSessionId)
                if (previewFileAttachment?.id != attachment.id) return@launch
                previewFileState = previewRes.fold(
                    onSuccess = { preview ->
                        if (preview.binary) {
                            WorkspaceFilePreviewState.Binary(
                                path = preview.path,
                                fileName = preview.fileName,
                                mimeType = preview.mimeType,
                                byteSize = preview.byteSize,
                            )
                        } else {
                            WorkspaceFilePreviewState.Text(
                                preview = preview,
                                renderMarkdown = preview.language.equals("markdown", ignoreCase = true) ||
                                    preview.fileName.endsWith(".md", ignoreCase = true),
                            )
                        }
                    },
                    onFailure = { err ->
                        WorkspaceFilePreviewState.Error(
                            path = remotePath,
                            fileName = attachment.displayName,
                            message = err.message ?: resources.getString(R.string.attach_download_failed, attachment.displayName),
                        )
                    },
                )
            }
        } else {
            launchOpenOrShare(attachment, shareOnly = false)
        }
    }
    val isNearBottom by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 1 || !listState.canScrollForward) {
                true
            } else {
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
                lastVisible.index >= totalItems - 1 ||
                    (
                        lastVisible.index == totalItems - 2 &&
                            (lastVisible.offset + lastVisible.size) - layoutInfo.viewportEndOffset <= 120
                        )
            }
        }
    }

    var followBottom by remember(uiState.activeSessionId) { mutableStateOf(true) }
    var forceScrollNonce by remember(uiState.activeSessionId) { mutableIntStateOf(0) }

    LaunchedEffect(listState, uiState.activeSessionId) {
        snapshotFlow {
            Triple(listState.isScrollInProgress, listState.canScrollForward, isNearBottom)
        }
            .distinctUntilChanged()
            .collect { (scrolling, canForward, nearBottom) ->
                if (scrolling) {
                    followBottom = !canForward || nearBottom
                }
            }
    }

    val lastMsg = uiState.messages.lastOrNull()
    val lastTool = lastMsg?.toolCalls?.lastOrNull()

    LaunchedEffect(
        uiState.activeSessionId,
        followBottom,
        forceScrollNonce,
        listState.layoutInfo.totalItemsCount,
        listState.layoutInfo.viewportSize.height,
        uiState.messages.size,
        lastMsg?.id,
        lastMsg?.content?.length ?: 0,
        lastMsg?.reasoningText?.length ?: 0,
        lastMsg?.toolCalls?.size ?: 0,
        lastMsg?.attachments?.size ?: 0,
        lastTool?.status,
        lastTool?.outputText?.length ?: 0,
        uiState.sessionPendingApprovals.size,
        uiState.isAwaitingFirstAssistantToken,
    ) {
        val total = listState.layoutInfo.totalItemsCount
        if (followBottom && total > 0 && uiState.messages.isNotEmpty() && !listState.isScrollInProgress) {
            listState.scrollToItem(index = total - 1, scrollOffset = Int.MAX_VALUE)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    if (showDrawerMenu) {
                        IconButton(onClick = onOpenDrawer) {
                            BadgedBox(
                                badge = {
                                    if (uiState.runningSessionCount > 0) {
                                        Badge {
                                            Text(uiState.runningSessionCount.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Menu,
                                    contentDescription = stringResource(R.string.nav_sessions_drawer),
                                )
                            }
                        }
                    }
                },
                title = {
                    val nodeLabel = uiState.activeNode?.name ?: stringResource(
                        if (showDebugFeatures) R.string.chat_mock_toggle else R.string.chat_no_node_selected,
                    )
                    val titleModifier = if (showInlineStatusInTitle) {
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = onOpenNodeSwitcher)
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    } else {
                        Modifier
                    }
                    Column(
                        modifier = titleModifier,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = uiState.activeSession?.title ?: stringResource(R.string.nav_chat),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (showInlineStatusInTitle) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                HermesInlineStatusIndicator(
                                    status = uiState.connectionState.toBadgeStatus(),
                                    detailText = if (uiState.connectionState is ConnectionState.Ready) {
                                        null
                                    } else {
                                        uiState.connectionState.toBadgeDetail()
                                    },
                                )
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = nodeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        } else {
                            Text(
                                text = nodeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    if (!showInlineStatusInTitle) {
                        HermesStatusBadge(
                            status = uiState.connectionState.toBadgeStatus(),
                            detailText = uiState.connectionState.toBadgeDetail(),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClick = onOpenNodeSwitcher),
                        )
                    }
                    ApprovalPolicyTopBarButton(
                        approvalMode = uiState.approvalMode,
                        sessionYolo = uiState.isSessionYolo,
                        onClick = onOpenApprovalPolicy,
                    )
                    IconButton(onClick = onOpenWorkspaceFiles) {
                        Icon(
                            imageVector = HermesIcons.FolderOpen,
                            contentDescription = stringResource(R.string.nav_workspace_files),
                        )
                    }
                    if (showInspectorToggle) {
                        IconButton(onClick = onToggleInspector) {
                            BadgedBox(
                                badge = {
                                    if (uiState.pendingApprovals.isNotEmpty()) {
                                        Badge {
                                            Text(uiState.pendingApprovals.size.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = HermesIcons.Inspect,
                                    contentDescription = stringResource(R.string.chat_inspector_toggle),
                                )
                            }
                        }
                    }
                    if (showDrawerMenu) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = HermesIcons.Settings,
                                contentDescription = stringResource(R.string.nav_settings),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 820.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.sessionPendingApprovals.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.sessionPendingApprovals.forEach { approval ->
                                key(approval.key) {
                                    val baseRiskBadge = "${approval.risk.uppercase()} · ${approval.toolName}"
                                    val riskBadge = if (approval.smartDenied) {
                                        "${stringResource(R.string.approval_smart_denied_prefix)} · $baseRiskBadge"
                                    } else {
                                        baseRiskBadge
                                    }
                                    HermesDangerApprovalCard(
                                        riskBadge = riskBadge,
                                        title = stringResource(R.string.approval_title),
                                        rationale = approval.description.ifBlank {
                                            stringResource(R.string.approval_rationale)
                                        },
                                        commandPreview = approval.command.ifBlank { approval.filePath.orEmpty() },
                                        onDecision = { decision -> onApprovalDecision(approval.key, decision) },
                                        allowedChoices = approval.toAllowedDecisions(),
                                        isSubmitting = approval.key in uiState.submittingApprovalKeys ||
                                            approval.status == ApprovalStatus.SUBMITTED,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                }
                            }
                        }
                    }

                    ChatComposerBar(
                        textFieldState = composerState,
                        isStreaming = uiState.isStreaming,
                        showSlashPalette = uiState.showSlashPalette,
                        slashSuggestions = uiState.slashSuggestions,
                        onToggleSlashPalette = onToggleSlashPalette,
                        onDismissSlashPalette = onDismissSlashPalette,
                        onSend = { prompt ->
                            followBottom = true
                            forceScrollNonce++
                            onSendPrompt(prompt)
                        },
                        onSteer = { prompt ->
                            followBottom = true
                            forceScrollNonce++
                            onSteerTurn(prompt)
                        },
                        onStop = onStopStreaming,
                        pendingAttachments = uiState.pendingAttachments,
                        isUploadingAttachments = uiState.isUploadingAttachments,
                        isBusy = uiState.isUploadingAttachments ||
                            uiState.isInterrupting ||
                            uiState.isRewinding,
                        editingMessage = uiState.editingMessage,
                        onCancelEdit = onCancelEditMessage,
                        onPickImages = onPickImages,
                        onPickFiles = onPickFiles,
                        onRemoveAttachment = onRemoveAttachment,
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
            ) {
                if (uiState.hasTopBarActivity) {
                    HermesWavyProgress(
                        linear = true,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                when (val conn = uiState.connectionState) {
                    is ConnectionState.Reconnecting -> {
                        val seconds = ((conn.nextRetryDelayMs + 999L) / 1_000L).toInt().coerceAtLeast(1)
                        HermesReconnectingBanner(
                            attempt = conn.attempt,
                            retryInSeconds = seconds,
                            onRetryNow = onReconnect,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    is ConnectionState.StallProbing -> {
                        HermesReconnectingBanner(
                            attempt = conn.consecutiveFailures,
                            retryInSeconds = 1,
                            onRetryNow = onReconnect,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    else -> Unit
                }

                AnimatedVisibility(visible = uiState.slashOutputNotice != null || uiState.errorBanner != null) {
                    val notice = uiState.errorBanner ?: uiState.slashOutputNotice.orEmpty()
                    val isError = uiState.errorBanner != null
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val conn = uiState.connectionState
                    when {
                        conn is ConnectionState.AuthRequired -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                HermesErrorRecoveryView(
                                    surfaceBadge = conn.closeCode?.let { "WS $it · AUTH" }
                                        ?: stringResource(R.string.error_default_surface),
                                    title = stringResource(R.string.error_default_title),
                                    body = conn.reason,
                                    retryLabel = stringResource(R.string.error_retry_action),
                                    onRetry = onReconnect,
                                    diagnoseLabel = stringResource(R.string.error_diagnose_action),
                                    onDiagnose = onOpenDiagnostics,
                                )
                            }
                        }

                        uiState.messages.isNotEmpty() -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatMessagesList(
                                    messages = uiState.messages,
                                    listState = listState,
                                    isAwaitingFirstToken = uiState.isAwaitingFirstAssistantToken,
                                    isStreaming = uiState.isStreaming,
                                    isRewinding = uiState.isRewinding,
                                    busyAttachmentKeys = busyAttachmentKeys,
                                    onLoadRemoteMedia = onLoadRemoteMedia,
                                    onImageClick = { attachment, bitmap ->
                                        previewImage = attachment to bitmap
                                    },
                                    onFileClick = ::openFileAttachment,
                                    onDownloadAttachment = ::launchDownloadToDevice,
                                    onEditMessage = { msg ->
                                        val restored = onStartEditMessage(msg.id)
                                        if (restored != null) {
                                            composerState.setTextAndPlaceCursorAtEnd(restored)
                                        }
                                    },
                                    onRequestRollback = { msg, followingCount ->
                                        pendingRollbackMessage = msg to followingCount
                                    },
                                    onRequestRegenerate = { msg, followingCount ->
                                        if (followingCount > 0) {
                                            pendingRegenerateMessage = msg to followingCount
                                        } else {
                                            followBottom = true
                                            forceScrollNonce++
                                            onRegenerateMessage(msg.id)
                                        }
                                    },
                                )

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !isNearBottom,
                                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 16.dp, bottom = 12.dp),
                                ) {
                                    SmallFloatingActionButton(
                                        onClick = {
                                            followBottom = true
                                            forceScrollNonce++
                                            scope.launch {
                                                val total = listState.layoutInfo.totalItemsCount
                                                if (total > 0) {
                                                    listState.animateScrollToItem(total - 1)
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = HermesIcons.ArrowDownward,
                                            contentDescription = stringResource(R.string.chat_scroll_to_bottom),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        conn is ConnectionState.Connecting ||
                            conn is ConnectionState.Handshaking ||
                            uiState.isSwitchingNode ||
                            uiState.isBootstrapping ||
                            uiState.openingSessionId != null ||
                            uiState.isCreatingSession -> {
                            val isTransportConnecting = conn is ConnectionState.Connecting ||
                                conn is ConnectionState.Handshaking ||
                                uiState.isSwitchingNode
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                HermesLoadingMorph(
                                    contentDescription = stringResource(R.string.loading_morph_a11y),
                                    size = 64.dp,
                                    contained = true,
                                )
                                Text(
                                    text = stringResource(
                                        if (isTransportConnecting) {
                                            R.string.chat_connecting_title
                                        } else {
                                            R.string.chat_loading_session_title
                                        },
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 16.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (isTransportConnecting) {
                                            R.string.chat_connecting_detail
                                        } else {
                                            R.string.chat_loading_session_detail
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }

                        conn is ConnectionState.Disconnected -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                HermesEmptyStateView(
                                    title = stringResource(R.string.chat_disconnect_title),
                                    body = conn.reason ?: stringResource(R.string.chat_disconnect_body),
                                    primaryActionLabel = stringResource(R.string.chat_reconnect_action),
                                    onPrimaryAction = onReconnect,
                                    secondaryActionLabel = stringResource(
                                        if (showDebugFeatures) R.string.empty_secondary_action else R.string.settings_title,
                                    ),
                                    onSecondaryAction = if (showDebugFeatures) {
                                        { onToggleMockMode(true) }
                                    } else {
                                        onOpenSettings
                                    },
                                )
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val healthPrompt = stringResource(R.string.chat_quick_prompt_health)
                                val dangerPrompt = stringResource(R.string.chat_quick_prompt_danger)
                                HermesEmptyStateView(
                                    title = stringResource(R.string.chat_empty_title),
                                    body = stringResource(
                                        if (showDebugFeatures) R.string.chat_empty_body else R.string.chat_empty_body_release,
                                    ),
                                    primaryActionLabel = healthPrompt,
                                    onPrimaryAction = { onSendPrompt(healthPrompt) },
                                    secondaryActionLabel = if (showDebugFeatures) dangerPrompt else null,
                                    onSecondaryAction = if (showDebugFeatures) {
                                        { onSendPrompt(dangerPrompt) }
                                    } else {
                                        null
                                    },
                                )
                                FlowRow(
                                    modifier = Modifier.padding(top = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AssistChip(
                                        onClick = { onSendPrompt("/status") },
                                        label = { Text("/status") },
                                    )
                                    AssistChip(
                                        onClick = { onSendPrompt("/help") },
                                        label = { Text("/help") },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewImage?.let { (attachment, bitmap) ->
        val busyKey = attachment.remotePath ?: attachment.localUri ?: attachment.id
        ImagePreviewDialog(
            attachment = attachment,
            initialBitmap = bitmap,
            sessionId = uiState.activeSessionId,
            isBusy = busyKey in busyAttachmentKeys,
            onLoadRemoteMedia = onLoadRemoteMedia,
            onSaveImage = { launchDownloadToDevice(attachment) },
            onShareImage = { launchOpenOrShare(attachment, shareOnly = true) },
            onDismiss = { previewImage = null },
        )
    }

    pendingRollbackMessage?.let { (target, followingCount) ->
        AlertDialog(
            onDismissRequest = { pendingRollbackMessage = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_rollback_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.chat_rollback_dialog_body, followingCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRollbackMessage = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRollbackMessage = null
                        onRewindToMessage(target.id) { restored ->
                            composerState.setTextAndPlaceCursorAtEnd(restored)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.chat_rollback_confirm))
                }
            },
        )
    }

    pendingRegenerateMessage?.let { (target, followingCount) ->
        AlertDialog(
            onDismissRequest = { pendingRegenerateMessage = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_regenerate_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.chat_regenerate_dialog_body, followingCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRegenerateMessage = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRegenerateMessage = null
                        followBottom = true
                        forceScrollNonce++
                        onRegenerateMessage(target.id)
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.chat_regenerate_confirm))
                }
            },
        )
    }

    if (previewFileState !is WorkspaceFilePreviewState.Idle) {
        val activeAttachment = previewFileAttachment
        val busyKey = activeAttachment?.let { it.remotePath ?: it.localUri ?: it.id }
        Dialog(
            onDismissRequest = {
                previewFileAttachment = null
                previewFileState = WorkspaceFilePreviewState.Idle
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 20.dp),
            ) {
                WorkspaceFilePreviewCard(
                    previewState = previewFileState,
                    isSavingOrSharing = busyKey != null && busyKey in busyAttachmentKeys,
                    onToggleMarkdownMode = {
                        val current = previewFileState
                        if (current is WorkspaceFilePreviewState.Text) {
                            previewFileState = current.copy(renderMarkdown = !current.renderMarkdown)
                        }
                    },
                    onSaveToDownloads = {
                        activeAttachment?.let(::launchDownloadToDevice)
                    },
                    onShareFile = {
                        activeAttachment?.let { launchOpenOrShare(it, shareOnly = true) }
                    },
                    onCopiedNotice = { fileName ->
                        onReportActionNotice(resources.getString(R.string.files_copied_notice, fileName))
                    },
                    onClose = {
                        previewFileAttachment = null
                        previewFileState = WorkspaceFilePreviewState.Idle
                    },
                    onRetry = activeAttachment?.let { { openFileAttachment(it) } },
                )
            }
        }
    }
}

@Composable
private fun ApprovalPolicyTopBarButton(
    approvalMode: ApprovalMode,
    sessionYolo: Boolean,
    onClick: () -> Unit,
) {
    val extended = HermesTheme.extendedColors
    val a11yLabel = stringResource(
        when {
            approvalMode == ApprovalMode.OFF -> R.string.approval_policy_action_global_yolo_a11y
            sessionYolo -> R.string.approval_policy_action_session_yolo_a11y
            approvalMode == ApprovalMode.SMART -> R.string.approval_policy_action_smart_a11y
            else -> R.string.approval_policy_action_manual_a11y
        },
    )
    when {
        approvalMode == ApprovalMode.OFF -> {
            FilledTonalIconButton(
                onClick = onClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extended.dangerApprovalContainer,
                    contentColor = extended.dangerApproval,
                ),
            ) {
                Icon(imageVector = HermesIcons.Yolo, contentDescription = a11yLabel)
            }
        }
        sessionYolo -> {
            FilledTonalIconButton(
                onClick = onClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extended.warningContainer,
                    contentColor = extended.warning,
                ),
            ) {
                Icon(imageVector = HermesIcons.Yolo, contentDescription = a11yLabel)
            }
        }
        approvalMode == ApprovalMode.SMART -> {
            FilledTonalIconButton(
                onClick = onClick,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = extended.thinkingContainer,
                    contentColor = extended.thinkingAccent,
                ),
            ) {
                Icon(imageVector = HermesIcons.SmartApproval, contentDescription = a11yLabel)
            }
        }
        else -> {
            IconButton(onClick = onClick) {
                Icon(imageVector = HermesIcons.Security, contentDescription = a11yLabel)
            }
        }
    }
}

@Composable
private fun ChatMessagesList(
    messages: List<ChatMessage>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isAwaitingFirstToken: Boolean,
    isStreaming: Boolean,
    isRewinding: Boolean,
    busyAttachmentKeys: Set<String>,
    onLoadRemoteMedia: suspend (String, String?) -> ByteArray?,
    onImageClick: (ChatAttachment, Bitmap?) -> Unit,
    onFileClick: (ChatAttachment) -> Unit,
    onDownloadAttachment: (ChatAttachment) -> Unit,
    onEditMessage: (ChatMessage) -> Unit,
    onRequestRollback: (ChatMessage, Int) -> Unit,
    onRequestRegenerate: (ChatMessage, Int) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
            val followingCount = (messages.size - index - 1).coerceAtLeast(0)
            val hasPrecedingUser = remember(messages, index) {
                (index - 1 downTo 0).any { messages[it].role == ChatRole.USER }
            }
            ChatMessageBubble(
                message = msg,
                canMutateTurn = !isStreaming && !isRewinding,
                hasPrecedingUser = hasPrecedingUser,
                busyAttachmentKeys = busyAttachmentKeys,
                onLoadRemoteMedia = onLoadRemoteMedia,
                onImageClick = onImageClick,
                onFileClick = onFileClick,
                onDownloadAttachment = onDownloadAttachment,
                onEditClick = { onEditMessage(msg) },
                onRollbackClick = { onRequestRollback(msg, followingCount) },
                onRegenerateClick = { onRequestRegenerate(msg, followingCount) },
            )
        }
        if (isAwaitingFirstToken) {
            item(key = "__chat_awaiting_reply__") {
                AwaitingAssistantReplyBubble()
            }
        }
        item(key = "__chat_bottom_anchor__") {
            Spacer(modifier = Modifier.height(1.dp))
        }
    }
}

@Composable
private fun AwaitingAssistantReplyBubble() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 820.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HermesLoadingMorph(
                    contentDescription = stringResource(R.string.loading_morph_a11y),
                    size = 18.dp,
                )
                Text(
                    text = stringResource(R.string.chat_role_hermes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.chat_waiting_reply),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    canMutateTurn: Boolean,
    hasPrecedingUser: Boolean,
    busyAttachmentKeys: Set<String>,
    onLoadRemoteMedia: suspend (String, String?) -> ByteArray?,
    onImageClick: (ChatAttachment, Bitmap?) -> Unit,
    onFileClick: (ChatAttachment) -> Unit,
    onDownloadAttachment: (ChatAttachment) -> Unit,
    onEditClick: () -> Unit,
    onRollbackClick: () -> Unit,
    onRegenerateClick: () -> Unit,
) {
    val isUser = message.role == ChatRole.USER
    val isSystem = message.role == ChatRole.SYSTEM

    if (isSystem) {
        val sysContext = LocalContext.current
        val sysHaptic = LocalHapticFeedback.current
        var sysCopied by remember { mutableStateOf(false) }
        val showSysCopy = message.content.contains('\n') || message.content.length > 80

        LaunchedEffect(sysCopied) {
            if (sysCopied) {
                delay(1_800L)
                sysCopied = false
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(
                    start = 12.dp,
                    end = if (showSysCopy) 2.dp else 12.dp,
                    top = if (showSysCopy) 4.dp else 8.dp,
                    bottom = if (showSysCopy) 4.dp else 8.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = if (showSysCopy) Alignment.Top else Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = HermesIcons.Steer,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = if (showSysCopy) 10.dp else 0.dp)
                        .size(16.dp),
                )
                SelectionContainer(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = if (showSysCopy) 6.dp else 0.dp),
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (showSysCopy) {
                    IconButton(
                        onClick = {
                            val cm = sysContext.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("hermes-command-output", message.content))
                            sysHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sysCopied = true
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (sysCopied) HermesIcons.Check else HermesIcons.Copy,
                            contentDescription = stringResource(
                                if (sysCopied) R.string.chat_code_copied else R.string.chat_msg_copy_a11y,
                            ),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        return
    }

    val containerColor = if (isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (isUser) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = if (isUser) 520.dp else 820.dp),
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            contentColor = contentColor,
            border = if (!isUser) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            } else {
                null
            },
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (isUser) R.string.chat_role_you else R.string.chat_role_hermes,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.weight(1f),
                    )
                    when (message.status) {
                        MessageStatus.STREAMING -> {
                            HermesLoadingMorph(
                                contentDescription = stringResource(R.string.loading_morph_a11y),
                                size = 20.dp,
                            )
                        }
                        MessageStatus.INTERRUPTED -> {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = HermesTheme.extendedColors.warningContainer,
                                contentColor = HermesTheme.extendedColors.onWarningContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_interrupted_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        MessageStatus.ERROR -> {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_error_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        MessageStatus.COMPLETE -> Unit
                    }
                }

                if (message.reasoningText.isNotBlank()) {
                    ThinkingSectionCard(
                        reasoningText = message.reasoningText,
                        isStreaming = message.status == MessageStatus.STREAMING && message.content.isBlank(),
                    )
                }

                if (message.toolCalls.isNotEmpty()) {
                    ToolCallGroupSection(steps = message.toolCalls)
                }

                if (isUser && message.attachments.isNotEmpty()) {
                    MessageAttachmentsStrip(
                        attachments = message.attachments,
                        sessionId = message.sessionId,
                        busyAttachmentKeys = busyAttachmentKeys,
                        onLoadRemoteMedia = onLoadRemoteMedia,
                        onImageClick = onImageClick,
                        onFileClick = onFileClick,
                        onDownloadAttachment = onDownloadAttachment,
                    )
                }

                if (message.content.isNotBlank()) {
                    if (isUser) {
                        SelectionContainer {
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    } else {
                        ChatMarkdownView(markdown = message.content)
                    }
                }

                if (!isUser && message.attachments.isNotEmpty()) {
                    MessageAttachmentsStrip(
                        attachments = message.attachments,
                        sessionId = message.sessionId,
                        busyAttachmentKeys = busyAttachmentKeys,
                        onLoadRemoteMedia = onLoadRemoteMedia,
                        onImageClick = onImageClick,
                        onFileClick = onFileClick,
                        onDownloadAttachment = onDownloadAttachment,
                    )
                }

                if (!message.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = message.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                val usage = message.usage
                if (usage != null && message.status == MessageStatus.COMPLETE) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = stringResource(
                            R.string.chat_usage_format,
                            usage.inputTokens,
                            usage.outputTokens,
                            usage.reasoningTokens,
                        ),
                        style = HermesTheme.codeTypography.telemetry,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (message.status != MessageStatus.STREAMING) {
            val copyText = if (isUser) {
                message.content
            } else {
                message.content.ifBlank { message.reasoningText.ifBlank { message.errorMessage.orEmpty() } }
            }
            val showRow = if (isUser) {
                true
            } else {
                copyText.isNotBlank() || hasPrecedingUser
            }
            if (showRow) {
                MessageActionsRow(
                    isUser = isUser,
                    copyText = copyText,
                    canMutateTurn = canMutateTurn,
                    showRegenerate = !isUser && hasPrecedingUser,
                    onEditClick = onEditClick,
                    onRollbackClick = onRollbackClick,
                    onRegenerateClick = onRegenerateClick,
                )
            }
        }
    }
}

@Composable
private fun MessageActionsRow(
    isUser: Boolean,
    copyText: String,
    canMutateTurn: Boolean,
    showRegenerate: Boolean,
    onEditClick: () -> Unit,
    onRollbackClick: () -> Unit,
    onRegenerateClick: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_800L)
            copied = false
        }
    }

    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (copyText.isNotBlank()) {
            IconButton(
                onClick = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("hermes-message", copyText))
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    copied = true
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (copied) HermesIcons.Check else HermesIcons.Copy,
                    contentDescription = stringResource(
                        if (copied) R.string.chat_code_copied else R.string.chat_msg_copy_a11y,
                    ),
                    tint = if (copied) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (isUser) {
            IconButton(
                onClick = onEditClick,
                enabled = canMutateTurn,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.Edit,
                    contentDescription = stringResource(R.string.chat_msg_edit_a11y),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onRollbackClick,
                enabled = canMutateTurn,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.Undo,
                    contentDescription = stringResource(R.string.chat_msg_rollback_a11y),
                    modifier = Modifier.size(18.dp),
                )
            }
        } else if (showRegenerate) {
            IconButton(
                onClick = onRegenerateClick,
                enabled = canMutateTurn,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = HermesIcons.Replay,
                    contentDescription = stringResource(R.string.chat_msg_regenerate_a11y),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
