package moe.okay.hermes_master.data.hermes

import moe.okay.hermes_master.core.model.SessionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionOrderingTest {
    @Test
    fun sortForDisplay_placesPinnedBeforeNewerUnpinned_andSortsByRecency() {
        val sessions = listOf(
            SessionSummary(sessionId = "recent-new", title = "Recent New", updatedAtEpochMs = 3_000L, pinned = false),
            SessionSummary(sessionId = "pinned-old", title = "Pinned Old", updatedAtEpochMs = 1_000L, pinned = true),
            SessionSummary(sessionId = "pinned-new", title = "Pinned New", updatedAtEpochMs = 2_000L, pinned = true),
            SessionSummary(sessionId = "recent-old", title = "Recent Old", updatedAtEpochMs = 500L, pinned = false),
        )

        val sorted = SessionOrdering.sortForDisplay(sessions)

        assertEquals(
            listOf("pinned-new", "pinned-old", "recent-new", "recent-old"),
            sorted.map { it.sessionId },
        )
    }

    @Test
    fun sortForDisplay_placesPinnedThenRunningThenRecent_withoutLeapfroggingConcurrentRunningSessions() {
        val pass1 = listOf(
            SessionSummary(
                sessionId = "pinned-1",
                title = "Pinned",
                pinned = true,
                updatedAtEpochMs = 100L,
            ),
            SessionSummary(
                sessionId = "recent-newest",
                title = "Recent Newest",
                updatedAtEpochMs = 99_000L,
            ),
            SessionSummary(
                sessionId = "run-b",
                title = "Running B",
                running = true,
                runningSinceEpochMs = 2_000L,
                updatedAtEpochMs = 5_000L,
            ),
            SessionSummary(
                sessionId = "run-a",
                title = "Running A",
                running = true,
                runningSinceEpochMs = 1_000L,
                updatedAtEpochMs = 12_000L,
            ),
        )

        // Flip updatedAtEpochMs between run-a and run-b while runningSinceEpochMs stays frozen.
        val pass2 = pass1.map {
            when (it.sessionId) {
                "run-a" -> it.copy(updatedAtEpochMs = 4_000L)
                "run-b" -> it.copy(updatedAtEpochMs = 50_000L)
                else -> it
            }
        }

        val sorted1 = SessionOrdering.sortForDisplay(pass1)
        val sorted2 = SessionOrdering.sortForDisplay(pass2)

        assertEquals(
            listOf("pinned-1", "run-b", "run-a", "recent-newest"),
            sorted1.map { it.sessionId },
        )
        assertEquals(
            sorted1.map { it.sessionId },
            sorted2.map { it.sessionId },
        )
    }

    @Test
    fun mergeRefreshedSessions_keepsMonotonicTimestampsRetainsSurvivorsAndRespectsDeletes() {
        val existing = listOf(
            SessionSummary(
                sessionId = "s-live-run",
                title = "Live Running",
                running = true,
                runningSinceEpochMs = 4_000L,
                startedAtEpochMs = 1_000L,
                updatedAtEpochMs = 9_000L,
            ),
            SessionSummary(
                sessionId = "s-bg-stream",
                title = "Background Streaming",
                running = true,
                runningSinceEpochMs = 3_000L,
                updatedAtEpochMs = 6_000L,
            ),
            SessionSummary(
                sessionId = "s-pinned",
                title = "Pinned Survivor",
                pinned = true,
                updatedAtEpochMs = 2_000L,
            ),
            SessionSummary(
                sessionId = "s-deleted",
                title = "Deleted Session",
                running = true,
                updatedAtEpochMs = 10_000L,
            ),
        )

        // Live feed returns stale started_at-based timestamp and omits s-bg-stream & s-pinned.
        val liveItems = listOf(
            SessionSummary(
                sessionId = "s-live-run",
                title = "Live Running",
                running = true,
                startedAtEpochMs = 1_000L,
                updatedAtEpochMs = 1_000L,
            ),
            SessionSummary(
                sessionId = "s-deleted",
                title = "Deleted Session",
                running = true,
                updatedAtEpochMs = 12_000L,
            ),
        )

        // Stored feed returns running = false for s-bg-stream (must NOT clear local streaming state).
        val storedItems = listOf(
            SessionSummary(
                sessionId = "s-bg-stream",
                title = "Background Streaming",
                running = false,
                updatedAtEpochMs = 5_000L,
                lastPreview = "Updated preview",
            ),
        )

        val merged = SessionOrdering.mergeRefreshedSessions(
            existing = existing,
            liveItems = liveItems,
            storedItems = storedItems,
            liveFetchSucceeded = true,
            activeSessionId = "s-live-run",
            streamingSessionIds = setOf("s-bg-stream"),
            submitGraceSessionIds = emptySet(),
            deletedSessionIds = setOf("s-deleted"),
            defaultYolo = false,
            nowEpochMs = 20_000L,
        )

        assertEquals(listOf("s-pinned", "s-live-run", "s-bg-stream"), merged.map { it.sessionId })
        assertFalse(merged.any { it.sessionId == "s-deleted" })

        val liveMerged = merged.first { it.sessionId == "s-live-run" }
        assertEquals(9_000L, liveMerged.updatedAtEpochMs)
        assertEquals(4_000L, liveMerged.runningSinceEpochMs)

        val bgMerged = merged.first { it.sessionId == "s-bg-stream" }
        assertTrue(bgMerged.running)
        assertEquals(6_000L, bgMerged.updatedAtEpochMs)
        assertEquals(3_000L, bgMerged.runningSinceEpochMs)
        assertEquals("Updated preview", bgMerged.lastPreview)
    }

    @Test
    fun applyActiveListOverlay_surfacesOlderRunningSessionAndMarksWaitingStatus() {
        val existing = listOf(
            SessionSummary(
                sessionId = "s-known",
                title = "Known Chat",
                running = true,
                runningSinceEpochMs = 5_000L,
                updatedAtEpochMs = 8_000L,
                lastPreview = "Rich picker preview",
                pinned = false,
            ),
        )

        val activeItems = listOf(
            SessionSummary(
                sessionId = "s-known",
                title = "s-known",
                running = true,
                waitingForInput = true,
                updatedAtEpochMs = 9_500L,
            ),
            SessionSummary(
                sessionId = "s-old-running",
                title = "Older Background Turn",
                running = true,
                waitingForInput = false,
                startedAtEpochMs = 500L,
                updatedAtEpochMs = 7_500L,
            ),
            SessionSummary(
                sessionId = "s-idle-ignored",
                title = "Idle Only",
                running = false,
            ),
        )

        val result = SessionOrdering.applyActiveListOverlay(
            existing = existing,
            activeItems = activeItems,
            streamingSessionIds = emptySet(),
            submitGraceSessionIds = emptySet(),
            deletedSessionIds = emptySet(),
            defaultYolo = false,
            nowEpochMs = 15_000L,
        )

        assertEquals(listOf("s-old-running", "s-known"), result.map { it.sessionId })

        val known = result.first { it.sessionId == "s-known" }
        assertEquals("Known Chat", known.title)
        assertEquals("Rich picker preview", known.lastPreview)
        assertTrue(known.waitingForInput)
        assertEquals(5_000L, known.runningSinceEpochMs)
        assertEquals(9_500L, known.updatedAtEpochMs)

        val oldRunning = result.first { it.sessionId == "s-old-running" }
        assertTrue(oldRunning.running)
        assertEquals(7_500L, oldRunning.runningSinceEpochMs)
    }

    @Test
    fun pickInitialSessionId_prioritizesCurrentThenPreferredThenNonCron() {
        val sessions = listOf(
            SessionSummary(sessionId = "cron-daily", title = "每天提醒打Advent of Code", source = "cron", updatedAtEpochMs = 5_000L),
            SessionSummary(sessionId = "gui-1", title = "Normal Chat", source = "gui", updatedAtEpochMs = 2_000L),
            SessionSummary(sessionId = "gui-2", title = "Older Chat", source = "gui", updatedAtEpochMs = 1_000L),
        )

        assertEquals(
            "gui-2",
            SessionOrdering.pickInitialSessionId(sessions, currentActiveSessionId = "gui-2", preferredSessionId = "gui-1"),
        )
        assertEquals(
            "gui-2",
            SessionOrdering.pickInitialSessionId(sessions, currentActiveSessionId = "missing", preferredSessionId = "gui-2"),
        )
        assertEquals(
            "gui-1",
            SessionOrdering.pickInitialSessionId(sessions, currentActiveSessionId = null, preferredSessionId = "missing"),
        )
        assertEquals(
            "cron-daily",
            SessionOrdering.pickInitialSessionId(listOf(sessions.first()), currentActiveSessionId = null, preferredSessionId = null),
        )
        assertNull(
            SessionOrdering.pickInitialSessionId(emptyList(), currentActiveSessionId = null, preferredSessionId = null),
        )
    }
}
