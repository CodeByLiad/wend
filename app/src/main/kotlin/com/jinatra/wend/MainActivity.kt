package com.jinatra.wend

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jinatra.wend.data.ThemeMode
import com.jinatra.wend.designsystem.PrimaryButton
import com.jinatra.wend.designsystem.Space
import com.jinatra.wend.designsystem.WendTheme
import com.jinatra.wend.planner.OnboardingRoute
import com.jinatra.wend.today.PersistentTodayRoute
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val app: AppViewModel = viewModel()
            val state by app.state.collectAsStateWithLifecycle()
            val dark = when (state.settings?.theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            WendTheme(dark) {
                when {
                    state.failed -> Surface {
                        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.lg)) {
                            Text(stringResource(R.string.app_data_error), style = MaterialTheme.typography.headlineMedium)
                            PrimaryButton(stringResource(R.string.app_retry), app::reload)
                        }
                    }

                    state.settings == null -> Surface(Modifier.fillMaxSize()) { Text(stringResource(R.string.app_opening), Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(Space.gutter)) }

                    state.settings?.onboardingComplete == false -> OnboardingRoute(viewModel())

                    else -> PersistentTodayRoute(viewModel())
                }
            }
        }
    }
}
