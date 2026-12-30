package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SessionGroup
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PreviewNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.isDarkSurfaceActive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningBgDark
import com.example.ui.theme.WarningBgLight
import com.example.ui.theme.WarningFgDark
import com.example.ui.theme.WarningFgLight
import com.example.ui.viewmodel.ClassWakeUiState

@Composable
fun AlarmsScreen(
    uiState: ClassWakeUiState,
    onLoadSampleTimetable: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val upcomingGroups = uiState.upcomingGroups
    val nextGroup = uiState.nextUpcomingGroup

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("alarms_screen_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.alarms_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.alarms_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                PreviewNoticeBanner(
                    text = stringResource(R.string.alarms_notice_banner),
                )
            }

            if (upcomingGroups.isEmpty()) {
                item {
                    EmptyStateCard(
                        imageRes = R.drawable.img_empty_alarms_1798557362308,
                        imageContentDescription = stringResource(R.string.alarms_empty_img_cd),
                        title = stringResource(R.string.alarms_empty_title),
                        description = stringResource(R.string.alarms_empty_desc),
                        actionLabel = stringResource(R.string.action_load_sample),
                        onActionClick = onLoadSampleTimetable,
                        secondaryActionLabel = stringResource(R.string.home_add_class),
                        onSecondaryActionClick = onNavigateToSchedule,
                        actionTestTag = "alarms_load_sample_button",
                    )
                }
            } else {
                if (nextGroup != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AlarmOn,
                                            contentDescription = stringResource(R.string.cd_alarm_status),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.alarms_next_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = nextGroup.suggestedWakeTime,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "${stringResource(nextGroup.date.weekday.fullLabelRes)} ${nextGroup.date.toShortDisplay()} • ${nextGroup.campusName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                items(upcomingGroups, key = { it.id }) { group ->
                    ComputedWakeCard(group = group)
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ComputedWakeCard(group: SessionGroup) {
    val isDark = isDarkSurfaceActive()
    val firstClass = group.occurrences.firstOrNull()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wake_group_card_${group.id}"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = group.suggestedWakeTime,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (group.hasOverlap) {
                            StatusPill(
                                label = stringResource(R.string.badge_overlap),
                                containerColor = if (isDark) WarningBgDark else WarningBgLight,
                                contentColor = if (isDark) WarningFgDark else WarningFgLight,
                            )
                        }
                    }
                    Text(
                        text = "${stringResource(group.date.weekday.fullLabelRes)} ${group.date.toDisplayString()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.status_coming_soon),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${group.campusName} • ${stringResource(R.string.schedule_group_summary, group.occurrences.size, group.firstStartTime, group.lastEndTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (firstClass != null) {
                Text(
                    text = "Tiết đầu: ${firstClass.subject} (P. ${firstClass.room})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = stringResource(
                        R.string.alarms_lead_breakdown,
                        group.prepMinutes,
                        group.commuteMinutes,
                        group.safetyBufferMinutes,
                        group.totalLeadMinutes,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            if (group.hasOverlap) {
                group.overlaps.forEach { warning ->
                    WarningBanner(
                        text = stringResource(
                            R.string.schedule_overlap_warning,
                            warning.overlapMinutes,
                            warning.firstSubject,
                            warning.secondSubject,
                        ),
                    )
                }
            }
        }
    }
}
