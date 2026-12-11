package com.maisha.game.performance

import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight thread-safe cold-start trace ledger so automated tests and perf checks
 * can verify that Play Games, ContentPrefetcher, and Unity Ads initialization never run
 * before the first interactive UI frame is committed.
 */
object ColdStartTracker {

    const val MARKER_APP_ON_CREATE_START = "AppOnCreateStart"
    const val MARKER_APP_ON_CREATE_END = "AppOnCreateEnd"
    const val MARKER_FIRST_INTERACTIVE_FRAME = "FirstInteractiveFrame"
    const val MARKER_DEFERRED_EVENTS_LOAD = "DeferredEventsLoad"
    const val MARKER_DEFERRED_PLAY_GAMES = "DeferredPlayGames"
    const val MARKER_DEFERRED_CONTENT_PREFETCHER = "DeferredContentPrefetcher"
    const val MARKER_DEFERRED_WORK_MANAGER = "DeferredWorkManager"
    const val MARKER_DEFERRED_UNITY_ADS = "DeferredUnityAds"

    data class TraceEvent(
        val marker: String,
        val elapsedSinceAppStartMs: Double
    )

    private val appStartNs = AtomicLong(0L)
    private val firstFrameRendered = AtomicBoolean(false)
    private val events: MutableList<TraceEvent> = Collections.synchronizedList(mutableListOf())

    fun resetAndMarkAppStart() {
        appStartNs.set(System.nanoTime())
        firstFrameRendered.set(false)
        events.clear()
        record(MARKER_APP_ON_CREATE_START)
    }

    fun markAppEnd() {
        record(MARKER_APP_ON_CREATE_END)
    }

    fun markFirstInteractiveFrame() {
        if (firstFrameRendered.compareAndSet(false, true)) {
            record(MARKER_FIRST_INTERACTIVE_FRAME)
        }
    }

    fun hasFirstFrameRendered(): Boolean = firstFrameRendered.get()

    fun record(marker: String) {
        val base = appStartNs.get().takeIf { it > 0L } ?: System.nanoTime().also {
            appStartNs.compareAndSet(0L, it)
        }
        val elapsedMs = (System.nanoTime() - base) / 1_000_000.0
        events.add(TraceEvent(marker = marker, elapsedSinceAppStartMs = elapsedMs))
    }

    fun snapshot(): List<TraceEvent> = synchronized(events) { events.toList() }

    fun indexOfMarker(marker: String): Int = synchronized(events) {
        events.indexOfFirst { it.marker == marker }
    }
}
