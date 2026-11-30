package com.jinatra.wend.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinatra.wend.data.GenerationPreview
import com.jinatra.wend.data.GenerationResult
import com.jinatra.wend.data.RoutineRepository
import com.jinatra.wend.data.SchedulePreview
import com.jinatra.wend.data.ScheduleRepository
import com.jinatra.wend.data.ScheduleResult
import com.jinatra.wend.data.SettingsRepository
import com.jinatra.wend.data.StatusAction
import com.jinatra.wend.data.StoredDay
import com.jinatra.wend.data.StoredRoutine
import com.jinatra.wend.data.UserSettings
import com.jinatra.wend.engine.BlockStatus
import com.jinatra.wend.engine.Command
import com.jinatra.wend.engine.ErrorCode
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.ProposalStatus
import com.jinatra.wend.engine.Settings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class PersistentTodayState(
    val ui: TodayUiState? = null,
    val loading: Boolean = true,
    val storageError: Boolean = false,
    val choices: List<StoredRoutine> = emptyList(),
    val generation: GenerationPreview? = null,
    val generationIssue: Boolean = false,
)

@HiltViewModel
class PersistentTodayViewModel @Inject constructor(
    private val schedules: ScheduleRepository,
    private val routines: RoutineRepository,
    private val preferences: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    private val mutableState = MutableStateFlow(PersistentTodayState())
    val state = mutableState.asStateFlow()
    private val actions = Mutex()
    private var calendarDate = localDate()
    private var date = calendarDate
    private var stored: StoredDay? = null
    private var settings = UserSettings()
    private var pending: SchedulePreview? = null
    private var observer: Job? = null
    private var settingsObserver: Job? = null
    private var messageId = 0L

    init {
        reload()
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                try {
                    if (localDate() != calendarDate || (date < calendarDate && stored?.activeUntil?.let { now() >= it } == true)) reload() else refresh()
                } catch (error: Exception) {
                    failed(error)
                }
            }
        }
    }

    fun reload() = task {
        settings = preferences.get()
        calendarDate = localDate()
        val local = clock.instant().atZone(ZoneId.systemDefault())
        val minute = local.hour * 60 + local.minute
        schedules.rolloverExpired(calendarDate, minute)
        val previous = schedules.get(calendarDate.minusDays(1))
        date = if (previous != null && previous.activeUntil > 1440 + minute) previous.day.date else calendarDate
        pending = null
        stored = null
        mutableState.value = PersistentTodayState()
        settingsObserver?.cancel()
        settingsObserver = viewModelScope.launch {
            try {
                preferences.observe().collect {
                    settings = it
                    refresh()
                }
            } catch (error: Exception) {
                failed(error)
            }
        }
        observer?.cancel()
        observer = viewModelScope.launch {
            try {
                schedules.observe(date).collect { observed ->
                    val current = stored
                    if (observed != null && current != null && observed.id == current.id && observed.revision < current.revision) return@collect
                    stored = observed
                    refresh()
                }
            } catch (error: Exception) {
                failed(error)
            }
        }
        if (schedules.get(date) == null) {
            val matches = routines.matching(date)
            if (matches.size == 1) {
                generate(matches.single().draft.id)
            } else {
                mutableState.value = mutableState.value.copy(loading = false, choices = routines.observe().first())
            }
        }
    }

    fun chooseRoutine(id: String) = task { generate(id) }
    private suspend fun generate(id: String) {
        val preview = routines.previewGeneration(id, date, Minute(settings.wake), Minute(settings.bedtime), Minute(now()))
        if (preview == null) {
            mutableState.value = mutableState.value.copy(loading = false, choices = routines.observe().first(), generationIssue = true)
            return
        }
        when (preview.proposal.status) {
            ProposalStatus.OK -> applyGeneration(preview)
            ProposalStatus.INFEASIBLE, ProposalStatus.CONFLICT -> mutableState.value = mutableState.value.copy(loading = false, generation = preview)
            else -> mutableState.value = mutableState.value.copy(loading = false, choices = routines.observe().first(), generationIssue = true)
        }
    }
    fun acceptGeneration() = task { mutableState.value.generation?.let { applyGeneration(it) } }
    private suspend fun applyGeneration(preview: GenerationPreview) {
        when (val result = routines.applyGeneration(preview)) {
            is GenerationResult.Generated -> stored = result.stored

            is GenerationResult.Existing -> stored = result.stored

            else -> {
                mutableState.value = mutableState.value.copy(loading = false, generation = null, choices = routines.observe().first())
                return
            }
        }
        mutableState.value = mutableState.value.copy(generation = null, choices = emptyList())
        refresh()
    }
    fun dismissGeneration() {
        task { mutableState.value = mutableState.value.copy(generation = null, choices = routines.observe().first(), generationIssue = false) }
    }
    fun openRunningLate() = sheet(Sheet.RunningLate)
    fun openActions(id: String) = sheet(Sheet.BlockActions(id))
    fun dismissSheet() {
        pending = null
        sheet(null)
    }
    fun messageShown(id: Long) {
        mutableState.value.ui?.let { if (it.message?.id == id) mutableState.value = mutableState.value.copy(ui = it.copy(message = null)) }
    }
    private fun sheet(sheet: Sheet?) {
        mutableState.value.ui?.let { mutableState.value = mutableState.value.copy(ui = it.copy(sheet = sheet)) }
    }

    fun rebuild() = task { request(Command.RebuildDay, now()) }
    fun runningLate(minutes: Int) = task {
        val day = stored?.day ?: return@task
        val running = day.blocks.firstOrNull { it.status == BlockStatus.IN_PROGRESS }
        val current = now()
        when {
            running != null -> request(Command.Overrun(running.id, Minute(running.end.value + minutes)), current, running.id)
            day.blocks.none { it.status == BlockStatus.DONE || it.status == BlockStatus.IN_PROGRESS } -> request(Command.LateWake(Minute(current + minutes)), current + minutes)
            else -> request(Command.RebuildDay, current + minutes)
        }
    }
    fun skip(id: String) = task { request(Command.SkipBlock(id), now(), id) }
    fun retry(id: String) = task { request(Command.RetryBlock(id), now(), id) }
    fun makeFixed(id: String) = task { request(Command.SetFixed(id), now(), id) }
    fun moveLater(id: String, minutes: Int) = task {
        stored?.day?.blocks?.find { it.id == id }?.let { request(Command.MoveBlock(id, Minute(it.start.value + minutes)), now(), id) }
    }
    fun ranOver(id: String, minutes: Int) = task {
        stored?.day?.blocks?.find { it.id == id }?.let { request(Command.Overrun(id, Minute(it.end.value + minutes)), now(), id) }
    }
    fun markDone(id: String) = status(id, StatusAction.DONE)
    fun start(id: String) = status(id, StatusAction.START)
    private fun status(id: String, action: StatusAction) = task {
        val before = stored ?: return@task
        applyResult(schedules.setStatus(date, before.revision, id, action), if (action == StatusAction.DONE) AppliedKind.DONE else AppliedKind.STARTED, before.day.blocks.find { it.id == id }?.title)
    }
    fun undo() = task { stored?.let { applyResult(schedules.undo(date, it.revision, Minute(now())), AppliedKind.UNDONE) } }

    fun approve() = task { pending?.let { applyResult(schedules.apply(it), AppliedKind.PLAN_UPDATED) } }
    fun allowPastBedtime() = task {
        val reviewed = pending ?: return@task
        request(reviewed.command, reviewed.now.value, target(reviewed.command), reviewed.settings.copy(allowPastBedtime = true))
    }
    private suspend fun request(command: Command, at: Int, target: String? = null, engineSettings: Settings = Settings()) {
        val preview = schedules.preview(date, command, Minute(at), engineSettings) ?: return
        when (preview.proposal.status) {
            ProposalStatus.REJECTED -> notify(Outcome.Rejected(preview.proposal.errors.firstOrNull()?.code))

            ProposalStatus.NO_HORIZON -> notify(Outcome.NoTimeLeft)

            ProposalStatus.OK -> when {
                preview.proposal.day == preview.before.day -> notify(Outcome.NothingToChange)
                applyWithoutReview(command, settings.autoApply) -> applyResult(schedules.apply(preview), if (command is Command.SkipBlock) AppliedKind.SKIPPED else AppliedKind.PLAN_UPDATED)
                else -> review(preview, target)
            }

            else -> review(preview, target)
        }
    }
    private fun review(preview: SchedulePreview, target: String?) {
        pending = preview
        sheet(Sheet.Review(Outcome.NeedsApproval(preview.proposal, preview.settings, preview.command, preview.now.value, target)))
    }
    private suspend fun applyResult(result: ScheduleResult, kind: AppliedKind, title: String? = null) {
        when (result) {
            is ScheduleResult.Applied -> {
                stored = result.stored
                refresh()
                notify(Outcome.Applied(kind, title))
            }

            is ScheduleResult.NoChange -> notify(Outcome.NothingToChange)

            is ScheduleResult.NotApplicable -> notify(Outcome.Rejected(result.proposal.errors.firstOrNull()?.code))

            ScheduleResult.Stale -> {
                stored = schedules.get(date)
                refresh()
                notify(Outcome.PlanChanged)
            }

            ScheduleResult.InvalidStatus -> notify(Outcome.Rejected(ErrorCode.INVALID_TARGET))

            else -> notify(Outcome.NothingToChange)
        }
    }
    private fun notify(outcome: Outcome) {
        pending = null
        mutableState.value.ui?.let { mutableState.value = mutableState.value.copy(ui = it.copy(sheet = null, message = Message(messageId++, outcome))) }
    }
    private suspend fun refresh() {
        val record = stored
        if (record == null) {
            return
        }
        val undo = schedules.canUndo(record.day.date)
        if (stored != record || record.day.date != date) return
        val current = now()
        val previous = mutableState.value.ui
        mutableState.value = mutableState.value.copy(
            loading = false,
            storageError = false,
            ui = TodayUiState(date, current, buildTodayModel(record.day, current), undo, false, previous?.sheet, previous?.message),
        )
    }
    private fun localDate() = LocalDate.now(clock.withZone(ZoneId.systemDefault()))
    private fun now(): Int {
        val local = clock.instant().atZone(ZoneId.systemDefault())
        return (ChronoUnit.DAYS.between(date, local.toLocalDate()) * 1440 + local.hour * 60 + local.minute).coerceIn(0, 2880).toInt()
    }
    private fun task(block: suspend () -> Unit) = viewModelScope.launch {
        actions.withLock {
            try {
                block()
            } catch (error: Exception) {
                failed(error)
            }
        }
    }
    private fun failed(error: Exception) {
        if (error is CancellationException) throw error
        mutableState.value = mutableState.value.copy(loading = false, storageError = true)
    }
}

private fun target(command: Command): String? = when (command) {
    is Command.Overrun -> command.id
    is Command.MoveBlock -> command.id
    is Command.RetryBlock -> command.id
    is Command.SkipBlock -> command.id
    is Command.SetFixed -> command.id
    is Command.EditBlock -> command.id
    else -> null
}
