package com.wangzan101.mika.voice

import android.media.AudioManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class VoiceSegmentRegressionTest {
    @Test fun onlyPermanentFocusLossStopsPlayback() {
        val events = mutableListOf<String>()
        fun focus(change: Int) = handlePlaybackFocus(
            change, stop = { events += "stop" }, pause = { events += "pause" },
            volume = { events += "volume=$it" }, resume = { events += "resume" },
        )
        focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        focus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        focus(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(listOf("volume=0.2", "pause", "volume=1.0", "resume"), events)
        events.clear()
        focus(AudioManager.AUDIOFOCUS_LOSS)
        assertEquals(listOf("stop"), events)
    }

    @Test fun threeSegmentsKeepTicketUntilFinalAndIgnoreLateMediaCallbacks() {
        val tickets = PlaybackTickets()
        val ticket = tickets.begin()
        val finished = mutableListOf<Int>()
        var active: Any? = null
        repeat(3) { segment ->
            tickets.requireCurrent(ticket)
            val previous = active
            val player = Any()
            active = player
            if (previous != null) assertFalse(tickets.ownsPlayer(ticket, previous, active))
            assertTrue(tickets.ownsPlayer(ticket, player, active))
            assertTrue(tickets.finishSegment(ticket, keepCurrent = segment < 2))
            finished += segment
            assertEquals(segment < 2, tickets.owns(ticket))
        }
        assertEquals(listOf(0, 1, 2), finished)
        assertFalse(tickets.finishSegment(ticket, keepCurrent = false))
    }

    @Test fun finalErrorInvalidatesBeforeAnotherSynthesis() {
        val tickets = PlaybackTickets()
        val old = tickets.begin()
        assertTrue(tickets.finishSegment(old, keepCurrent = false))
        assertTrue(runCatching { tickets.requireCurrent(old) }.exceptionOrNull() is CancellationException)
        assertFalse(tickets.finishSegment(old, keepCurrent = true))
    }

    @Test fun replacementDuringSynthesisStopsOldRequestWithoutAffectingNewOne() = runBlocking {
        val tickets = PlaybackTickets()
        val old = tickets.begin()
        val completedSynthesis = CompletableDeferred<Unit>()
        var stalePlayerStarts = 0
        val oldJob = launch {
            completedSynthesis.await()
            tickets.requireCurrent(old)
            stalePlayerStarts++
        }
        yield()
        val fresh = tickets.begin()
        completedSynthesis.complete(Unit)
        withTimeout(1_000) { oldJob.join() }
        assertTrue(oldJob.isCancelled)
        assertEquals(0, stalePlayerStarts)
        assertTrue(tickets.owns(fresh))
        assertFalse(tickets.finishSegment(old, keepCurrent = false))
    }

    @Test fun stopCancelsParentedWaiterEvenWithoutMediaCallback() = runBlocking {
        val tickets = PlaybackTickets()
        val ticket = tickets.begin()
        val waiting = CompletableDeferred<Unit>()
        var completion: CompletableDeferred<Unit>? = null
        val job = launch {
            val child = CompletableDeferred<Unit>(kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job])
            completion = child
            waiting.complete(Unit)
            child.await()
        }
        waiting.await()
        tickets.invalidate()
        job.cancel()
        withTimeout(1_000) { job.join() }
        assertTrue(completion!!.isCancelled)
        assertFalse(tickets.owns(ticket))
        assertFalse(tickets.finishSegment(ticket, keepCurrent = false))
    }
}
