package com.example

import com.example.ui.model.ThemeMode
import com.example.ui.model.Weekday
import com.example.ui.viewmodel.ClassWakeViewModel
import org.junit.Assert.*
import org.junit.Test

class ClassWakeViewModelTest {
    @Test fun previewCanBeHidden() {
        val vm = ClassWakeViewModel()
        vm.setPreviewDataEnabled(false)
        assertTrue(vm.uiState.value.activeSessions.isEmpty())
        assertTrue(vm.uiState.value.activeAlarms.isEmpty())
        assertNull(vm.uiState.value.nextAlarm)
    }

    @Test fun selectionAndThemeAreUpdated() {
        val vm = ClassWakeViewModel()
        vm.selectWeekday(Weekday.TUE)
        vm.setThemeMode(ThemeMode.DARK)
        assertEquals(Weekday.TUE, vm.uiState.value.selectedWeekday)
        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
        assertTrue(vm.uiState.value.sessionsForSelectedDay.all { it.weekday == Weekday.TUE })
    }

    @Test fun personalTimeStaysWithinBounds() {
        val vm = ClassWakeViewModel()
        vm.adjustPrepMinutes(1000)
        vm.adjustCommuteMinutes(-1000)
        assertEquals(120, vm.uiState.value.prepMinutes)
        assertEquals(5, vm.uiState.value.commuteMinutes)
    }

    @Test fun previewAlarmCanBeToggled() {
        val vm = ClassWakeViewModel()
        val alarm = vm.uiState.value.sampleAlarms.first()
        vm.toggleAlarmPreview(alarm.id, false)
        assertFalse(vm.uiState.value.sampleAlarms.first { it.id == alarm.id }.isEnabled)
    }
}