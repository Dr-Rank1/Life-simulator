// app/src/main/java/com/maisha/game/domain/EffortResolver.kt
package com.maisha.game.domain

import com.maisha.game.data.model.StudyEffort
import com.maisha.game.data.model.WorkEffort

/**
 * Single source of truth for study/work effort numeric deltas (Prompt 28 tuned values).
 *
 * [workYear*] deltas apply during annual [CareerEngine.workYear]; [workEvent*] apply from
 * work-tagged event choices via [CareerEngine.applyWorkEffort] (different ranges by design).
 */
object EffortResolver {

    fun studyGpaDelta(effort: StudyEffort, rng: GameRandom = GameRandom.unseeded()): Float = when (effort) {
        StudyEffort.SLACK -> -rng.nextDouble(0.1, 0.31).toFloat()
        StudyEffort.NORMAL -> rng.nextDouble(0.05, 0.16).toFloat()
        StudyEffort.HARD -> rng.nextDouble(0.1, 0.31).toFloat()
    }

    fun studySmartsDelta(effort: StudyEffort): Int = when (effort) {
        StudyEffort.SLACK -> -1
        StudyEffort.NORMAL -> 1
        StudyEffort.HARD -> 2
    }

    fun studyHappinessDelta(effort: StudyEffort): Int =
        if (effort == StudyEffort.HARD) -1 else 0

    fun workYearPerformanceDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int = when (effort) {
        WorkEffort.COAST -> -rng.nextInt(5, 16)
        WorkEffort.NORMAL -> rng.nextInt(-2, 6)
        WorkEffort.GRIND -> rng.nextInt(5, 16)
    }

    fun workYearHappinessDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int = when (effort) {
        WorkEffort.COAST -> rng.nextInt(1, 4)
        WorkEffort.NORMAL -> rng.nextInt(0, 2)
        WorkEffort.GRIND -> -rng.nextInt(2, 6)
    }

    fun workYearHealthDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int = when (effort) {
        WorkEffort.GRIND -> -rng.nextInt(1, 4)
        else -> 0
    }

    fun workEventPerformanceDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int = when (effort) {
        WorkEffort.COAST -> -rng.nextInt(8, 18)
        WorkEffort.NORMAL -> rng.nextInt(0, 6)
        WorkEffort.GRIND -> rng.nextInt(8, 18)
    }

    fun workEventHappinessDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int = when (effort) {
        WorkEffort.COAST -> rng.nextInt(2, 6)
        WorkEffort.NORMAL -> 0
        WorkEffort.GRIND -> -rng.nextInt(4, 10)
    }

    fun workEventHealthDelta(effort: WorkEffort, rng: GameRandom = GameRandom.unseeded()): Int =
        if (effort == WorkEffort.GRIND) -rng.nextInt(2, 6) else 0
}
