package moe.okay.hermes_master.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import moe.okay.hermes_master.core.designsystem.components.HermesApprovalDecision
import moe.okay.hermes_master.core.model.ApprovalMode
import moe.okay.hermes_master.core.model.ChatMessage
import moe.okay.hermes_master.core.model.ComposerAttachment
import moe.okay.hermes_master.core.model.ConnectionState
import moe.okay.hermes_master.core.model.DownloadedFilePayload
import moe.okay.hermes_master.core.model.HermesUserPreferences
import moe.okay.hermes_master.core.model.OutgoingAttachmentPayload
import moe.okay.hermes_master.core.model.PendingApproval
import moe.okay.hermes_master.core.model.SessionSummary
import moe.okay.hermes_master.core.model.SlashCommandItem
import moe.okay.hermes_master.core.model.WorkspaceFileTextPreview
import moe.okay.hermes_master.core.storage.AttachmentReader
import moe.okay.hermes_master.data.hermes.HermesRepository
import moe.okay.hermes_master.data.hermes.SessionOrdering

private data class ClientChatSnapshot(
    val connectionState: ConnectionState,
    val sessions: List<SessionSummary>,
    val activeSessionId: String?,
    val messagesBySession: Map<String, List<ChatMessage>>,
    val pendingApprovals: List<PendingApproval>,
    val approvalMode: ApprovalMode,
    val slashCommands: List<SlashCommandItem>,
    val isBootstrapping: Boolean = false,
    val loadingSessionId: String? = null,
)

private data class LocalChatControls(
    val slashSuggestions: List<SlashCommandItem> = emptyList(),
    val showSlashPalette: Boolean = false,
    val pendingComposerPrefill: String? = null,
    val slashOutputNotice: String? = null,
    val errorBanner: String? = null,
    val submittingApprovalKeys: Set<String> = emptySet(),
    val mutatingSessionIds: Set<String> = emptySet(),
    val interruptingSessionIds: Set<String> = emptySet(),
    val isUpdatingApprovalPolicy: Boolean = false,
    val pendingAttachments: List<ComposerAttachment> = emptyList(),
    val isUploadingAttachments: Boolean = false,
    val openingSessionId: String? = null,
    val isCreatingSession: Boolean = false,
    val isRefreshingSessions: Boolean = false,
    val isSendingPrompt: Boolean = false,
    val isSwitchingNode: Boolean = false,
    val editingMessage: EditingMessageTarget? = null,
    val isRewinding: Boolean = false,
)

