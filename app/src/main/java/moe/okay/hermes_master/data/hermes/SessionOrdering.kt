package moe.okay.hermes_master.data.hermes

import moe.okay.hermes_master.core.model.SessionSummary

/**
 * Pure session display ordering, refresh merge, and startup target selection policy.
 *
 * Display order uses three strict tiers:
 * 1. Pinned sessions (ordered by recency)
 * 2. Running sessions (ordered stably by frozen [SessionSummary.runningSinceEpochMs] so concurrent
 *    background turns never leapfrog each other as `last_active_at` updates mid-turn)
 * 3. Idle recent sessions (ordered by recency)
 *
 * On startup without a saved session, non-cron human chats take priority over scheduled cron
 * deliveries so recurring routines do not hijack the landing conversation.
 */
object SessionOrdering {
    fun isCronSession(session: SessionSummary): Boolean =
        session.source.equals("cron", ignoreCase = true)

    fun effectiveRunningAnchor(session: SessionSummary): Long =
        session.runningSinceEpochMs.takeIf { it > 0L }
            ?: maxOf(session.startedAtEpochMs, session.updatedAtEpochMs)

    fun sortForDisplay(sessions: List<SessionSummary>): List<SessionSummary> =
        sessions.sortedWith { a, b ->
            val tierA = displayTier(a)
            val tierB = displayTier(b)
            if (tierA != tierB) return@sortedWith tierA.compareTo(tierB)

            when (tierA) {
                TIER_RUNNING -> {
                    val anchorCmp = effectiveRunningAnchor(b).compareTo(effectiveRunningAnchor(a))
                    if (anchorCmp != 0) return@sortedWith anchorCmp
                    val startedCmp = b.startedAtEpochMs.compareTo(a.startedAtEpochMs)
                    if (startedCmp != 0) return@sortedWith startedCmp
                    a.sessionId.compareTo(b.sessionId)
                }

                else -> {
                    val updatedCmp = b.updatedAtEpochMs.compareTo(a.updatedAtEpochMs)
                    if (updatedCmp != 0) return@sortedWith updatedCmp
                    val startedCmp = b.startedAtEpochMs.compareTo(a.startedAtEpochMs)
                    if (startedCmp != 0) return@sortedWith startedCmp
                    a.sessionId.compareTo(b.sessionId)
                }
            }
        }

    private const val TIER_PINNED = 0
    private const val TIER_RUNNING = 1
    private const val TIER_RECENT = 2

    private fun displayTier(session: SessionSummary): Int = when {
        session.pinned -> TIER_PINNED
        session.running -> TIER_RUNNING
        else -> TIER_RECENT
    }

