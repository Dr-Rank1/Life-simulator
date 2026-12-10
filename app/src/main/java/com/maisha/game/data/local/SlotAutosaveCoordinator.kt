package com.maisha.game.data.local

import com.maisha.game.data.model.Character
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates per-slot transactional persistence with debounced action coalescing and immediate
 * checkpoints for age-ups, resolved events, and backgrounding (`onStop`).
 */
@Singleton
class SlotAutosaveCoordinator(
    private val characterRepository: CharacterRepository,
    private val debounceMillis: Long = DEFAULT_DEBOUNCE_MILLIS,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    @Inject
    constructor(characterRepository: CharacterRepository) : this(
        characterRepository = characterRepository,
        debounceMillis = DEFAULT_DEBOUNCE_MILLIS
    )

    private data class PendingSlotWrite(
        val sequence: Long,
        val character: Character,
        val triggeredEventIds: Set<String>
    )

    private val lock = Any()
    private val writeMutex = Mutex()
    private val sequenceCounter = AtomicLong(0L)
    private val pendingWrites = mutableMapOf<Int, PendingSlotWrite>()
    private val debounceJobs = mutableMapOf<Int, Job>()
    private val lastCommittedSequence = mutableMapOf<Int, Long>()

    fun hasPendingSaves(): Boolean = synchronized(lock) { pendingWrites.isNotEmpty() }

    /** Queues a completed mid-year action save and coalesces rapid consecutive edits. */
    fun scheduleActionSave(
        slotId: Int,
        character: Character,
        triggeredEventIds: Set<String>
    ) {
        val seq = sequenceCounter.incrementAndGet()
        synchronized(lock) {
            pendingWrites[slotId] = PendingSlotWrite(
                sequence = seq,
                character = character,
                triggeredEventIds = triggeredEventIds
            )
            debounceJobs.remove(slotId)?.cancel()
            debounceJobs[slotId] = scope.launch(ioDispatcher) {
                if (debounceMillis > 0L) {
                    delay(debounceMillis)
                }
                flushSlot(slotId)
            }
        }
    }

    /** Cancels any pending debounce for [slotId] and commits immediately inside a transaction. */
    suspend fun saveImmediately(
        slotId: Int,
        character: Character,
        triggeredEventIds: Set<String>,
        captureBackupFromPreviousAge: Boolean = false,
        clearExistingBackup: Boolean = false
    ) {
        val seq = sequenceCounter.incrementAndGet()
        synchronized(lock) {
            debounceJobs.remove(slotId)?.cancel()
            pendingWrites.remove(slotId)
        }
        commitWrite(
            slotId = slotId,
            sequence = seq,
            character = character,
            triggeredEventIds = triggeredEventIds,
            captureBackupFromPreviousAge = captureBackupFromPreviousAge,
            clearExistingBackup = clearExistingBackup
        )
    }

    suspend fun flushSlot(slotId: Int) {
        val pending = synchronized(lock) {
            debounceJobs.remove(slotId)?.cancel()
            pendingWrites.remove(slotId)
        } ?: return
        commitWrite(
            slotId = slotId,
            sequence = pending.sequence,
            character = pending.character,
            triggeredEventIds = pending.triggeredEventIds,
            captureBackupFromPreviousAge = false,
            clearExistingBackup = false
        )
    }

    suspend fun flushAllPending() {
        val slotIds = synchronized(lock) { pendingWrites.keys.toList() }
        for (slotId in slotIds) {
            flushSlot(slotId)
        }
    }

    fun flushPendingAsync(slotId: Int) {
        scope.launch(ioDispatcher) {
            flushSlot(slotId)
        }
    }

    fun flushAllPendingAsync() {
        scope.launch(ioDispatcher) {
            flushAllPending()
        }
    }

    /**
     * Synchronously drains any dirty debounced save on Activity `onStop()` so sudden background
     * termination does not drop recent actions. No-op in <1ms when nothing is pending.
     */
    fun flushAllPendingBlocking(timeoutMillis: Long = DEFAULT_STOP_FLUSH_TIMEOUT_MILLIS) {
        if (!hasPendingSaves()) return
        runBlocking(ioDispatcher) {
            withTimeoutOrNull(timeoutMillis) {
                flushAllPending()
            }
        }
    }

    /** Drops any un-flushed debounced write when [slotId] is explicitly cleared, restored, or overwritten. */
    fun cancelPendingSlot(slotId: Int) {
        synchronized(lock) {
            debounceJobs.remove(slotId)?.cancel()
            pendingWrites.remove(slotId)
            lastCommittedSequence[slotId] = sequenceCounter.incrementAndGet()
        }
    }

    fun cancelAllPending() {
        synchronized(lock) {
            debounceJobs.values.forEach { it.cancel() }
            debounceJobs.clear()
            pendingWrites.clear()
            val barrier = sequenceCounter.incrementAndGet()
            for (slotId in 0 until MAX_SLOTS) {
                lastCommittedSequence[slotId] = barrier
            }
        }
    }

    private suspend fun commitWrite(
        slotId: Int,
        sequence: Long,
        character: Character,
        triggeredEventIds: Set<String>,
        captureBackupFromPreviousAge: Boolean,
        clearExistingBackup: Boolean
    ) {
        writeMutex.withLock {
            val latestCommitted = synchronized(lock) { lastCommittedSequence[slotId] ?: 0L }
            if (sequence <= latestCommitted) return@withLock
            withContext(ioDispatcher) {
                characterRepository.saveGame(
                    slotId = slotId,
                    character = character,
                    triggeredEventIds = triggeredEventIds,
                    captureBackupFromPreviousAge = captureBackupFromPreviousAge,
                    clearExistingBackup = clearExistingBackup
                )
            }
            synchronized(lock) {
                val existing = lastCommittedSequence[slotId] ?: 0L
                if (sequence > existing) {
                    lastCommittedSequence[slotId] = sequence
                }
            }
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MILLIS = 250L
        const val DEFAULT_STOP_FLUSH_TIMEOUT_MILLIS = 1_500L
    }
}
