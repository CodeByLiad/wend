package com.jinatra.wend.planner

import com.jinatra.wend.engine.Command
import com.jinatra.wend.engine.Day
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.ProposalStatus
import com.jinatra.wend.engine.SchedulingEngine
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.util.UUID

class StarterRoutinesTest :
    FunSpec({
        val words = StarterWords("Workday", "Weekend", "Morning", "Focus", "Personal", "Meal", "Move", "Wind down", "Care", "Focus", "Rest")
        test("form validation distinguishes overnight bedtime and preserves off-grid wake") {
            OnboardingForm(wake = "07:23", bedtime = "00:30", nextDay = true).times() shouldBe (443 to 1470)
            OnboardingForm(wake = "07:23", bedtime = "00:30").times() shouldBe null
            OnboardingForm(bedtime = "23:03").times() shouldBe null
            OnboardingForm(wake = "23:00", bedtime = "23:00").times() shouldBe null
        }
        test("time fields accept real 24-hour times and reject invalid values") {
            parseTime("7:05") shouldBe 425
            parseTime("07:23") shouldBe 443
            parseTime("23:55") shouldBe 1435
            listOf("24:00", "12:60", "no", "7:5", "", "12:000").forEach { parseTime(it) shouldBe null }
        }
        test("starter routines use independent UUID templates and weekday recurrence") {
            val routines = starterRoutines(420, 1380, words)
            routines.map { it.dayType } shouldBe listOf("workday", "weekend")
            val ids = routines.flatMap { it.activities.map { it.block.id } }
            ids.distinct().size shouldBe 10
            ids.forEach { UUID.fromString(it).toString() shouldBe it }
            routines[0].recurrence.matches(LocalDate.of(2026, 11, 30)) shouldBe true
            routines[0].recurrence.matches(LocalDate.of(2026, 12, 5)) shouldBe false
            routines[1].recurrence.matches(LocalDate.of(2026, 12, 5)) shouldBe true
        }
        test("off-grid wake and overnight bedtime produce valid templates and an engine plan") {
            starterRoutines(443, 1470, words).forEach { routine ->
                val seed = Day(LocalDate.of(2026, 11, 30), Minute(443), Minute(1470), routine.activities.map { it.block })
                SchedulingEngine.propose(seed, Command.Undo(seed), Minute(443)).status shouldBe ProposalStatus.OK
                val proposal = SchedulingEngine.propose(seed, Command.RebuildDay, Minute(443))
                proposal.status shouldBe ProposalStatus.OK
                proposal.day.blocks.all { it.start.value % 5 == 0 && it.end.value % 5 == 0 } shouldBe true
                proposal.day.blocks.last().end.value shouldBe 1470
            }
        }
    })
