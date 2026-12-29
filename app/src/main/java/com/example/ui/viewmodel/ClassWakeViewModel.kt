package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.ui.data.SamplePreviewData
import com.example.ui.model.ClassSession
import com.example.ui.model.ThemeMode
import com.example.ui.model.WakeAlarm
import com.example.ui.model.Weekday
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ClassWakeUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isPreviewDataEnabled: Boolean = true,
    val selectedWeekday: Weekday = Weekday.MON,
    val prepMinutes: Int = 45,
    val commuteMinutes: Int = 20,
    val sampleSessions: List<ClassSession> = SamplePreviewData.sessions,
    val sampleAlarms: List<WakeAlarm> = SamplePreviewData.alarms,
) {
    val activeSessions: List<ClassSession>
        get() = if (isPreviewDataEnabled) sampleSessions else emptyList()

    val activeAlarms: List<WakeAlarm>
        get() = if (isPreviewDataEnabled) sampleAlarms else emptyList()

    val nextClass: ClassSession?
        get() = activeSessions.firstOrNull { it.weekday == Weekday.MON }
            ?: activeSessions.firstOrNull()

    val nextAlarm: WakeAlarm?
        get() = activeAlarms.firstOrNull { it.isEnabled }

    val enabledAlarmCount: Int
        get() = activeAlarms.count { it.isEnabled }

    val sessionsForSelectedDay: List<ClassSession>
        get() = activeSessions.filter { it.weekday == selectedWeekday }
}

class ClassWakeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ClassWakeUiState())
    val uiState: StateFlow<ClassWakeUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setPreviewDataEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isPreviewDataEnabled = enabled) }
    }

    fun selectWeekday(day: Weekday) {
        _uiState.update { it.copy(selectedWeekday = day) }
    }

    fun toggleAlarmPreview(alarmId: String, enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                sampleAlarms = state.sampleAlarms.map { alarm ->
                    if (alarm.id == alarmId) alarm.copy(isEnabled = enabled) else alarm
                },
            )
        }
    }

    fun adjustPrepMinutes(delta: Int) {
        _uiState.update { state ->
            val updated = (state.prepMinutes + delta).coerceIn(15, 120)
            state.copy(prepMinutes = updated)
        }
    }

    fun adjustCommuteMinutes(delta: Int) {
        _uiState.update { state ->
            val updated = (state.commuteMinutes + delta).coerceIn(5, 90)
            state.copy(commuteMinutes = updated)
        }
    }
}