    fun mergeRefreshedSessions(
        existing: List<SessionSummary>,
        liveItems: List<SessionSummary>,
        storedItems: List<SessionSummary>,
        liveFetchSucceeded: Boolean,
        activeSessionId: String?,
        streamingSessionIds: Set<String>,
        submitGraceSessionIds: Set<String>,
        deletedSessionIds: Set<String>,
        defaultYolo: Boolean,
        nowEpochMs: Long,
    ): List<SessionSummary> {
        val existingById = existing.associateBy { it.sessionId }
        val liveById = LinkedHashMap<String, SessionSummary>()
        liveItems.forEach { item ->
            if (item.sessionId !in deletedSessionIds) {
                liveById[item.sessionId] = item
            }
        }
        val storedById = LinkedHashMap<String, SessionSummary>()
        storedItems.forEach { item ->
            if (item.sessionId !in deletedSessionIds) {
                storedById[item.sessionId] = item
            }
        }

        val allIncomingIds = LinkedHashSet<String>()
        allIncomingIds.addAll(liveById.keys)
        allIncomingIds.addAll(storedById.keys)

        val mergedById = LinkedHashMap<String, SessionSummary>()

        allIncomingIds.forEach { sid ->
            val live = liveById[sid]
            val stored = storedById[sid]
            val prev = existingById[sid]

            val inStreaming = sid in streamingSessionIds
            val inSubmitGrace = sid in submitGraceSessionIds
            val resolvedRunning = if (live != null) {
                live.running || inStreaming || inSubmitGrace
            } else {
                inStreaming || inSubmitGrace || (!liveFetchSucceeded && prev?.running == true)
            }
            val resolvedWaiting = when {
                !resolvedRunning -> false
                live != null -> live.waitingForInput || (prev?.waitingForInput == true && !live.running)
                else -> prev?.waitingForInput == true
            }

            val startedAtMs = maxOf(
                live?.startedAtEpochMs ?: 0L,
                stored?.startedAtEpochMs ?: 0L,
                prev?.startedAtEpochMs ?: 0L,
            )
            val updatedAtMs = maxOf(
                live?.updatedAtEpochMs ?: 0L,
                stored?.updatedAtEpochMs ?: 0L,
                prev?.updatedAtEpochMs ?: 0L,
                startedAtMs,
            )
            val runningSinceMs = if (resolvedRunning) {
                prev?.runningSinceEpochMs?.takeIf { it > 0L }
                    ?: maxOf(startedAtMs, updatedAtMs).takeIf { it > 0L }
                    ?: nowEpochMs
            } else {
                0L
            }

            val resolvedTitle = pickMeaningfulTitle(sid, live?.title, stored?.title, prev?.title)
            val resolvedSource = live?.source?.takeIf { it.isNotBlank() }
                ?: stored?.source?.takeIf { it.isNotBlank() }
                ?: prev?.source?.takeIf { it.isNotBlank() }
                ?: "gui"
            val resolvedProfile = live?.profile?.takeIf { it.isNotBlank() }
                ?: stored?.profile?.takeIf { it.isNotBlank() }
                ?: prev?.profile
                ?: "default"
            val resolvedUnread = if (sid == activeSessionId) {
                false
            } else {
                (live?.unread == true) || (stored?.unread == true) || (prev?.unread == true)
            }

            val base = live ?: stored ?: return@forEach
            mergedById[sid] = base.copy(
                title = resolvedTitle,
                profile = resolvedProfile,
                source = resolvedSource,
                running = resolvedRunning,
                unread = resolvedUnread,
                waitingForInput = resolvedWaiting,
                revision = maxOf(live?.revision ?: 0L, stored?.revision ?: 0L, prev?.revision ?: 0L),
                executionGeneration = maxOf(
                    live?.executionGeneration ?: 0L,
                    stored?.executionGeneration ?: 0L,
                    prev?.executionGeneration ?: 0L,
                ),
                subscriptionId = live?.subscriptionId ?: stored?.subscriptionId ?: prev?.subscriptionId,
                model = live?.model?.takeIf { it.isNotBlank() }
                    ?: stored?.model?.takeIf { it.isNotBlank() }
                    ?: prev?.model,
                provider = live?.provider?.takeIf { it.isNotBlank() }
                    ?: stored?.provider?.takeIf { it.isNotBlank() }
                    ?: prev?.provider,
                cwd = live?.cwd?.takeIf { it.isNotBlank() }
                    ?: stored?.cwd?.takeIf { it.isNotBlank() }
                    ?: prev?.cwd,
                gitBranch = live?.gitBranch?.takeIf { it.isNotBlank() }
                    ?: stored?.gitBranch?.takeIf { it.isNotBlank() }
                    ?: prev?.gitBranch,
                startedAtEpochMs = startedAtMs,
                updatedAtEpochMs = updatedAtMs,
                runningSinceEpochMs = runningSinceMs,
                lastPreview = live?.lastPreview?.takeIf { it.isNotBlank() }
                    ?: stored?.lastPreview?.takeIf { it.isNotBlank() }
                    ?: prev?.lastPreview.orEmpty(),
                pinned = (live?.pinned == true) || (stored?.pinned == true),
                yolo = (live?.yolo == true) || (stored?.yolo == true) || (prev?.yolo ?: defaultYolo),
                replayGapDetected = prev?.replayGapDetected == true,
            )
        }

        // Survivor retention: never silently drop the active session, pinned sessions, or any
        // session that is actively running/streaming/in submit grace when a listing page omits it.
        existing.forEach { prev ->
            val sid = prev.sessionId
            if (sid in mergedById || sid in deletedSessionIds) return@forEach
            val inStreaming = sid in streamingSessionIds
            val inSubmitGrace = sid in submitGraceSessionIds
            val shouldRetain = sid == activeSessionId ||
                inStreaming ||
                inSubmitGrace ||
                prev.pinned ||
                (prev.running && !liveFetchSucceeded)
            if (shouldRetain) {
                val forceRunning = prev.running || inStreaming || inSubmitGrace
                val runningSince = if (forceRunning) {
                    prev.runningSinceEpochMs.takeIf { it > 0L }
                        ?: maxOf(prev.startedAtEpochMs, prev.updatedAtEpochMs).takeIf { it > 0L }
                        ?: nowEpochMs
                } else {
                    0L
                }
                mergedById[sid] = prev.copy(
                    running = forceRunning,
                    waitingForInput = if (forceRunning) prev.waitingForInput else false,
                    runningSinceEpochMs = runningSince,
                    unread = if (sid == activeSessionId) false else prev.unread,
                )
            }
        }

        return sortForDisplay(mergedById.values.toList())
    }

