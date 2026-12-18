package com.maisha.game.ui.moments

import androidx.compose.runtime.Immutable
import com.maisha.game.data.model.JobInterviewSession
import com.maisha.game.data.model.Person
import com.maisha.game.domain.ExamFocusChallenge
import com.maisha.game.domain.MomentKind

/**
 * UI state describing which Moment is currently on screen. The ViewModel owns this value and the
 * host composable only draws it and reports raw input back as data.
 */
@Immutable
sealed class ActiveMoment {
    abstract val kind: MomentKind

    /** Seed used to make driving courses, haggle sweet spots, and line orders reproducible. */
    abstract val seed: Long

    data class JobInterview(val session: JobInterviewSession, override val seed: Long) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.JOB_INTERVIEW
    }

    data class DrivingTest(override val seed: Long) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.DRIVING_TEST
    }

    data class ExamSprint(val challenge: ExamFocusChallenge, override val seed: Long) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.EXAM_SPRINT
    }

    data class Haggle(
        val catalogId: String,
        val itemName: String,
        val stickerPrice: Int,
        override val seed: Long
    ) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.HAGGLE
    }

    data class DatingBanter(val prospect: Person, override val seed: Long) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.DATING_BANTER
    }

    data class BusinessPitch(
        val businessId: String,
        val businessName: String,
        override val seed: Long
    ) : ActiveMoment() {
        override val kind: MomentKind get() = MomentKind.BUSINESS_PITCH
    }
}
