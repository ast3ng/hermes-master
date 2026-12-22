package moe.okay.hermes_master.feature.files

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import moe.okay.hermes_master.core.model.DownloadedFilePayload
import moe.okay.hermes_master.core.model.WorkspaceDirEntry
import moe.okay.hermes_master.core.model.WorkspaceFileTextPreview
import moe.okay.hermes_master.core.model.WorkspaceShortcut
import moe.okay.hermes_master.core.model.attachmentBaseName
import moe.okay.hermes_master.core.model.guessMimeFromFileName
import moe.okay.hermes_master.data.hermes.HermesRepository

sealed interface WorkspaceFilePreviewState {
    data object Idle : WorkspaceFilePreviewState
    data class Loading(val path: String, val fileName: String) : WorkspaceFilePreviewState
    data class Text(
        val preview: WorkspaceFileTextPreview,
        val renderMarkdown: Boolean = false,
    ) : WorkspaceFilePreviewState

    data class Image(
        val path: String,
        val fileName: String,
        val mimeType: String,
        val bytes: ByteArray,
    ) : WorkspaceFilePreviewState {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Image) return false
            return path == other.path &&
                fileName == other.fileName &&
                mimeType == other.mimeType &&
                bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int {
            var result = path.hashCode()
            result = 31 * result + fileName.hashCode()
            result = 31 * result + mimeType.hashCode()
            result = 31 * result + bytes.contentHashCode()
            return result
        }
    }

    data class Binary(
        val path: String,
        val fileName: String,
        val mimeType: String,
        val byteSize: Long?,
    ) : WorkspaceFilePreviewState

    data class Error(
        val path: String,
        val fileName: String,
        val message: String,
    ) : WorkspaceFilePreviewState
}

data class WorkspaceFilesUiState(
    val currentPath: String = "",
    val parentPath: String? = null,
    val gitBranch: String? = null,
    val sessionId: String? = null,
    val entries: List<WorkspaceDirEntry> = emptyList(),
    val searchQuery: String = "",
    val showHidden: Boolean = false,
    val shortcuts: List<WorkspaceShortcut> = emptyList(),
    val isLoadingDirectory: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val directoryError: String? = null,
    val selectedEntry: WorkspaceDirEntry? = null,
    val previewState: WorkspaceFilePreviewState = WorkspaceFilePreviewState.Idle,
    val isSavingOrSharing: Boolean = false,
    val statusNotice: String? = null,
    val errorBanner: String? = null,
) {
    val visibleEntries: List<WorkspaceDirEntry>
        get() {
            val query = searchQuery.trim()
            return entries.filter { entry ->
                (showHidden || !entry.name.startsWith(".")) &&
                    (query.isEmpty() || entry.name.contains(query, ignoreCase = true))
            }
        }
}

