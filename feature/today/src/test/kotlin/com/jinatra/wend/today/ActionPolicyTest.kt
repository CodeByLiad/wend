package com.jinatra.wend.today

import com.jinatra.wend.engine.Block
import com.jinatra.wend.engine.BlockStatus
import com.jinatra.wend.engine.Command
import com.jinatra.wend.engine.Day
import com.jinatra.wend.engine.Kind
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.Priority
import com.jinatra.wend.engine.ProposalStatus
import com.jinatra.wend.engine.SchedulingEngine
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDate

class ActionPolicyTest :
    FunSpec({
        val block = Block("a", "Task", Kind.FLEXIBLE, Minute(540), Minute(570), 30, 15, Priority.NORMAL)
        val day = Day(LocalDate.of(2026, 11, 30), Minute(420), Minute(1380), listOf(block))
        test("single-target rebuilds wait for approval by default and honor explicit auto apply") {
            val cases = listOf(
                day.copy(blocks = listOf(block.copy(status = BlockStatus.IN_PROGRESS))) to Command.Overrun("a", Minute(600)),
                day to Command.MoveBlock("a", Minute(600)),
                day.copy(blocks = listOf(block.copy(status = BlockStatus.MISSED))) to Command.RetryBlock("a"),
                day to Command.EditBlock("a", block.copy(title = "Edited")),
                day to Command.AddBlock(block.copy(id = "b", start = Minute(600), end = Minute(630)), Minute(600)),
            )
            cases.forEach { (before, command) ->
                val proposal = SchedulingEngine.propose(before, command, Minute(480))
                proposal.status shouldBe ProposalStatus.OK
                proposal.changes.size shouldBe 1
                applyWithoutReview(command, false, proposal.status) shouldBe false
                applyWithoutReview(command, true, proposal.status) shouldBe true
            }
        }
        test("wake and bedtime-only proposals still require approval and explain the changed field") {
            val wake = Command.LateWake(Minute(445))
            val first = SchedulingEngine.propose(day, wake, Minute(445))
            first.changes shouldBe emptyList()
            applyWithoutReview(wake, false) shouldBe false
            proposalDayLines(first) shouldBe listOf(DayChangeLine(DayField.WAKE, Minute(420), Minute(445)))
            val bedtime = Command.SetBedtime(Minute(1320))
            val second = SchedulingEngine.propose(day, bedtime, Minute(480))
            second.changes shouldBe emptyList()
            applyWithoutReview(bedtime, false) shouldBe false
            proposalDayLines(second) shouldBe listOf(DayChangeLine(DayField.BEDTIME, Minute(1380), Minute(1320)))
        }
        test("direct skip and fixed actions need no second approval but failed proposals never apply") {
            listOf(Command.SkipBlock("a"), Command.SetFixed("a")).forEach { command ->
                applyWithoutReview(command, false) shouldBe true
                ProposalStatus.entries.filter { it != ProposalStatus.OK }.forEach { status -> applyWithoutReview(command, true, status) shouldBe false }
            }
        }
        test("fixed planned activity offers start done skip with no invalid move or make fixed") {
            blockActions(BlockStatus.PLANNED, true) shouldBe listOf(BlockAction.START, BlockAction.DONE, BlockAction.SKIP)
        }
        test("in-progress activities retain overrun for every kind without move or skip") {
            Kind.entries.forEach { kind -> blockActions(BlockStatus.IN_PROGRESS, kind == Kind.FIXED) shouldBe listOf(BlockAction.DONE, BlockAction.OVERRUN_15, BlockAction.OVERRUN_30) }
        }
        test("dormant actions respect engine preconditions and historical activities are read-only") {
            listOf(BlockStatus.MISSED, BlockStatus.DROPPED, BlockStatus.UNPLACED).forEach { status ->
                blockActions(status, true) shouldBe listOf(BlockAction.SKIP)
                blockActions(status, false) shouldBe listOf(BlockAction.LATER_30, BlockAction.LATER_60, BlockAction.SKIP)
            }
            listOf(BlockStatus.DONE, BlockStatus.SKIPPED).forEach { status ->
                blockActions(status, true) shouldBe emptyList()
                blockActions(status, false) shouldBe emptyList()
            }
        }
        test("another in-progress activity hides Start while retaining legal planned actions") {
            blockActions(BlockStatus.PLANNED, true, canStart = false) shouldBe listOf(BlockAction.DONE, BlockAction.SKIP)
            blockActions(BlockStatus.PLANNED, false, canStart = false) shouldBe listOf(BlockAction.DONE, BlockAction.LATER_30, BlockAction.LATER_60, BlockAction.MAKE_FIXED, BlockAction.SKIP)
        }
    })