class ChatViewModel(
    private val repository: HermesRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalChatControls())
    private var slashSuggestJob: Job? = null
    private var lastSlashPrefix: String? = null
    private var selectSessionJob: Job? = null
    private var lastSessionsRefreshMs: Long = 0L

    private val clientSnapshot = combine(
        combine(
            repository.observeFromActiveClient { it.connectionState },
            repository.observeFromActiveClient { it.sessions },
            repository.observeFromActiveClient { it.activeSessionId },
            repository.observeFromActiveClient { it.messagesBySession },
            repository.observeFromActiveClient { it.pendingApprovals },
        ) { connectionState, sessions, activeSessionId, messagesBySession, pendingApprovals ->
            ClientChatSnapshot(
                connectionState = connectionState,
                sessions = sessions,
                activeSessionId = activeSessionId,
                messagesBySession = messagesBySession,
                pendingApprovals = pendingApprovals,
                approvalMode = ApprovalMode.MANUAL,
                slashCommands = emptyList(),
            )
        },
        repository.observeFromActiveClient { it.approvalMode },
        repository.observeFromActiveClient { it.slashCommands },
        repository.observeFromActiveClient { it.isBootstrapping },
        repository.observeFromActiveClient { it.loadingSessionId },
    ) { snapshot, approvalMode, slashCommands, isBootstrapping, loadingSessionId ->
        snapshot.copy(
            approvalMode = approvalMode,
            slashCommands = slashCommands,
            isBootstrapping = isBootstrapping,
            loadingSessionId = loadingSessionId,
        )
    }

    val uiState: StateFlow<ChatUiState> = combine(
        repository.preferences,
        clientSnapshot,
        localControls,
    ) { prefs: HermesUserPreferences, snap: ClientChatSnapshot, local: LocalChatControls ->
        val preferredSessionId = prefs.activeNode?.let { node ->
            prefs.lastActiveSessionIdFor(node.id, prefs.activeProfile)
        }
        val resolvedSessionId = snap.activeSessionId?.takeIf { it.isNotBlank() }
            ?: SessionOrdering.pickInitialSessionId(
                sessions = snap.sessions,
                currentActiveSessionId = null,
                preferredSessionId = preferredSessionId,
            )
        val messages = if (resolvedSessionId != null) {
            snap.messagesBySession[resolvedSessionId].orEmpty()
        } else {
            emptyList()
        }
        val activeApprovals = snap.pendingApprovals.filter { it.isActionable() }
        val waitingApprovalSessionIds = activeApprovals
            .mapNotNull { it.sessionId.takeIf(String::isNotBlank) }
            .toSet()
        val enrichedSessions = if (waitingApprovalSessionIds.isEmpty()) {
            snap.sessions
        } else {
            snap.sessions.map { session ->
                if (session.sessionId in waitingApprovalSessionIds && !session.waitingForInput) {
                    session.copy(waitingForInput = true)
                } else {
                    session
                }
            }
        }
        val activeSession = enrichedSessions.firstOrNull { it.sessionId == resolvedSessionId }
        val sessionApprovals = activeApprovals.filter {
            resolvedSessionId == null || it.sessionId == resolvedSessionId || it.sessionId.isBlank()
        }
        val suggestions = if (local.slashSuggestions.isNotEmpty() || local.showSlashPalette) {
            local.slashSuggestions.ifEmpty { snap.slashCommands }
        } else {
            snap.slashCommands
        }

        ChatUiState(
            connectionState = snap.connectionState,
            nodes = prefs.nodes,
            activeNode = prefs.activeNode,
            useMockMode = prefs.useMockMode,
            sessions = enrichedSessions,
            activeSessionId = resolvedSessionId,
            activeSession = activeSession,
            messages = messages,
            pendingApprovals = activeApprovals,
            sessionPendingApprovals = sessionApprovals,
            approvalMode = snap.approvalMode,
            isUpdatingApprovalPolicy = local.isUpdatingApprovalPolicy,
            slashCommands = snap.slashCommands,
            slashSuggestions = suggestions,
            showSlashPalette = local.showSlashPalette,
            isStreaming = messages.hasStreamingTurn() || activeSession?.running == true,
            pendingAttachments = local.pendingAttachments,
            isUploadingAttachments = local.isUploadingAttachments,
            pendingComposerPrefill = local.pendingComposerPrefill,
            slashOutputNotice = local.slashOutputNotice,
            errorBanner = local.errorBanner,
            submittingApprovalKeys = local.submittingApprovalKeys,
            mutatingSessionIds = local.mutatingSessionIds,
            isBootstrapping = snap.isBootstrapping,
            isRefreshingSessions = local.isRefreshingSessions,
            openingSessionId = local.openingSessionId ?: snap.loadingSessionId,
            isCreatingSession = local.isCreatingSession,
            isSendingPrompt = local.isSendingPrompt,
            isInterrupting = resolvedSessionId != null && resolvedSessionId in local.interruptingSessionIds,
            isSwitchingNode = local.isSwitchingNode,
            editingMessage = local.editingMessage,
            isRewinding = local.isRewinding,
            sessionTokenTotals = messages.accumulateTokenUsage(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ChatUiState(),
    )

    fun ensureConnected() {
        viewModelScope.launch {
            repository.ensureConnectedActiveNode()
        }
    }

    fun reconnect() {
        viewModelScope.launch {
            localControls.update { it.copy(errorBanner = null) }
            repository.connectActiveNode()
        }
    }

    fun refreshSessions() {
        if (localControls.value.isRefreshingSessions) return
        viewModelScope.launch {
            localControls.update { it.copy(isRefreshingSessions = true) }
            try {
                repository.activeClient.value.refreshSessions()
                    .onSuccess { lastSessionsRefreshMs = System.currentTimeMillis() }
            } finally {
                localControls.update { it.copy(isRefreshingSessions = false) }
            }
        }
    }

    fun refreshSessionsIfStale() {
        val now = System.currentTimeMillis()
        if (lastSessionsRefreshMs > 0L && now - lastSessionsRefreshMs < SESSIONS_REFRESH_TTL_MS) {
            return
        }
        val hasSessions = uiState.value.sessions.isNotEmpty()
        viewModelScope.launch {
            if (!hasSessions) {
                localControls.update { it.copy(isRefreshingSessions = true) }
            }
            try {
                repository.activeClient.value.refreshSessions()
                    .onSuccess { lastSessionsRefreshMs = System.currentTimeMillis() }
            } finally {
                if (!hasSessions) {
                    localControls.update { it.copy(isRefreshingSessions = false) }
                }
            }
        }
    }

    fun selectNode(nodeId: String) {
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    showSlashPalette = false,
                    editingMessage = null,
                    isSwitchingNode = true,
                )
            }
            try {
                repository.switchNode(nodeId)
            } finally {
                localControls.update { it.copy(isSwitchingNode = false) }
            }
        }
    }

    fun setMockMode(enabled: Boolean) {
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    showSlashPalette = false,
                    editingMessage = null,
                    isSwitchingNode = true,
                )
            }
            try {
                repository.setMockMode(enabled)
            } finally {
                localControls.update { it.copy(isSwitchingNode = false) }
            }
        }
    }

    fun createSession(title: String? = null) {
        if (localControls.value.isCreatingSession) return
        viewModelScope.launch {
            localControls.update {
                it.copy(errorBanner = null, editingMessage = null, isCreatingSession = true)
            }
            try {
                repository.activeClient.value.createSession(title)
                    .onFailure { err ->
                        localControls.update { it.copy(errorBanner = err.message ?: "Failed to create session") }
                    }
            } finally {
                localControls.update { it.copy(isCreatingSession = false) }
            }
        }
    }

    fun selectSession(sessionId: String) {
        val client = repository.activeClient.value
        if (sessionId == client.activeSessionId.value) return
        selectSessionJob?.cancel()
        val hasCachedMessages = !client.messagesBySession.value[sessionId].isNullOrEmpty()
        localControls.update {
            it.copy(
                errorBanner = null,
                editingMessage = null,
                openingSessionId = if (hasCachedMessages) null else sessionId,
            )
        }
        selectSessionJob = viewModelScope.launch {
            try {
                client.openSession(sessionId)
                    .onFailure { err ->
                        localControls.update { it.copy(errorBanner = err.message ?: "Failed to open session") }
                    }
            } finally {
                localControls.update { state ->
                    if (state.openingSessionId == sessionId) {
                        state.copy(openingSessionId = null)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun togglePinSession(sessionId: String) {
        val current = uiState.value.sessions.firstOrNull { it.sessionId == sessionId } ?: return
        if (sessionId in localControls.value.mutatingSessionIds) return
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    mutatingSessionIds = it.mutatingSessionIds + sessionId,
                )
            }
            repository.activeClient.value.setSessionPinned(sessionId, !current.pinned)
                .onFailure { err ->
                    localControls.update { it.copy(errorBanner = err.message ?: "Failed to update session pin") }
                }
            localControls.update {
                it.copy(mutatingSessionIds = it.mutatingSessionIds - sessionId)
            }
        }
    }

    fun deleteSession(sessionId: String) {
        if (sessionId in localControls.value.mutatingSessionIds) return
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    mutatingSessionIds = it.mutatingSessionIds + sessionId,
                )
            }
            repository.activeClient.value.deleteSession(sessionId)
                .onFailure { err ->
                    localControls.update { it.copy(errorBanner = err.message ?: "Failed to delete session") }
                }
            localControls.update {
                it.copy(mutatingSessionIds = it.mutatingSessionIds - sessionId)
            }
        }
    }

    fun onComposerChanged(rawText: String) {
        val prefix = SlashCommandHelper.extractActiveSlashPrefix(rawText)
        if (prefix == null) {
            lastSlashPrefix = null
            slashSuggestJob?.cancel()
            slashSuggestJob = null
            if (localControls.value.showSlashPalette) {
                localControls.update { it.copy(showSlashPalette = false, slashSuggestions = emptyList()) }
            }
            return
        }
        lastSlashPrefix = prefix
        val cached = SlashCommandHelper.filterSuggestions(
            prefix = prefix,
            commands = repository.activeClient.value.slashCommands.value,
        )
        localControls.update {
            it.copy(
                showSlashPalette = true,
                slashSuggestions = cached,
            )
        }
        slashSuggestJob?.cancel()
        slashSuggestJob = viewModelScope.launch {
            delay(SLASH_SUGGEST_DEBOUNCE_MS)
            val sessionId = uiState.value.activeSessionId
            repository.activeClient.value.fetchSlashSuggestions(prefix, sessionId)
                .onSuccess { remote ->
                    if (remote.isNotEmpty() &&
                        lastSlashPrefix == prefix &&
                        localControls.value.showSlashPalette
                    ) {
                        localControls.update { it.copy(slashSuggestions = remote) }
                    }
                }
        }
    }

    fun consumeComposerPrefill() {
        localControls.update { it.copy(pendingComposerPrefill = null) }
    }

    fun toggleSlashPalette() {
        val next = !localControls.value.showSlashPalette
        localControls.update {
            it.copy(
                showSlashPalette = next,
                slashSuggestions = if (next) repository.activeClient.value.slashCommands.value else emptyList(),
            )
        }
    }

    fun dismissSlashPalette() {
        localControls.update { it.copy(showSlashPalette = false) }
    }

    fun dismissNotice() {
        localControls.update { it.copy(slashOutputNotice = null, errorBanner = null) }
    }

    fun startEditingMessage(messageId: String): String? {
        if (uiState.value.isStreaming || localControls.value.isRewinding) return null
        val messages = uiState.value.messages
        val idx = messages.indexOfFirst { it.id == messageId && it.role == moe.okay.hermes_master.core.model.ChatRole.USER }
        if (idx < 0) return null
        val msg = messages[idx]
        val affected = (messages.size - idx - 1).coerceAtLeast(0)
        localControls.update {
            it.copy(
                editingMessage = EditingMessageTarget(
                    messageId = msg.id,
                    originalText = msg.content,
                    affectedMessageCount = affected,
                ),
                errorBanner = null,
            )
        }
        return msg.content
    }

    fun cancelEditingMessage() {
        localControls.update { it.copy(editingMessage = null) }
    }

    fun rewindToMessage(messageId: String, onRestoredText: (String) -> Unit) {
        if (uiState.value.isStreaming || localControls.value.isRewinding) return
        val sessionId = uiState.value.activeSessionId ?: return
        localControls.update { it.copy(isRewinding = true, editingMessage = null, errorBanner = null) }
        viewModelScope.launch {
            try {
                repository.activeClient.value.rewindToMessage(sessionId, messageId)
                    .onSuccess { restoredText -> onRestoredText(restoredText) }
                    .onFailure { err ->
                        localControls.update {
                            it.copy(errorBanner = err.message ?: "Failed to rewind message")
                        }
                    }
            } finally {
                localControls.update { it.copy(isRewinding = false) }
            }
        }
    }

    fun submitEditedMessage(
        rawText: String,
        payloads: List<OutgoingAttachmentPayload> = emptyList(),
        onSentSuccess: () -> Unit = {},
    ) {
        val target = localControls.value.editingMessage ?: return
        val sessionId = uiState.value.activeSessionId ?: return
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() && payloads.isEmpty()) return
        if (uiState.value.isStreaming || localControls.value.isRewinding) return

        localControls.update {
            it.copy(
                isRewinding = true,
                isSendingPrompt = true,
                isUploadingAttachments = payloads.isNotEmpty(),
                showSlashPalette = false,
                errorBanner = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.activeClient.value.editAndResendMessage(
                    sessionId = sessionId,
                    targetMessageId = target.messageId,
                    newText = trimmed,
                    attachments = payloads,
                ).onSuccess {
                    localControls.update {
                        it.copy(
                            editingMessage = null,
                            pendingAttachments = emptyList(),
                        )
                    }
                    onSentSuccess()
                }.onFailure { err ->
                    localControls.update {
                        it.copy(errorBanner = err.message ?: "Failed to edit and resend message")
                    }
                }
            } finally {
                localControls.update {
                    it.copy(
                        isRewinding = false,
                        isSendingPrompt = false,
                        isUploadingAttachments = false,
                    )
                }
            }
        }
    }

    fun regenerateAssistantMessage(assistantMessageId: String) {
        if (uiState.value.isStreaming || localControls.value.isRewinding) return
        val sessionId = uiState.value.activeSessionId ?: return
        val messages = uiState.value.messages
        val assistantIdx = messages.indexOfFirst {
            it.id == assistantMessageId && it.role == moe.okay.hermes_master.core.model.ChatRole.ASSISTANT
        }
        if (assistantIdx < 0) return
        val precedingUser = (assistantIdx - 1 downTo 0)
            .map { messages[it] }
            .firstOrNull { it.role == moe.okay.hermes_master.core.model.ChatRole.USER }
            ?: return

        localControls.update {
            it.copy(
                isRewinding = true,
                isSendingPrompt = true,
                editingMessage = null,
                errorBanner = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.activeClient.value.editAndResendMessage(
                    sessionId = sessionId,
                    targetMessageId = precedingUser.id,
                    newText = precedingUser.content,
                ).onFailure { err ->
                    localControls.update {
                        it.copy(errorBanner = err.message ?: "Failed to regenerate reply")
                    }
                }
            } finally {
                localControls.update {
                    it.copy(isRewinding = false, isSendingPrompt = false)
                }
            }
        }
    }

    fun addAttachments(items: List<ComposerAttachment>, maxReachedError: String) {
        if (items.isEmpty()) return
        localControls.update { state ->
            val existingUris = state.pendingAttachments.mapTo(HashSet()) { it.uriString }
            val merged = state.pendingAttachments.toMutableList()
            var hitCap = false
            for (item in items) {
                if (item.uriString in existingUris) continue
                if (merged.size >= AttachmentReader.MAX_ATTACHMENTS_PER_MESSAGE) {
                    hitCap = true
                    break
                }
                existingUris.add(item.uriString)
                merged.add(item)
            }
            state.copy(
                pendingAttachments = merged,
                errorBanner = if (hitCap) maxReachedError else state.errorBanner,
            )
        }
    }

    fun removeAttachment(attachmentId: String) {
        localControls.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun reportAttachmentError(message: String) {
        localControls.update { it.copy(errorBanner = message) }
    }

    fun reportActionNotice(message: String) {
        localControls.update { it.copy(slashOutputNotice = message) }
    }

    suspend fun loadRemoteMediaBytes(remotePath: String, sessionId: String? = null): ByteArray? =
        repository.activeClient.value.fetchRemoteMediaBytes(
            remotePath = remotePath,
            sessionId = sessionId ?: uiState.value.activeSessionId,
        ).getOrNull()

    suspend fun downloadRemoteFile(
        remotePath: String,
        sessionId: String? = null,
    ): Result<DownloadedFilePayload> =
        repository.activeClient.value.downloadRemoteFile(
            remotePath = remotePath,
            sessionId = sessionId ?: uiState.value.activeSessionId,
        )

    suspend fun readRemoteTextPreview(
        remotePath: String,
        sessionId: String? = null,
    ): Result<WorkspaceFileTextPreview> =
        repository.activeClient.value.readWorkspaceFileText(
            path = remotePath,
            sessionId = sessionId ?: uiState.value.activeSessionId,
        )

    fun sendPromptWithPayloads(
        rawText: String,
        payloads: List<OutgoingAttachmentPayload>,
        onSentSuccess: () -> Unit = {},
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() && payloads.isEmpty()) return

        localControls.update {
            it.copy(
                showSlashPalette = false,
                errorBanner = null,
                isSendingPrompt = true,
                isUploadingAttachments = payloads.isNotEmpty(),
            )
        }
        viewModelScope.launch {
            try {
                val client = repository.activeClient.value
                val sessionId = uiState.value.activeSessionId
                    ?: client.createSession().getOrElse { err ->
                        localControls.update {
                            it.copy(
                                errorBanner = err.message ?: "Unable to start session",
                            )
                        }
                        return@launch
                    }.sessionId

                client.sendPrompt(sessionId, trimmed, payloads)
                    .onSuccess {
                        localControls.update {
                            it.copy(pendingAttachments = emptyList())
                        }
                        onSentSuccess()
                    }
                    .onFailure { err ->
                        localControls.update {
                            it.copy(errorBanner = err.message ?: "Failed to send prompt")
                        }
                    }
            } finally {
                localControls.update {
                    it.copy(
                        isSendingPrompt = false,
                        isUploadingAttachments = false,
                    )
                }
            }
        }
    }

    fun setUploadingAttachments(uploading: Boolean) {
        localControls.update { it.copy(isUploadingAttachments = uploading) }
    }

    fun sendOrDispatch(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        localControls.update {
            it.copy(
                showSlashPalette = false,
                errorBanner = null,
                isSendingPrompt = true,
            )
        }
        viewModelScope.launch {
            try {
                val client = repository.activeClient.value
                val sessionId = uiState.value.activeSessionId
                    ?: client.createSession().getOrElse { err ->
                        localControls.update { it.copy(errorBanner = err.message ?: "Unable to start session") }
                        return@launch
                    }.sessionId

                if (SlashCommandHelper.isSlashCommandSubmission(trimmed) &&
                    SlashCommandHelper.shouldDispatchAsRpcSlash(trimmed)
                ) {
                    client.dispatchSlashCommand(trimmed, sessionId)
                        .onSuccess { result ->
                            if (result.type == "prefill" && !result.message.isNullOrBlank()) {
                                localControls.update {
                                    it.copy(
                                        pendingComposerPrefill = result.message,
                                        slashOutputNotice = result.notice,
                                    )
                                }
                            } else if (!result.appendedToTranscript || !result.notice.isNullOrBlank()) {
                                val summary = result.notice
                                    ?: result.output
                                    ?: result.message
                                    ?: result.display
                                    ?: "Executed $trimmed"
                                localControls.update { it.copy(slashOutputNotice = summary) }
                            }
                        }
                        .onFailure { err ->
                            localControls.update {
                                it.copy(errorBanner = err.message ?: "Slash command failed")
                            }
                        }
                } else {
                    client.sendPrompt(sessionId, trimmed)
                        .onFailure { err ->
                            localControls.update { it.copy(errorBanner = err.message ?: "Failed to send prompt") }
                        }
                }
            } finally {
                localControls.update { it.copy(isSendingPrompt = false) }
            }
        }
    }

    fun steerActiveTurn(rawText: String) {
        val trimmed = rawText.trim()
        val sessionId = uiState.value.activeSessionId ?: return
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            localControls.update { it.copy(showSlashPalette = false, errorBanner = null) }
            repository.activeClient.value.steerSession(sessionId, trimmed)
                .onFailure { err ->
                    localControls.update { it.copy(errorBanner = err.message ?: "Failed to steer turn") }
                }
        }
    }

    fun interruptActiveTurn() {
        val sessionId = uiState.value.activeSessionId ?: return
        if (sessionId in localControls.value.interruptingSessionIds) return
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    interruptingSessionIds = it.interruptingSessionIds + sessionId,
                )
            }
            try {
                repository.activeClient.value.interruptSession(sessionId)
                    .onFailure { err ->
                        localControls.update { it.copy(errorBanner = err.message ?: "Failed to interrupt turn") }
                    }
            } finally {
                localControls.update {
                    it.copy(interruptingSessionIds = it.interruptingSessionIds - sessionId)
                }
            }
        }
    }

    fun respondApproval(approvalKey: String, decision: HermesApprovalDecision) {
        viewModelScope.launch {
            localControls.update {
                it.copy(
                    errorBanner = null,
                    submittingApprovalKeys = it.submittingApprovalKeys + approvalKey,
                )
            }
            repository.activeClient.value.respondApproval(
                approvalKey = approvalKey,
                choice = decision.toApprovalChoice(),
            ).onFailure { err ->
                localControls.update { it.copy(errorBanner = err.message ?: "Approval response failed") }
            }
            localControls.update {
                it.copy(submittingApprovalKeys = it.submittingApprovalKeys - approvalKey)
            }
        }
    }

    fun setSessionYolo(enabled: Boolean, notice: String? = null) {
        if (localControls.value.isUpdatingApprovalPolicy) return
        viewModelScope.launch {
            localControls.update { it.copy(errorBanner = null, isUpdatingApprovalPolicy = true) }
            val client = repository.activeClient.value
            val sessionId = uiState.value.activeSessionId
                ?: client.createSession().getOrElse { err ->
                    localControls.update {
                        it.copy(
                            isUpdatingApprovalPolicy = false,
                            errorBanner = err.message ?: "Unable to create session for YOLO",
                        )
                    }
                    return@launch
                }.sessionId

            client.setSessionYolo(sessionId, enabled)
                .onSuccess {
                    if (!notice.isNullOrBlank()) {
                        localControls.update { it.copy(slashOutputNotice = notice) }
                    }
                }
                .onFailure { err ->
                    localControls.update { it.copy(errorBanner = err.message ?: "Failed to update session YOLO") }
                }
            localControls.update { it.copy(isUpdatingApprovalPolicy = false) }
        }
    }

    fun setApprovalMode(mode: ApprovalMode, notice: String? = null) {
        if (localControls.value.isUpdatingApprovalPolicy) return
        viewModelScope.launch {
            localControls.update { it.copy(errorBanner = null, isUpdatingApprovalPolicy = true) }
            repository.activeClient.value.setApprovalMode(mode)
                .onSuccess {
                    if (!notice.isNullOrBlank()) {
                        localControls.update { it.copy(slashOutputNotice = notice) }
                    }
                }
                .onFailure { err ->
                    localControls.update { it.copy(errorBanner = err.message ?: "Failed to update approval mode") }
                }
            localControls.update { it.copy(isUpdatingApprovalPolicy = false) }
        }
    }

    private companion object {
        const val SLASH_SUGGEST_DEBOUNCE_MS = 180L
        const val SESSIONS_REFRESH_TTL_MS = 15_000L
    }
}
