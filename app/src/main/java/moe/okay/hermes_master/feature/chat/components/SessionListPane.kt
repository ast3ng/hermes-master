package moe.okay.hermes_master.feature.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moe.okay.hermes_master.R
import moe.okay.hermes_master.core.designsystem.components.HermesCompactSpinner
import moe.okay.hermes_master.core.designsystem.components.HermesLoadingMorph
import moe.okay.hermes_master.core.designsystem.icon.HermesIcons
import moe.okay.hermes_master.core.designsystem.theme.HermesTheme
import moe.okay.hermes_master.core.model.SessionSummary
import moe.okay.hermes_master.data.hermes.SessionOrdering

@Composable
fun SessionListPane(
    sessions: List<SessionSummary>,
    activeSessionId: String?,
    onSelectSession: (String) -> Unit,
    onCreateSession: () -> Unit,
    modifier: Modifier = Modifier,
    mutatingSessionIds: Set<String> = emptySet(),
    isCreatingSession: Boolean = false,
    isRefreshingSessions: Boolean = false,
    openingSessionId: String? = null,
    isLoadingSessions: Boolean = false,
    onRefreshSessions: () -> Unit = {},
    onTogglePinSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
) {
    val pinnedSessions = remember(sessions) { sessions.filter { it.pinned } }
    val runningSessions = remember(sessions) { sessions.filter { !it.pinned && it.running } }
    val recentSessions = remember(sessions) { sessions.filter { !it.pinned && !it.running } }
    var pendingDeleteSession by remember { mutableStateOf<SessionSummary?>(null) }
    val listState = rememberLazyListState()

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_sessions_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
            IconButton(
                onClick = onRefreshSessions,
                enabled = !isRefreshingSessions,
                modifier = Modifier.size(48.dp),
            ) {
                if (isRefreshingSessions) {
                    HermesCompactSpinner(
                        size = 16.dp,
                        contentDescription = stringResource(R.string.chat_sessions_refresh_a11y),
                    )
                } else {
                    Icon(
                        imageVector = HermesIcons.Refresh,
                        contentDescription = stringResource(R.string.chat_sessions_refresh_a11y),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            FilledTonalButton(
                onClick = onCreateSession,
                enabled = !isCreatingSession,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                if (isCreatingSession) {
                    HermesCompactSpinner(size = 15.dp)
                } else {
                    Icon(
                        imageVector = HermesIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.chat_new_session),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isLoadingSessions && sessions.isEmpty()) {
                item(key = "loading-sessions") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        HermesLoadingMorph(
                            contentDescription = stringResource(R.string.loading_morph_a11y),
                            size = 44.dp,
                            contained = true,
                        )
                    }
                }
            }

            if (pinnedSessions.isNotEmpty()) {
                item(key = "header-pinned") {
                    SessionSectionHeader(title = stringResource(R.string.chat_sessions_pinned_header))
                }
                items(pinnedSessions, key = { it.sessionId }) { session ->
                    SessionSummaryCard(
                        session = session,
                        selected = session.sessionId == activeSessionId,
                        isOpening = session.sessionId == openingSessionId,
                        isMutating = session.sessionId in mutatingSessionIds,
                        onSelect = { onSelectSession(session.sessionId) },
                        onTogglePin = { onTogglePinSession(session.sessionId) },
                        onRequestDelete = { pendingDeleteSession = session },
                    )
                }
            }

            if (runningSessions.isNotEmpty()) {
                item(key = "header-running") {
                    SessionSectionHeader(
                        title = stringResource(R.string.chat_sessions_running_header, runningSessions.size),
                        accent = true,
                        modifier = if (pinnedSessions.isNotEmpty()) {
                            Modifier.padding(top = 6.dp)
                        } else {
                            Modifier
                        },
                    )
                }
                items(runningSessions, key = { it.sessionId }) { session ->
                    SessionSummaryCard(
                        session = session,
                        selected = session.sessionId == activeSessionId,
                        isOpening = session.sessionId == openingSessionId,
                        isMutating = session.sessionId in mutatingSessionIds,
                        onSelect = { onSelectSession(session.sessionId) },
                        onTogglePin = { onTogglePinSession(session.sessionId) },
                        onRequestDelete = { pendingDeleteSession = session },
                    )
                }
            }

            if (recentSessions.isNotEmpty()) {
                if (pinnedSessions.isNotEmpty() || runningSessions.isNotEmpty()) {
                    item(key = "header-recent") {
                        SessionSectionHeader(
                            title = stringResource(R.string.chat_sessions_recent_header),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                items(recentSessions, key = { it.sessionId }) { session ->
                    SessionSummaryCard(
                        session = session,
                        selected = session.sessionId == activeSessionId,
                        isOpening = session.sessionId == openingSessionId,
                        isMutating = session.sessionId in mutatingSessionIds,
                        onSelect = { onSelectSession(session.sessionId) },
                        onTogglePin = { onTogglePinSession(session.sessionId) },
                        onRequestDelete = { pendingDeleteSession = session },
                    )
                }
            }
        }
    }

    pendingDeleteSession?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSession = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_session_delete_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.chat_session_delete_body, target.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteSession = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteSession = null
                        onDeleteSession(target.sessionId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.common_delete),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        )
    }
}

@Composable
private fun SessionSectionHeader(
    title: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Medium,
        color = if (accent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun SessionSummaryCard(
    session: SessionSummary,
    selected: Boolean,
    isOpening: Boolean,
    isMutating: Boolean,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember(session.sessionId) { mutableStateOf(false) }
    val extended = HermesTheme.extendedColors
    val isCron = SessionOrdering.isCronSession(session)
    val runningLabel = stringResource(
        if (session.waitingForInput) R.string.chat_session_status_waiting else R.string.chat_session_status_running,
    )
    val unreadA11y = stringResource(R.string.inbox_unread)

    val containerColor = when {
        selected -> MaterialTheme.colorScheme.secondaryContainer
        session.running -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        session.running -> BorderStroke(
            1.dp,
            if (session.waitingForInput) {
                extended.warning.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            },
        )
        else -> null
    }

    val subtitleText = remember(
        session.running,
        session.waitingForInput,
        session.lastPreview,
        session.model,
        runningLabel,
    ) {
        val secondaryDetail = session.lastPreview.trim().ifBlank { session.model?.trim().orEmpty() }
        when {
            session.running && secondaryDetail.isNotBlank() -> "$runningLabel · $secondaryDetail"
            session.running -> runningLabel
            else -> secondaryDetail
        }
    }

    Surface(
        onClick = onSelect,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                isOpening -> {
                    HermesCompactSpinner(
                        size = 14.dp,
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        contentDescription = stringResource(R.string.chat_loading_session_title),
                    )
                }

                session.running -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (session.waitingForInput) {
                                    extended.warning
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                shape = CircleShape,
                            )
                            .semantics { contentDescription = runningLabel },
                    )
                }

                session.pinned -> {
                    Icon(
                        imageVector = HermesIcons.Pin,
                        contentDescription = stringResource(R.string.chat_session_pinned_a11y),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }

                session.unread -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .semantics { contentDescription = unreadA11y },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected || session.running) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (session.pinned && (session.running || isOpening)) {
                        Icon(
                            imageVector = HermesIcons.Pin,
                            contentDescription = stringResource(R.string.chat_session_pinned_a11y),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    if (session.running && session.waitingForInput) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = extended.warningContainer,
                            contentColor = extended.warning,
                        ) {
                            Text(
                                text = stringResource(R.string.chat_session_status_waiting),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    } else if (isCron) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                text = stringResource(R.string.chat_session_cron_tag),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = when {
                            session.running && session.waitingForInput -> extended.warning
                            session.running -> MaterialTheme.colorScheme.primary
                            selected -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    enabled = !isMutating,
                    modifier = Modifier.size(48.dp),
                ) {
                    if (isMutating) {
                        HermesCompactSpinner(size = 16.dp)
                    } else {
                        Icon(
                            imageVector = HermesIcons.MoreVert,
                            contentDescription = stringResource(R.string.chat_session_actions),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    if (session.pinned) R.string.chat_session_unpin else R.string.chat_session_pin,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = HermesIcons.Pin,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_session_delete),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = HermesIcons.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRequestDelete()
                        },
                    )
                }
            }
        }
    }
}
