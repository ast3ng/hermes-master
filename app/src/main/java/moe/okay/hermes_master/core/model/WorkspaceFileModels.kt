package moe.okay.hermes_master.core.model

data class WorkspaceDirEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long? = null,
)

data class WorkspaceDirectoryListing(
    val path: String,
    val parentPath: String?,
    val entries: List<WorkspaceDirEntry>,
    val error: String? = null,
)

data class WorkspaceFileTextPreview(
    val path: String,
    val fileName: String,
    val text: String,
    val language: String,
    val mimeType: String,
    val byteSize: Long,
    val binary: Boolean,
    val truncated: Boolean,
)

data class WorkspaceDefaultCwd(
    val cwd: String,
    val branch: String? = null,
)

enum class WorkspaceShortcutKind {
    SESSION_CWD,
    DEFAULT_CWD,
    PROJECT,
    REPO,
    HOME,
}

data class WorkspaceShortcut(
    val label: String,
    val path: String,
    val kind: WorkspaceShortcutKind,
    val sessionCount: Int = 0,
)

data class WorkspaceCatalog(
    val defaultCwd: String,
    val home: String? = null,
    val shortcuts: List<WorkspaceShortcut> = emptyList(),
)
