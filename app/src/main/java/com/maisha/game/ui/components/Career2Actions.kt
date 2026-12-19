package com.maisha.game.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.ComebackActionType
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.GapExplanationReason
import com.maisha.game.data.model.GigWorkType
import com.maisha.game.data.model.LeaveActionType
import com.maisha.game.data.model.ManagerReportAction
import com.maisha.game.data.model.ResignationMode
import com.maisha.game.data.model.StretchProject
import com.maisha.game.data.model.TrainingActionType
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.NegotiationTactics

/**
 * Grouped Career 2.0 UI callbacks supplied via [LocalCareer2Actions] so composables inside
 * [com.maisha.game.ui.main.LifeScreen] and [com.maisha.game.ui.main.CareerScreen] stay well
 * below the JVM 255-parameter limit.
 */
@Immutable
data class Career2Actions(
    val onSelectCareerBranch: (String) -> Unit = {},
    val onTrainCompetency: (TrainingActionType, CompetencyType?) -> Unit = { _, _ -> },
    val onSetYearPlan: (YearPlan) -> Unit = {},
    val onApplyAutoYearPlan: (WorkEffort) -> Unit = {},
    val onStartStretchProject: (StretchProject) -> Unit = {},
    val onShareStretchProject: (String, String) -> Unit = { _, _ -> },
    val onAppealPerformanceReview: () -> Unit = {},
    val onDismissReviewDay: () -> Unit = {},
    val onSubmitJobApplication: (String, String?) -> Unit = { _, _ -> },
    val onNegotiateOffer: (String, NegotiationTactics, Int) -> Unit = { _, _, _ -> },
    val onAcceptJobOffer: (String, ResignationMode) -> Unit = { _, _ -> },
    val onResolveCounterOffer: (Boolean, ResignationMode) -> Unit = { _, _ -> },
    val onResignWithNotice: (ResignationMode) -> Unit = {},
    val onReconnectNetworkContact: (String) -> Unit = {},
    val onLaunchPanelInterviewForApp: (String) -> Unit = {},
    val onCashOutEquityGrant: (String) -> Unit = {},
    val onResolveRivalLoss: (String) -> Unit = {},
    val onAdoptProtege: (String) -> Unit = {},
    val onManagerAction: (String?, ManagerReportAction) -> Unit = { _, _ -> },
    val onExecuteExecDecision: (ExecDecisionType) -> Unit = {},
    val onJobModeAction: (String) -> Unit = {},
    val onCountryWorkAction: (String) -> Unit = {},
    val onWorkLifeAction: (LeaveActionType) -> Unit = {},
    val onSelectGapExplanation: (GapExplanationReason) -> Unit = {},
    val onComebackAction: (ComebackActionType) -> Unit = {},
    val onEnterFreelance: () -> Unit = {},
    val onWorkGigShift: (GigWorkType) -> Unit = {},
    val onPitchFreelanceClient: () -> Unit = {},
    val onCollectFreelanceReceivables: () -> Unit = {},
    val onContributeVoluntaryPension: (Int) -> Unit = {},
    val onTakeLeapToStartup: (String, BusinessIndustry, Int) -> Unit = { _, _, _ -> },
    val onSpinOutIntrapreneur: (String) -> Unit = {},
    val onActivatePhasedRetirement: () -> Unit = {},
    val onRetireGoldenHandshake: () -> Unit = {},
    val onDismissRetirementFarewell: () -> Unit = {},
    val onPostRetirementConsult: () -> Unit = {},
    val onUnretire: () -> Unit = {},
    val onContestAgeBiasRefresh: () -> Unit = {}
)

val LocalCareer2Actions = compositionLocalOf { Career2Actions() }
