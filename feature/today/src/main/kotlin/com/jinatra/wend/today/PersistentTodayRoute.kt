package com.jinatra.wend.today

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinatra.wend.designsystem.PrimaryButton
import com.jinatra.wend.designsystem.QuietButton
import com.jinatra.wend.designsystem.Space
import com.jinatra.wend.designsystem.WendTheme
import com.jinatra.wend.engine.Kind

@Composable
fun PersistentTodayRoute(viewModel: PersistentTodayViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        object : TodayActions {
            override fun runningLate() {
                viewModel.openRunningLate()
            }
            override fun rebuild() {
                viewModel.rebuild()
            }
            override fun markDone(id: String) {
                viewModel.markDone(id)
            }
            override fun openActions(id: String) {
                viewModel.openActions(id)
            }
            override fun retry(id: String) {
                viewModel.retry(id)
            }
            override fun undo() {
                viewModel.undo()
            }
            override fun messageShown(id: Long) {
                viewModel.messageShown(id)
            }
        }
    }
    when {
        state.storageError -> PersistentStatus(stringResource(R.string.saved_day_unavailable)) { PrimaryButton(stringResource(R.string.saved_day_retry), { viewModel.reload() }) }

        state.loading -> PersistentStatus(stringResource(R.string.saved_day_loading))

        state.ui == null -> PersistentStatus(stringResource(R.string.saved_day_choose)) {
            if (state.generationIssue) Text(stringResource(R.string.saved_day_generation_issue), style = MaterialTheme.typography.bodyLarge)
            state.choices.forEach { routine -> QuietButton(routine.draft.name, { viewModel.chooseRoutine(routine.draft.id) }, Modifier.fillMaxWidth()) }
        }

        else -> TodayScreen(requireNotNull(state.ui), actions)
    }
    when (val sheet = state.ui?.sheet) {
        Sheet.RunningLate -> RunningLateSheet({ viewModel.runningLate(it) }, viewModel::dismissSheet)

        is Sheet.BlockActions -> state.ui?.model?.let { model ->
            val block = (model.sections.flatMap { it.items }.filterIsInstance<TimelineItem.Row>().map { it.block } + model.offPlan).find { it.id == sheet.blockId }
            block?.let {
                BlockActionsSheet(
                    it.title, it.status, it.kind == Kind.FIXED, viewModel::dismissSheet,
                    { viewModel.start(it.id) }, { viewModel.markDone(it.id) }, { delay -> viewModel.moveLater(it.id, delay) },
                    { delay -> viewModel.ranOver(it.id, delay) }, { viewModel.skip(it.id) }, { viewModel.makeFixed(it.id) },
                    canStart = model.allBlocks().none { it.status == com.jinatra.wend.engine.BlockStatus.IN_PROGRESS },
                )
            }
        }

        is Sheet.Review -> ReviewSheet(sheet.proposal, !sheet.settings.allowPastBedtime, { viewModel.approve() }, { viewModel.allowPastBedtime() }, viewModel::dismissSheet)

        null -> Unit
    }
    state.generation?.let { preview ->
        ReviewSheet(preview.proposal, false, { viewModel.acceptGeneration() }, {}, viewModel::dismissGeneration)
    }
}

@Composable
private fun PersistentStatus(text: String, actions: @Composable () -> Unit = {}) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            Text(text, style = MaterialTheme.typography.headlineMedium)
            actions()
        }
    }
}

@Preview(name = "Saved data error light", widthDp = 393)
@Preview(name = "Saved data error dark", widthDp = 393, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedErrorPreview() {
    WendTheme { PersistentStatus(stringResource(R.string.saved_day_unavailable)) }
}
