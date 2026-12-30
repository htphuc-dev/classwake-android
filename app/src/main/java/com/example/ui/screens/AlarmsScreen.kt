package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.alarm.AlarmPermissionHelper
import com.example.alarm.AlarmPlaybackService
import com.example.alarm.AlarmScheduler
import com.example.data.local.AlarmOverrideEntity
import com.example.domain.PlannedAlarm
import com.example.domain.PlannedAlarmStatus
import com.example.domain.SuppressionScope
import com.example.ui.components.AlarmOverrideDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PreviewNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.SuppressAlarmDialog
import com.example.ui.components.WarningBanner
import com.example.ui.components.isDarkSurfaceActive
import com.example.ui.theme.HolidayBgDark
import com.example.ui.theme.HolidayBgLight
import com.example.ui.theme.HolidayFgDark
import com.example.ui.theme.HolidayFgLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WarningBgDark
import com.example.ui.theme.WarningBgLight
import com.example.ui.theme.WarningFgDark
import com.example.ui.theme.WarningFgLight
import com.example.ui.viewmodel.ClassWakeUiState

@Composable
fun AlarmsScreen(
    uiState: ClassWakeUiState,
    onToggleAutoAlarm: (Boolean) -> Unit,
    onRefreshPermissions: () -> Unit,
    onSaveOverride: (AlarmOverrideEntity) -> Unit,
    onResetOverride: (String) -> Unit,
    onSuppressAlarm: (PlannedAlarm, SuppressionScope) -> Unit,
    onUnsuppressAlarm: (String) -> Unit,
    onLoadSampleTimetable: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var editingAlarm by remember { mutableStateOf<PlannedAlarm?>(null) }
    var suppressingAlarm by remember { mutableStateOf<PlannedAlarm?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onRefreshPermissions()
    }

    val nextAlarm = uiState.nextPlannedAlarm
    val activeAlarms = uiState.plannedAlarms.filter { !it.isSuppressed }
    val suppressedAlarms = uiState.plannedAlarms.filter { it.isSuppressed }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    TextButton(
                        onClick = {
                            val sample = nextAlarm
                            val testIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                                action = AlarmPlaybackService.ACTION_START_RINGING
                                putExtra(AlarmScheduler.EXTRA_ALARM_KEY, "test_preview")
                                putExtra(AlarmScheduler.EXTRA_REQUEST_CODE, 9999)
                                putExtra(
                                    AlarmScheduler.EXTRA_TITLE,
                                    sample?.group?.occurrences?.firstOrNull()?.subject ?: "Thử chuông ClassWake",
                                )
                                putExtra(
                                    AlarmScheduler.EXTRA_SUBTITLE,
                                    sample?.let { "${it.group.campusName} • ${it.group.firstStartTime}–${it.group.lastEndTime}" }
                                        ?: "Kiểm tra âm thanh, rung, toán & dừng 5 giây",
                                )
                                putExtra(AlarmScheduler.EXTRA_SOURCE_FINGERPRINT, "test")
                                putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
                                putExtra(AlarmScheduler.EXTRA_CAMPUS_NAME, sample?.group?.campusName ?: "Thử nghiệm")
                                putExtra(AlarmScheduler.EXTRA_WAKE_TIME, sample?.wakeTime ?: "06:30")
                            }
                            ContextCompat.startForegroundService(context, testIntent)
                        },
                        modifier = Modifier.testTag("alarms_test_ring_button"),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.alarms_test_ring))
                    }
                }
            }

            // Master Auto-Alarm Toggle Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.alarms_auto_toggle_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (uiState.wakeProfile.autoAlarmEnabled) {
                                    stringResource(R.string.alarms_auto_toggle_desc_on, uiState.scheduledRegularCount)
                                } else {
                                    stringResource(R.string.alarms_auto_toggle_desc_off)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.wakeProfile.autoAlarmEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onToggleAutoAlarm(enabled)
                            },
                            modifier = Modifier.testTag("alarms_auto_switch"),
                        )
                    }
                }
            }

            // Missing Exact Alarm Permission Banner
            if (!uiState.hasExactAlarmPermission) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isDarkSurfaceActive()) WarningBgDark else WarningBgLight,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.alarms_perm_exact_missing),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkSurfaceActive()) WarningFgDark else WarningFgLight,
                            )
                            FilledTonalButton(
                                onClick = {
                                    context.startActivity(AlarmPermissionHelper.buildExactAlarmSettingsIntent(context))
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("alarms_grant_exact_perm"),
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_grant_permission))
                            }
                        }
                    }
                }
            }

            // Missing Notification Permission Banner
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.alarms_perm_notif_missing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                            ) {
                                Text(stringResource(R.string.action_grant_permission))
                            }
                        }
                    }
                }
            }

            if (uiState.skippedPastCount > 0) {
                item {
                    PreviewNoticeBanner(
                        text = stringResource(R.string.alarms_skipped_past_banner, uiState.skippedPastCount),
                    )
                }
            }

            if (uiState.plannedAlarms.isEmpty()) {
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
                nextAlarm?.let { next ->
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
                                            imageVector = if (next.isActiveToSchedule) Icons.Outlined.AlarmOn else Icons.Outlined.AlarmOff,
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
                                        text = next.wakeTime,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "${stringResource(next.wakeDate.weekday.fullLabelRes)} ${next.wakeDate.toShortDisplay()} • ${next.group.campusName}",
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

                items(activeAlarms, key = { it.alarmKey }) { planned ->
                    PlannedAlarmCard(
                        planned = planned,
                        onEdit = { editingAlarm = planned },
                        onSuppress = { suppressingAlarm = planned },
                        onUnsuppress = { planned.suppressionKey?.let(onUnsuppressAlarm) },
                    )
                }

                if (suppressedAlarms.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.alarms_suppressed_section, suppressedAlarms.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(suppressedAlarms, key = { "sup_${it.alarmKey}" }) { planned ->
                        PlannedAlarmCard(
                            planned = planned,
                            onEdit = { editingAlarm = planned },
                            onSuppress = { suppressingAlarm = planned },
                            onUnsuppress = { planned.suppressionKey?.let(onUnsuppressAlarm) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    editingAlarm?.let { target ->
        val existingOverride = uiState.alarmOverrides.firstOrNull { it.alarmKey == target.alarmKey }
        AlarmOverrideDialog(
            planned = target,
            existing = existingOverride,
            onDismiss = { editingAlarm = null },
            onSave = { override ->
                onSaveOverride(override)
                editingAlarm = null
            },
            onReset = {
                onResetOverride(target.alarmKey)
                editingAlarm = null
            },
        )
    }

    suppressingAlarm?.let { target ->
        SuppressAlarmDialog(
            planned = target,
            onDismiss = { suppressingAlarm = null },
            onSelectScope = { scope ->
                onSuppressAlarm(target, scope)
                suppressingAlarm = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannedAlarmCard(
    planned: PlannedAlarm,
    onEdit: () -> Unit,
    onSuppress: () -> Unit,
    onUnsuppress: () -> Unit,
) {
    val isDark = isDarkSurfaceActive()
    val firstClass = planned.group.occurrences.firstOrNull()
    val (statusLabelRes, statusBg, statusFg) = when (planned.status) {
        PlannedAlarmStatus.SCHEDULED -> Triple(
            R.string.alarm_status_scheduled,
            if (isDark) HolidayBgDark else HolidayBgLight,
            if (isDark) HolidayFgDark else HolidayFgLight,
        )
        PlannedAlarmStatus.MISSING_PERMISSION -> Triple(
            R.string.alarm_status_missing_perm,
            if (isDark) WarningBgDark else WarningBgLight,
            if (isDark) WarningFgDark else WarningFgLight,
        )
        PlannedAlarmStatus.SKIPPED_PAST -> Triple(
            R.string.alarm_status_past,
            if (isDark) WarningBgDark else WarningBgLight,
            if (isDark) WarningFgDark else WarningFgLight,
        )
        PlannedAlarmStatus.SUPPRESSED_DATE -> Triple(
            R.string.alarm_status_suppressed_date,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PlannedAlarmStatus.SUPPRESSED_SEMESTER -> Triple(
            R.string.alarm_status_suppressed_semester,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PlannedAlarmStatus.DISABLED_GLOBAL -> Triple(
            R.string.alarm_status_disabled,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }

    val alpha = if (planned.isSuppressed || planned.status == PlannedAlarmStatus.SKIPPED_PAST) 0.72f else 1f

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (planned.isActiveToSchedule) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planned_alarm_card_${planned.alarmKey}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = planned.wakeTime,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                        )
                        if (planned.dayOffsetFromClass < 0) {
                            StatusPill(
                                label = stringResource(R.string.badge_prev_day),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        if (planned.hasManualWakeTime || planned.hasCustomLeadTime) {
                            StatusPill(
                                label = stringResource(R.string.badge_manual_time),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "Reo: ${stringResource(planned.wakeDate.weekday.shortLabelRes)} ${planned.wakeDate.toDisplayString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
                    )
                }
                StatusPill(
                    label = stringResource(statusLabelRes),
                    containerColor = statusBg,
                    contentColor = statusFg,
                )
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
                    text = "${planned.group.campusName} • ${stringResource(R.string.schedule_group_summary, planned.group.occurrences.size, planned.group.firstStartTime, planned.group.lastEndTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (firstClass != null) {
                Text(
                    text = "Tiết đầu (${planned.group.date.toShortDisplay()}): ${firstClass.subject} (P. ${firstClass.room})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = stringResource(
                            R.string.alarms_lead_breakdown,
                            planned.effectivePrepMinutes,
                            planned.effectiveCommuteMinutes,
                            planned.effectiveBufferMinutes,
                            planned.totalLeadMinutes,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                if (planned.group.hasOverlap) {
                    StatusPill(
                        label = stringResource(R.string.badge_overlap),
                        containerColor = if (isDark) WarningBgDark else WarningBgLight,
                        contentColor = if (isDark) WarningFgDark else WarningFgLight,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .weight(1f),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.alarms_action_edit_time), maxLines = 1)
                }
                if (planned.isSuppressed) {
                    FilledTonalButton(
                        onClick = onUnsuppress,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f),
                    ) {
                        Icon(Icons.Outlined.AlarmOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.alarms_action_unmute), maxLines = 1)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onSuppress,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f),
                    ) {
                        Icon(Icons.Outlined.AlarmOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.alarms_action_mute), maxLines = 1)
                    }
                }
            }
        }
    }
}
