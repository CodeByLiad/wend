package com.jinatra.wend.planner

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinatra.wend.data.Accountability
import com.jinatra.wend.designsystem.Hairline
import com.jinatra.wend.designsystem.PrimaryButton
import com.jinatra.wend.designsystem.QuietButton
import com.jinatra.wend.designsystem.Space
import com.jinatra.wend.designsystem.WendTheme

@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val words = StarterWords(
        stringResource(R.string.starter_workday), stringResource(R.string.starter_weekend), stringResource(R.string.starter_morning), stringResource(R.string.starter_focus),
        stringResource(R.string.starter_personal), stringResource(R.string.starter_meal), stringResource(R.string.starter_move), stringResource(R.string.starter_wind),
        stringResource(R.string.category_care), stringResource(R.string.category_focus), stringResource(R.string.category_rest),
    )
    OnboardingScreen(state, viewModel::edit, { viewModel.build(words) }, { viewModel.build(words, defaults = true) }, viewModel::acceptDraft, viewModel::changeTimes)
}

@Composable
fun OnboardingScreen(state: OnboardingState, onFormChange: (OnboardingForm) -> Unit, onBuild: () -> Unit, onDefaults: () -> Unit, onAccept: () -> Unit, onChangeTimes: () -> Unit) {
    val form = state.form
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.setup_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Hairline()
            if (state.review != null) {
                Text(stringResource(R.string.setup_review_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.setup_review_body), style = MaterialTheme.typography.bodyLarge)
                state.review.proposal.day.blocks.filter { it.status != com.jinatra.wend.engine.BlockStatus.PLANNED }.forEach { Text(stringResource(R.string.setup_unplaced, it.title), style = MaterialTheme.typography.bodyLarge) }
                PrimaryButton(stringResource(R.string.setup_keep_draft), onAccept, Modifier.fillMaxWidth(), enabled = !state.busy)
                QuietButton(stringResource(R.string.setup_change_times), onChangeTimes, Modifier.fillMaxWidth(), enabled = !state.busy)
            } else {
                OutlinedTextField(form.wake, { onFormChange(form.copy(wake = it)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.wake_label)) }, supportingText = { Text(stringResource(R.string.time_hint)) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.onSurface, focusedLabelColor = MaterialTheme.colorScheme.onSurface, cursorColor = MaterialTheme.colorScheme.onSurface), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), enabled = !state.busy, isError = state.invalidTimes)
                OutlinedTextField(form.bedtime, { onFormChange(form.copy(bedtime = it)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.bed_label)) }, supportingText = { Text(stringResource(R.string.time_hint)) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.onSurface, focusedLabelColor = MaterialTheme.colorScheme.onSurface, cursorColor = MaterialTheme.colorScheme.onSurface), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), enabled = !state.busy, isError = state.invalidTimes)
                CheckRow(stringResource(R.string.bed_next_day), form.nextDay, { onFormChange(form.copy(nextDay = !form.nextDay)) }, !state.busy)
                CheckRow(stringResource(R.string.workday_label), form.workday, { onFormChange(form.copy(workday = !form.workday)) }, !state.busy)
                Hairline()
                Text(stringResource(R.string.style_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.style_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Accountability.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(form.style == option, enabled = !state.busy, role = Role.RadioButton, onClick = { onFormChange(form.copy(style = option)) }), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = form.style == option, onClick = null, enabled = !state.busy, colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.onSurface))
                        Text(
                            stringResource(
                                when (option) {
                                    Accountability.GENTLE -> R.string.style_gentle
                                    Accountability.BALANCED -> R.string.style_balanced
                                    Accountability.DIRECT -> R.string.style_direct
                                },
                            ),
                            Modifier.padding(start = Space.md),
                        )
                    }
                }
                if (state.invalidTimes) Text(stringResource(R.string.setup_time_error), color = MaterialTheme.colorScheme.error)
                if (state.error) Text(stringResource(R.string.setup_error), color = MaterialTheme.colorScheme.error)
                PrimaryButton(stringResource(if (state.busy) R.string.setup_saving else R.string.setup_build), onBuild, Modifier.fillMaxWidth(), enabled = !state.busy)
                QuietButton(stringResource(R.string.setup_defaults), onDefaults, Modifier.fillMaxWidth(), enabled = !state.busy)
            }
            Spacer(Modifier.height(Space.lg))
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onClick: () -> Unit, enabled: Boolean) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() }), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled, colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.onSurface, checkmarkColor = MaterialTheme.colorScheme.surface))
        Text(label, Modifier.padding(start = Space.md))
    }
}

@Preview(name = "Setup light", widthDp = 393, heightDp = 1100)
@Preview(name = "Setup dark", widthDp = 393, heightDp = 1100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SetupPreview() {
    WendTheme { OnboardingScreen(OnboardingState(), {}, {}, {}, {}, {}) }
}
