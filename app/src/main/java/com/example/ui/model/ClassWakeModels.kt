package com.example.ui.model

import androidx.annotation.StringRes
import com.example.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_theme_system),
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark),
}

enum class Weekday(
    val order: Int,
    @StringRes val shortLabelRes: Int,
    @StringRes val fullLabelRes: Int,
) {
    MON(0, R.string.day_mon_short, R.string.day_mon_full),
    TUE(1, R.string.day_tue_short, R.string.day_tue_full),
    WED(2, R.string.day_wed_short, R.string.day_wed_full),
    THU(3, R.string.day_thu_short, R.string.day_thu_full),
    FRI(4, R.string.day_fri_short, R.string.day_fri_full),
    SAT(5, R.string.day_sat_short, R.string.day_sat_full),
    SUN(6, R.string.day_sun_short, R.string.day_sun_full),
}

enum class SessionType(@StringRes val labelRes: Int) {
    LECTURE(R.string.session_type_lecture),
    LAB(R.string.session_type_lab),
    SEMINAR(R.string.session_type_seminar),
}

data class ClassSession(
    val id: String,
    val subject: String,
    val weekday: Weekday,
    val startTime: String,
    val endTime: String,
    val room: String,
    val lecturer: String,
    val type: SessionType,
    val isSample: Boolean = true,
)

data class WakeAlarm(
    val id: String,
    val time: String,
    val label: String,
    val linkedClassSummary: String,
    val repeatDays: List<Weekday>,
    val leadMinutes: Int,
    val isEnabled: Boolean,
    val isSample: Boolean = true,
)

enum class AppRoute(val route: String, @StringRes val labelRes: Int) {
    HOME("home", R.string.nav_home),
    SCHEDULE("schedule", R.string.nav_schedule),
    ALARMS("alarms", R.string.nav_alarms),
    SETTINGS("settings", R.string.nav_settings),
}