class WorkspaceFilesViewModel(
    private val repository: HermesRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkspaceFilesUiState())
    val uiState: StateFlow<WorkspaceFilesUiState> = _uiState.asStateFlow()

    private var initializedKey: String? = null

    fun initialize(initialPath: String?, sessionId: String?) {
        val key = "${initialPath.orEmpty()}|${sessionId.orEmpty()}"
        if (initializedKey == key && _uiState.value.currentPath.isNotBlank()) return
        initializedKey = key

        viewModelScope.launch {
            val client = repository.activeClient.value
            val sessions = client.sessions.value
            val resolvedSessionId = sessionId ?: client.activeSessionId.value
            val activeSession = sessions.firstOrNull { it.sessionId == resolvedSessionId }
                ?: client.activeSessionId.value?.let { aid -> sessions.firstOrNull { it.sessionId == aid } }

            _uiState.update {
                it.copy(
                    sessionId = resolvedSessionId,
                    gitBranch = activeSession?.gitBranch,
                    isLoadingDirectory = true,
                    isLoadingCatalog = true,
                    directoryError = null,
                )
            }

            val catalogDeferred = async { client.fetchWorkspaceCatalog(scan = false) }
            val defaultCwdDeferred = if (initialPath.isNullOrBlank() && activeSession?.cwd.isNullOrBlank()) {
                async { client.fetchDefaultWorkspaceCwd() }
            } else {
                null
            }

            val resolvedDefault = defaultCwdDeferred?.await()?.getOrNull()
            val catalog = catalogDeferred.await().getOrNull()
            val targetPath = initialPath?.takeIf { it.isNotBlank() }
                ?: activeSession?.cwd?.takeIf { it.isNotBlank() }
                ?: resolvedDefault?.cwd?.takeIf { it.isNotBlank() }
                ?: catalog?.defaultCwd?.takeIf { it.isNotBlank() }
                ?: "~"

            _uiState.update {
                it.copy(
                    currentPath = targetPath,
                    gitBranch = it.gitBranch ?: resolvedDefault?.branch,
                    shortcuts = catalog?.shortcuts.orEmpty(),
                    isLoadingCatalog = false,
                )
            }
            loadDirectoryInternal(targetPath)
        }
    }

    fun openDirectory(path: String) {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            loadDirectoryInternal(trimmed)
        }
    }

    fun navigateUp() {
        val current = _uiState.value.currentPath
        val parent = _uiState.value.parentPath ?: computeParentPath(current) ?: return
        openDirectory(parent)
    }

    fun refresh() {
        val current = _uiState.value.currentPath.ifBlank { "~" }
        val selected = _uiState.value.selectedEntry
        viewModelScope.launch {
            val client = repository.activeClient.value
            val catalogJob = launch {
                _uiState.update { it.copy(isLoadingCatalog = true) }
                try {
                    client.fetchWorkspaceCatalog(scan = true).onSuccess { cat ->
                        _uiState.update { it.copy(shortcuts = cat.shortcuts) }
                    }
                } finally {
                    _uiState.update { it.copy(isLoadingCatalog = false) }
                }
            }
            loadDirectoryInternal(current)
            if (selected != null && !selected.isDirectory) {
                loadFilePreviewInternal(selected)
            }
            catalogJob.join()
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleShowHidden() {
        _uiState.update { it.copy(showHidden = !it.showHidden) }
    }

    fun openEntry(entry: WorkspaceDirEntry) {
        if (entry.isDirectory) {
            _uiState.update {
                it.copy(
                    selectedEntry = null,
                    previewState = WorkspaceFilePreviewState.Idle,
                )
            }
            openDirectory(entry.path)
            return
        }
        viewModelScope.launch {
            loadFilePreviewInternal(entry)
        }
    }

    fun toggleMarkdownRenderMode() {
        _uiState.update { state ->
            val current = state.previewState
            if (current is WorkspaceFilePreviewState.Text) {
                state.copy(previewState = current.copy(renderMarkdown = !current.renderMarkdown))
            } else {
                state
            }
        }
    }

    fun closePreview() {
        _uiState.update {
            it.copy(
                selectedEntry = null,
                previewState = WorkspaceFilePreviewState.Idle,
            )
        }
    }

    fun setSavingOrSharing(busy: Boolean) {
        _uiState.update { it.copy(isSavingOrSharing = busy) }
    }

    fun reportNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message, errorBanner = null) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorBanner = message) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(statusNotice = null, errorBanner = null) }
    }

    suspend fun downloadFile(path: String): Result<DownloadedFilePayload> =
        repository.activeClient.value.downloadRemoteFile(path, _uiState.value.sessionId)

    private suspend fun loadDirectoryInternal(path: String) {
        _uiState.update {
            it.copy(
                currentPath = path,
                isLoadingDirectory = true,
                directoryError = null,
            )
        }
        try {
            val res = repository.activeClient.value.listWorkspaceDirectory(path)
            res.onSuccess { listing ->
                _uiState.update { state ->
                    state.copy(
                        currentPath = listing.path.ifBlank { path },
                        parentPath = listing.parentPath ?: computeParentPath(listing.path.ifBlank { path }),
                        entries = listing.entries.sortedWith(
                            compareBy<WorkspaceDirEntry>({ !it.isDirectory }, { it.name.lowercase() }),
                        ),
                        directoryError = listing.error,
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(directoryError = err.message ?: "Unable to read directory")
                }
            }
        } finally {
            _uiState.update { it.copy(isLoadingDirectory = false) }
        }
    }

    private suspend fun loadFilePreviewInternal(entry: WorkspaceDirEntry) {
        val fileName = entry.name.ifBlank { attachmentBaseName(entry.path, "file") }
        _uiState.update {
            it.copy(
                selectedEntry = entry,
                previewState = WorkspaceFilePreviewState.Loading(entry.path, fileName),
            )
        }

        val client = repository.activeClient.value
        val sid = _uiState.value.sessionId
        val ext = fileName.substringAfterLast('.', "").lowercase()

        if (ext in RASTER_IMAGE_EXTENSIONS) {
            val res = client.fetchRemoteMediaBytes(entry.path, sid)
            _uiState.update { state ->
                if (state.selectedEntry?.path != entry.path) return@update state
                val nextPreview = res.fold(
                    onSuccess = { bytes ->
                        WorkspaceFilePreviewState.Image(
                            path = entry.path,
                            fileName = fileName,
                            mimeType = guessMimeFromFileName(fileName, "image/png"),
                            bytes = bytes,
                        )
                    },
                    onFailure = { err ->
                        WorkspaceFilePreviewState.Error(
                            path = entry.path,
                            fileName = fileName,
                            message = err.message ?: "Unable to load image",
                        )
                    },
                )
                state.copy(previewState = nextPreview)
            }
            return
        }

        val res = client.readWorkspaceFileText(entry.path, sid)
        _uiState.update { state ->
            if (state.selectedEntry?.path != entry.path) return@update state
            val nextPreview = res.fold(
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
                    val msg = err.message.orEmpty()
                    if (msg.contains("413") ||
                        msg.contains("415") ||
                        msg.contains("too large", ignoreCase = true) ||
                        msg.contains("binary", ignoreCase = true)
                    ) {
                        WorkspaceFilePreviewState.Binary(
                            path = entry.path,
                            fileName = fileName,
                            mimeType = guessMimeFromFileName(fileName, "application/octet-stream"),
                            byteSize = entry.sizeBytes,
                        )
                    } else {
                        WorkspaceFilePreviewState.Error(
                            path = entry.path,
                            fileName = fileName,
                            message = msg.ifBlank { "Unable to read file" },
                        )
                    }
                },
            )
            state.copy(previewState = nextPreview)
        }
    }

    private fun computeParentPath(path: String): String? {
        val trimmed = path.trim()
        if (trimmed.isEmpty() || trimmed == "/" || trimmed == "~") return null
        val cleaned = trimmed.trimEnd('/', '\\')
        val lastSlash = cleaned.lastIndexOfAny(charArrayOf('/', '\\'))
        if (lastSlash < 0) return null
        if (lastSlash == 0) return "/"
        return cleaned.substring(0, lastSlash)
    }

    companion object {
        private val RASTER_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
    }
}
