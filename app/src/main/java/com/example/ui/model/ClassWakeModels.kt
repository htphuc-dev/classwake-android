package com.example.ui.model

import androidx.annotation.StringRes
import com.example.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.settings_theme_system),
    LIGHT(R.string.settings_theme_light),
    DARK(R.string.settings_theme_dark),
    ;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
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
    ;

    companion object {
        fun fromOrder(order: Int): Weekday = entries.getOrElse(order.coerceIn(0, 6)) { MON }
    }
}

enum class SessionType(@StringRes val labelRes: Int) {
    LECTURE(R.string.session_type_lecture),
    LAB(R.string.session_type_lab),
    SEMINAR(R.string.session_type_seminar),
    ;

    companion object {
        fun fromName(name: String?): SessionType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: LECTURE
    }
}

enum class WeekRule(@StringRes val labelRes: Int, @StringRes val shortLabelRes: Int) {
    WEEKLY(R.string.week_rule_weekly, R.string.week_rule_weekly_short),
    ODD(R.string.week_rule_odd, R.string.week_rule_odd_short),
    EVEN(R.string.week_rule_even, R.string.week_rule_even_short),
    ;

    companion object {
        fun fromName(name: String?): WeekRule =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: WEEKLY
    }
}

enum class WeekParity(@StringRes val labelRes: Int) {
    ODD(R.string.week_parity_odd),
    EVEN(R.string.week_parity_even),
}

enum class OccurrenceSource {
    REGULAR,
    MAKEUP,
}

enum class ScheduleTab(@StringRes val labelRes: Int) {
    DAY(R.string.schedule_tab_day),
    CLASSES(R.string.schedule_tab_classes),
    EVENTS(R.string.schedule_tab_events),
}

enum class AppRoute(val route: String, @StringRes val labelRes: Int) {
    HOME("home", R.string.nav_home),
    SCHEDULE("schedule", R.string.nav_schedule),
    ALARMS("alarms", R.string.nav_alarms),
    SETTINGS("settings", R.string.nav_settings),
}
