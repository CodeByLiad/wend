package com.jinatra.wend.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinatra.wend.data.Accountability
import com.jinatra.wend.data.OnboardingPlan
import com.jinatra.wend.data.OnboardingPreparation
import com.jinatra.wend.data.OnboardingRepository
import com.jinatra.wend.data.OnboardingResult
import com.jinatra.wend.engine.BlockStatus
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.ProposalStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class OnboardingForm(
    val wake: String = "07:00",
    val bedtime: String = "23:00",
    val nextDay: Boolean = false,
    val workday: Boolean = true,
    val style: Accountability = Accountability.BALANCED,
) {
    fun times(): Pair<Int, Int>? {
        val start = parseTime(wake) ?: return null
        val end = (parseTime(bedtime) ?: return null) + if (nextDay) 1440 else 0
        return if (end > start && end % 5 == 0) start to end else null
    }
}

data class OnboardingState(
    val form: OnboardingForm = OnboardingForm(),
    val busy: Boolean = false,
    val error: Boolean = false,
    val invalidTimes: Boolean = false,
    val review: OnboardingPlan? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val repository: OnboardingRepository, private val clock: Clock) : ViewModel() {
    private val defaultWorkday = LocalDate.now(clock.withZone(ZoneId.systemDefault())).dayOfWeek.value <= 5
    private val mutableState = MutableStateFlow(OnboardingState(form = OnboardingForm(workday = defaultWorkday)))
    val state = mutableState.asStateFlow()

    fun edit(form: OnboardingForm) {
        if (!mutableState.value.busy) mutableState.value = mutableState.value.copy(form = form, error = false, invalidTimes = false)
    }
    fun build(words: StarterWords, defaults: Boolean = false) {
        if (mutableState.value.busy) return
        val form = if (defaults) OnboardingForm(workday = defaultWorkday) else mutableState.value.form
        val times = form.times()
        if (times == null) {
            mutableState.value = mutableState.value.copy(invalidTimes = true)
            return
        }
        val (wake, bedtime) = times
        mutableState.value = mutableState.value.copy(form = form, busy = true, error = false, invalidTimes = false, review = null)
        viewModelScope.launch {
            try {
                val routines = starterRoutines(wake, bedtime, words)
                val primary = routines.single { it.dayType == if (form.workday) "workday" else "weekend" }
                val prepared = repository.prepare(routines, primary.id, LocalDate.now(clock.withZone(ZoneId.systemDefault())), Minute(wake), Minute(bedtime), Minute(wake), form.style)
                val plan = (prepared as? OnboardingPreparation.Ready)?.plan
                when {
                    plan == null -> fail()
                    plan.proposal.status == ProposalStatus.INFEASIBLE || plan.proposal.day.blocks.any { it.status != BlockStatus.PLANNED } -> mutableState.value = mutableState.value.copy(busy = false, review = plan)
                    plan.proposal.status != ProposalStatus.OK -> fail()
                    else -> finish(plan, false)
                }
            } catch (error: Exception) {
                fail(error)
            }
        }
    }
    fun acceptDraft() {
        val plan = mutableState.value.review ?: return
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true)
        viewModelScope.launch { finish(plan, true) }
    }
    fun changeTimes() {
        mutableState.value = mutableState.value.copy(busy = false, error = false, review = null)
    }
    private suspend fun finish(plan: OnboardingPlan, accept: Boolean) {
        try {
            when (repository.finish(plan, accept)) {
                is OnboardingResult.Applied, OnboardingResult.AlreadyComplete -> mutableState.value = mutableState.value.copy(busy = false, review = null)
                else -> fail()
            }
        } catch (error: Exception) {
            fail(error)
        }
    }
    private fun fail(error: Exception? = null) {
        if (error is CancellationException) throw error
        mutableState.value = mutableState.value.copy(busy = false, error = true, review = null)
    }
}
