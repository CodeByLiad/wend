package com.jinatra.wend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinatra.wend.data.SettingsRepository
import com.jinatra.wend.data.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppState(val settings: UserSettings? = null, val failed: Boolean = false)

@HiltViewModel
class AppViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AppState())
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    init {
        reload()
    }
    fun reload() {
        job?.cancel()
        mutableState.value = AppState()
        job = viewModelScope.launch {
            try {
                settings.observe().collect { mutableState.value = AppState(it) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = AppState(failed = true)
            }
        }
    }
}
