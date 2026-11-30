package com.jinatra.wend.data

import androidx.room.withTransaction
import com.jinatra.wend.engine.Command
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.Proposal
import com.jinatra.wend.engine.ProposalStatus
import com.jinatra.wend.engine.SchedulingEngine
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

class OnboardingPlan internal constructor(
    internal val routines: List<RoutineDraft>,
    internal val primary: RoutineDraft,
    internal val date: LocalDate,
    internal val wake: Minute,
    internal val bedtime: Minute,
    internal val now: Minute,
    internal val accountability: Accountability,
    internal val ids: Map<String, String>,
    val proposal: Proposal,
)
sealed interface OnboardingPreparation {
    data class Ready(val plan: OnboardingPlan) : OnboardingPreparation
    data class Invalid(val errors: List<RoutineSaveResult.Invalid>) : OnboardingPreparation
}
sealed interface OnboardingResult {
    data class Applied(val stored: StoredDay) : OnboardingResult
    data object AlreadyComplete : OnboardingResult
    data object Stale : OnboardingResult
    data class NeedsReview(val proposal: Proposal) : OnboardingResult
}

@Singleton
class OnboardingRepository @Inject internal constructor(
    private val db: WendDatabase,
    private val routines: RoutineRepository,
    private val settings: SettingsRepository,
) {
    fun prepare(
        drafts: List<RoutineDraft>,
        primaryId: String,
        date: LocalDate,
        wake: Minute,
        bedtime: Minute,
        now: Minute,
        accountability: Accountability = Accountability.BALANCED,
    ): OnboardingPreparation {
        val errors = drafts.mapNotNull(::validateRoutine).toMutableList()
        val primary = drafts.singleOrNull { it.id == primaryId }
        if (primary == null || drafts.map { it.id }.distinct().size != drafts.size) {
            errors += RoutineSaveResult.Invalid(setOf(RoutineFieldError.INVALID_UUID), emptyList())
        }
        if (errors.isNotEmpty()) return OnboardingPreparation.Invalid(errors)
        val combined = primary!!.copy(activities = drafts.flatMap { it.activities })
        validateRoutine(combined)?.let { return OnboardingPreparation.Invalid(listOf(it)) }
        val ids = primary.activities.associate { it.block.id to UUID.randomUUID().toString() }
        val seed = materialize(primary, date, wake, bedtime, ids)
        return OnboardingPreparation.Ready(OnboardingPlan(drafts, primary, date, wake, bedtime, now, accountability, ids, SchedulingEngine.propose(seed, Command.RebuildDay, now)))
    }

    /** Routines, first day and completed settings commit together or none of them do. */
    suspend fun finish(plan: OnboardingPlan, acceptInfeasible: Boolean = false): OnboardingResult = try {
        db.withTransaction {
            val preferences = settings.get()
            if (preferences.onboardingComplete) return@withTransaction OnboardingResult.AlreadyComplete
            val seed = materialize(plan.primary, plan.date, plan.wake, plan.bedtime, plan.ids)
            val proposal = SchedulingEngine.propose(seed, Command.RebuildDay, plan.now)
            if (proposal.status != ProposalStatus.OK && !(acceptInfeasible && proposal.status == ProposalStatus.INFEASIBLE)) {
                return@withTransaction OnboardingResult.NeedsReview(proposal)
            }
            var selected: StoredRoutine? = null
            for (draft in plan.routines) {
                val saved = routines.save(draft) as? RoutineSaveResult.Saved ?: throw SetupStale()
                if (draft.id == plan.primary.id) selected = saved.routine
            }
            val preview = GenerationPreview(requireNotNull(selected), plan.date, plan.wake, plan.bedtime, plan.now, proposal, plan.ids)
            val generated = routines.applyGeneration(preview)
            val stored = when (generated) {
                is GenerationResult.Generated -> generated.stored
                else -> throw SetupStale()
            }
            settings.update { preferences.copy(onboardingComplete = true, wake = plan.wake.value, bedtime = plan.bedtime.value, accountability = plan.accountability) }
            OnboardingResult.Applied(stored)
        }
    } catch (_: SetupStale) {
        OnboardingResult.Stale
    }

    private class SetupStale : RuntimeException()
}
