package com.jinatra.wend.today

import com.jinatra.wend.engine.BlockStatus
import com.jinatra.wend.engine.Command
import com.jinatra.wend.engine.ProposalStatus

internal enum class BlockAction { START, DONE, LATER_30, LATER_60, OVERRUN_15, OVERRUN_30, MAKE_FIXED, SKIP }

internal fun blockActions(status: BlockStatus, fixed: Boolean, canStart: Boolean = true): List<BlockAction> = buildList {
    if (status == BlockStatus.PLANNED && canStart) add(BlockAction.START)
    if (status == BlockStatus.PLANNED || status == BlockStatus.IN_PROGRESS) add(BlockAction.DONE)
    if (status == BlockStatus.IN_PROGRESS) {
        add(BlockAction.OVERRUN_15)
        add(BlockAction.OVERRUN_30)
    } else if (status in setOf(BlockStatus.PLANNED, BlockStatus.MISSED, BlockStatus.DROPPED, BlockStatus.UNPLACED)) {
        if (!fixed) {
            add(BlockAction.LATER_30)
            add(BlockAction.LATER_60)
            if (status == BlockStatus.PLANNED) add(BlockAction.MAKE_FIXED)
        }
        add(BlockAction.SKIP)
    }
}

/** Undo and status-only actions have separate explicit paths. Rebuilds follow the saved approval preference. */
internal fun applyWithoutReview(command: Command, autoApply: Boolean, status: ProposalStatus = ProposalStatus.OK): Boolean = status == ProposalStatus.OK && (autoApply || command is Command.SkipBlock || command is Command.SetFixed)

internal fun TodayModel.allBlocks() = sections.flatMap { it.items }.filterIsInstance<TimelineItem.Row>().map { it.block } + offPlan
