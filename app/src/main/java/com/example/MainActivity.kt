package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.AlarmPermissionHelper
import com.example.data.local.WakeProfileEntity
import com.example.ui.model.ThemeMode
import com.example.ui.navigation.ClassWakeApp
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ClassWakeTheme
import com.example.ui.viewmodel.ClassWakeUiState
import com.example.ui.viewmodel.ClassWakeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ClassWakeApplication).container

        setContent {
            val viewModel: ClassWakeViewModel = viewModel(
                factory = ClassWakeViewModel.provideFactory(
                    repository = container.timetableRepository,
                    alarmScheduler = container.alarmScheduler,
                    checkExactAlarmPermission = { AlarmPermissionHelper.canScheduleExactAlarms(this) },
                    checkNotificationPermission = { AlarmPermissionHelper.hasNotificationPermission(this) },
                ),
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Re-check alarm & notification permissions and sync whenever app resumes.
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshPermissionsAndSync(silent = true)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            ClassWakeTheme(themeMode = uiState.themeMode) {
                ClassWakeApp(
                    uiState = uiState,
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Home Light")
@Composable
private fun HomePreviewLight() {
    ClassWakeTheme(themeMode = ThemeMode.LIGHT) {
        HomeScreen(
            uiState = ClassWakeUiState(wakeProfile = WakeProfileEntity(themeMode = ThemeMode.LIGHT.name)),
            onNavigateToSchedule = {},
            onNavigateToAlarms = {},
            onNavigateToSettings = {},
            onLoadSampleTimetable = {},
        )
    }
}

@Preview(showBackground = true, name = "Home Dark")
@Composable
private fun HomePreviewDark() {
    ClassWakeTheme(themeMode = ThemeMode.DARK) {
        HomeScreen(
            uiState = ClassWakeUiState(wakeProfile = WakeProfileEntity(themeMode = ThemeMode.DARK.name)),
            onNavigateToSchedule = {},
            onNavigateToAlarms = {},
            onNavigateToSettings = {},
            onLoadSampleTimetable = {},
        )
    }
}
