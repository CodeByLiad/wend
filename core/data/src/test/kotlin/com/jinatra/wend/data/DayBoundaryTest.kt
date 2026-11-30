package com.jinatra.wend.data

import com.jinatra.wend.engine.Block
import com.jinatra.wend.engine.BlockStatus
import com.jinatra.wend.engine.Day
import com.jinatra.wend.engine.Kind
import com.jinatra.wend.engine.Minute
import com.jinatra.wend.engine.Priority
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDate

class DayBoundaryTest :
    FunSpec({
        test("only planned and in-progress intervals extend the overnight day boundary") {
            val block = Block("00000000-0000-4000-8000-000000000001", "Late task", Kind.FLEXIBLE, Minute(1470), Minute(1500), 30, 15, Priority.NORMAL)
            val dropped = block.copy(id = "00000000-0000-4000-8000-000000000002", start = Minute(1800), end = Minute(1830), status = BlockStatus.DROPPED)
            val done = block.copy(id = "00000000-0000-4000-8000-000000000003", start = Minute(1740), end = Minute(1770), status = BlockStatus.DONE)
            val day = Day(LocalDate.of(2026, 11, 30), Minute(420), Minute(1470), listOf(block, dropped, done))
            val stored = StoredDay("00000000-0000-4000-8000-000000000004", 0, day, 0, 0)
            stored.activeUntil shouldBe 1500
            stored.copy(day = day.copy(blocks = listOf(block.copy(status = BlockStatus.IN_PROGRESS, end = Minute(1530)), dropped, done))).activeUntil shouldBe 1530
            stored.copy(day = day.copy(blocks = listOf(block.copy(status = BlockStatus.DONE), dropped, done))).activeUntil shouldBe 1470
        }
    })