    fun applyActiveListOverlay(
        existing: List<SessionSummary>,
        activeItems: List<SessionSummary>,
        streamingSessionIds: Set<String>,
        submitGraceSessionIds: Set<String>,
        deletedSessionIds: Set<String>,
        defaultYolo: Boolean,
        nowEpochMs: Long,
    ): List<SessionSummary> {
        val mergedById = LinkedHashMap<String, SessionSummary>()
        existing.forEach { session ->
            if (session.sessionId !in deletedSessionIds) {
                mergedById[session.sessionId] = session
            }
        }

        activeItems.forEach { item ->
            val sid = item.sessionId
            if (sid in deletedSessionIds) return@forEach
            val prev = mergedById[sid]
            val inStreaming = sid in streamingSessionIds
            val inSubmitGrace = sid in submitGraceSessionIds
            val resolvedRunning = item.running || inStreaming || inSubmitGrace

            if (prev == null) {
                if (!resolvedRunning) return@forEach
                val startedAtMs = item.startedAtEpochMs
                val updatedAtMs = maxOf(item.updatedAtEpochMs, startedAtMs)
                mergedById[sid] = item.copy(
                    running = true,
                    waitingForInput = item.waitingForInput,
                    startedAtEpochMs = startedAtMs,
                    updatedAtEpochMs = updatedAtMs,
                    runningSinceEpochMs = item.runningSinceEpochMs.takeIf { it > 0L }
                        ?: maxOf(startedAtMs, updatedAtMs).takeIf { it > 0L }
                        ?: nowEpochMs,
                    yolo = defaultYolo,
                )
            } else {
                val startedAtMs = maxOf(prev.startedAtEpochMs, item.startedAtEpochMs)
                val updatedAtMs = maxOf(prev.updatedAtEpochMs, item.updatedAtEpochMs, startedAtMs)
                val runningSinceMs = if (resolvedRunning) {
                    prev.runningSinceEpochMs.takeIf { it > 0L }
                        ?: maxOf(startedAtMs, updatedAtMs).takeIf { it > 0L }
                        ?: nowEpochMs
                } else {
                    0L
                }
                mergedById[sid] = prev.copy(
                    title = pickMeaningfulTitle(sid, prev.title, item.title, null),
                    source = prev.source.takeIf { it.isNotBlank() } ?: item.source,
                    model = prev.model?.takeIf { it.isNotBlank() } ?: item.model?.takeIf { it.isNotBlank() },
                    running = resolvedRunning,
                    waitingForInput = if (resolvedRunning) item.waitingForInput else false,
                    startedAtEpochMs = startedAtMs,
                    updatedAtEpochMs = updatedAtMs,
                    runningSinceEpochMs = runningSinceMs,
                )
            }
        }

        return sortForDisplay(mergedById.values.toList())
    }

    private fun pickMeaningfulTitle(
        sessionId: String,
        first: String?,
        second: String?,
        third: String?,
    ): String {
        val candidates = listOf(first, second, third)
        return candidates.firstOrNull { !it.isNullOrBlank() && it != sessionId }
            ?: candidates.firstOrNull { !it.isNullOrBlank() }
            ?: sessionId
    }

    fun pickInitialSessionId(
        sessions: List<SessionSummary>,
        currentActiveSessionId: String?,
        preferredSessionId: String?,
    ): String? {
        if (!currentActiveSessionId.isNullOrBlank() && sessions.any { it.sessionId == currentActiveSessionId }) {
            return currentActiveSessionId
        }
        if (!preferredSessionId.isNullOrBlank() && sessions.any { it.sessionId == preferredSessionId }) {
            return preferredSessionId
        }
        return sessions.firstOrNull { !isCronSession(it) }?.sessionId
            ?: sessions.firstOrNull()?.sessionId
    }
}
