package com.maisha.game.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting
import com.maisha.game.data.local.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * User-configurable visual quality override in Settings > Appearance.
 */
enum class PerformanceTierSetting(val storageKey: String) {
    AUTO("auto"),
    HIGH("high"),
    BATTERY_SAVER("battery_saver");

    companion object {
        fun fromStorageKey(value: String?): PerformanceTierSetting =
            entries.firstOrNull { it.storageKey == value } ?: AUTO
    }
}

/**
 * Runtime graphics fidelity tier used by Compose UI to decide whether blur, Haze glass,
 * and offscreen DstIn blending run or step down to crisp solid translucent surfaces.
 */
enum class PerformanceTier {
    HIGH,
    LOW
}

/**
 * Pure, platform-free evaluator combining manual override, low-RAM flag,
 * total physical memory, and measured rolling frame durations.
 */
object PerformanceTierEvaluator {

    /** 4 GiB boundary catches 2-4 GB entry-level phones (such as itel A665L). */
    const val LOW_RAM_THRESHOLD_BYTES: Long = 4L * 1024L * 1024L * 1024L

    /** 60 Hz frame budget is 16.6ms; > 24ms signals clear GPU/UI pressure. */
    const val SLOW_FRAME_THRESHOLD_MS: Double = 24.0
    const val FRAME_WINDOW_SIZE: Int = 24
    const val SLOW_FRAME_DOWNGRADE_COUNT: Int = 6

    fun evaluate(
        setting: PerformanceTierSetting,
        isLowRamDevice: Boolean,
        totalRamBytes: Long,
        slowFrameDetected: Boolean
    ): PerformanceTier = when (setting) {
        PerformanceTierSetting.HIGH -> PerformanceTier.HIGH
        PerformanceTierSetting.BATTERY_SAVER -> PerformanceTier.LOW
        PerformanceTierSetting.AUTO -> {
            val lowMemoryHardware = isLowRamDevice ||
                (totalRamBytes in 1L..LOW_RAM_THRESHOLD_BYTES)
            if (lowMemoryHardware || slowFrameDetected) {
                PerformanceTier.LOW
            } else {
                PerformanceTier.HIGH
            }
        }
    }

    fun exceedsJankBudget(recentFrameDurationsMs: List<Double>): Boolean {
        if (recentFrameDurationsMs.size < FRAME_WINDOW_SIZE / 2) return false
        val slowFrames = recentFrameDurationsMs.count { it > SLOW_FRAME_THRESHOLD_MS }
        return slowFrames >= SLOW_FRAME_DOWNGRADE_COUNT
    }
}

@Singleton
class PerformanceTierMonitor @Inject constructor(
    @ApplicationContext context: Context,
    settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val hardwareSignals: HardwareSignals = readHardwareSignals(context)

    private val frameWindowLock = Any()
    private val recentFrameDurationsMs = ArrayDeque<Double>(PerformanceTierEvaluator.FRAME_WINDOW_SIZE)
    private val slowFramesDetected = MutableStateFlow(false)

    val selectedSetting: StateFlow<PerformanceTierSetting> =
        settingsRepository.performanceTierSetting.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = PerformanceTierSetting.AUTO
        )

    val resolvedTier: StateFlow<PerformanceTier> = combine(
        selectedSetting,
        slowFramesDetected
    ) { setting, slowDetected ->
        PerformanceTierEvaluator.evaluate(
            setting = setting,
            isLowRamDevice = hardwareSignals.isLowRamDevice,
            totalRamBytes = hardwareSignals.totalRamBytes,
            slowFrameDetected = slowDetected
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = PerformanceTierEvaluator.evaluate(
            setting = PerformanceTierSetting.AUTO,
            isLowRamDevice = hardwareSignals.isLowRamDevice,
            totalRamBytes = hardwareSignals.totalRamBytes,
            slowFrameDetected = false
        )
    )

    data class HardwareSignals(
        val isLowRamDevice: Boolean,
        val totalRamBytes: Long
    )

    fun recordFrameDurationMs(durationMs: Double) {
        if (slowFramesDetected.value || !durationMs.isFinite() || durationMs <= 0.0) return
        val shouldDowngrade = synchronized(frameWindowLock) {
            if (recentFrameDurationsMs.size >= PerformanceTierEvaluator.FRAME_WINDOW_SIZE) {
                recentFrameDurationsMs.removeFirst()
            }
            recentFrameDurationsMs.addLast(durationMs)
            PerformanceTierEvaluator.exceedsJankBudget(recentFrameDurationsMs)
        }
        if (shouldDowngrade) {
            slowFramesDetected.value = true
        }
    }

    @VisibleForTesting
    internal fun resetFrameSamplesForTest() {
        synchronized(frameWindowLock) {
            recentFrameDurationsMs.clear()
        }
        slowFramesDetected.value = false
    }

    fun attachFrameMetrics(window: Window): FrameMetricsHandle {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return NoOpFrameMetricsHandle
        }
        return Api24FrameMetricsHandle(window, this)
    }

    interface FrameMetricsHandle {
        fun detach()
    }

    private object NoOpFrameMetricsHandle : FrameMetricsHandle {
        override fun detach() = Unit
    }

    @RequiresApi(Build.VERSION_CODES.N)
    private class Api24FrameMetricsHandle(
        private val window: Window,
        monitor: PerformanceTierMonitor
    ) : FrameMetricsHandle {
        private val detached = AtomicBoolean(false)
        private val mainHandler = Handler(Looper.getMainLooper())
        private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            if (detached.get()) return@OnFrameMetricsAvailableListener
            val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (totalNs > 0L) {
                monitor.recordFrameDurationMs(totalNs / 1_000_000.0)
            }
        }

        init {
            runCatching {
                window.addOnFrameMetricsAvailableListener(listener, mainHandler)
            }
        }

        override fun detach() {
            if (detached.compareAndSet(false, true)) {
                runCatching { window.removeOnFrameMetricsAvailableListener(listener) }
            }
        }
    }

    companion object {
        fun readHardwareSignals(context: Context): HardwareSignals {
            val activityManager = runCatching {
                context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            }.getOrNull() ?: return HardwareSignals(isLowRamDevice = false, totalRamBytes = 0L)

            val isLowRam = runCatching { activityManager.isLowRamDevice }.getOrDefault(false)
            val memInfo = ActivityManager.MemoryInfo()
            val totalMem = runCatching {
                activityManager.getMemoryInfo(memInfo)
                memInfo.totalMem
            }.getOrDefault(0L)
            return HardwareSignals(
                isLowRamDevice = isLowRam,
                totalRamBytes = totalMem
            )
        }
    }
}
