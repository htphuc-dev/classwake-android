package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.util.SimpleDate
import com.example.domain.NextWeekOverview
import com.example.ui.components.HolidayBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.isDarkSurfaceActive
import com.example.ui.theme.HolidayBgDark
import com.example.ui.theme.HolidayBgLight
import com.example.ui.theme.HolidayFgDark
import com.example.ui.theme.HolidayFgLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MakeupBgDark
import com.example.ui.theme.MakeupBgLight
import com.example.ui.theme.MakeupFgDark
import com.example.ui.theme.MakeupFgLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextWeekOverviewScreen(
    overview: NextWeekOverview,
    onBack: () -> Unit,
    onOpenDaySchedule: (SimpleDate) -> Unit,
    onEditClasses: () -> Unit,
    onEditEvents: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceActive()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.next_week_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("next_week_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("next_week_overview_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.schedule_import_ocr))
                    }
                }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = overview.weekInfo?.let {
                                        stringResource(
                                            R.string.week_label_format,
                                            it.weekNumber,
                                            stringResource(it.parity.labelRes),
                                        )
                                    } ?: stringResource(R.string.next_week_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = "${overview.weekStart.toDisplayString()} – ${overview.weekEnd.toDisplayString()}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Text(
                                text = stringResource(
                                    R.string.next_week_summary_stats,
                                    overview.totalOccurrences,
                                    overview.totalSessionGroups,
                                    overview.activeDaysCount,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (overview.overlapCount > 0) {
                    item {
                        WarningBanner(text = stringResource(R.string.next_week_overlap_banner, overview.overlapCount))
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onEditClasses,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_week_edit_classes_button"),
                        ) {
                            Icon(Icons.Outlined.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.next_week_edit_classes), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onEditEvents,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("next_week_edit_events_button"),
                        ) {
                            Icon(Icons.Outlined.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.next_week_edit_events), maxLines = 1)
                        }
                    }
                }

                if (overview.holidaysInWeek.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.next_week_holidays_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(overview.holidaysInWeek, key = { "nw_hol_${it.id}" }) { holiday ->
                        HolidayBanner(text = "${holiday.title} (${holiday.startDateIso} – ${holiday.endDateIso})")
                    }
                }

                if (overview.confirmedMakeups.isNotEmpty() || overview.pendingMakeups.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.next_week_makeups_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(overview.confirmedMakeups + overview.pendingMakeups, key = { "nw_mk_${it.id}" }) { mk ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventRepeat,
                                    contentDescription = null,
                                    tint = if (isDark) MakeupFgDark else MakeupFgLight,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mk.subject, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${mk.dateIso} • ${mk.startTime}–${mk.endTime} • P.${mk.room}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusPill(
                                    label = stringResource(
                                        if (mk.isConfirmed) R.string.badge_makeup_confirmed
                                        else R.string.badge_makeup_pending,
                                    ),
                                    containerColor = if (mk.isConfirmed) {
                                        if (isDark) MakeupBgDark else MakeupBgLight
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    contentColor = if (mk.isConfirmed) {
                                        if (isDark) MakeupFgDark else MakeupFgLight
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.next_week_days_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                items(overview.days, key = { it.date.toIsoString() }) { day ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDaySchedule(day.date) }
                            .testTag("next_week_day_${day.date.weekdayOrder}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${stringResource(day.date.weekday.fullLabelRes)} (${day.date.toShortDisplay()})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                when {
                                    day.holiday != null -> StatusPill(
                                        label = stringResource(R.string.badge_holiday),
                                        containerColor = if (isDark) HolidayBgDark else HolidayBgLight,
                                        contentColor = if (isDark) HolidayFgDark else HolidayFgLight,
                                    )
                                    day.occurrences.isNotEmpty() -> Text(
                                        text = "${day.groups.size} ca • ${day.occurrences.size} tiết",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (day.groups.isEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (day.holiday != null) {
                                        Icon(
                                            imageVector = Icons.Outlined.BeachAccess,
                                            contentDescription = null,
                                            tint = if (isDark) HolidayFgDark else HolidayFgLight,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = day.holiday?.title ?: stringResource(R.string.next_week_free_day),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                day.groups.forEach { grp ->
                                    Text(
                                        text = "${grp.firstStartTime}–${grp.lastEndTime} • ${grp.campusName}: ${grp.occurrences.joinToString(", ") { it.subject }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
