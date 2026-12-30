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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CampusEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.util.SimpleDate
import com.example.domain.ReminderFireDecision
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import com.example.domain.TimetableEngine
import com.example.ui.components.CampusEditorDialog
import com.example.ui.components.ComingSoonPill
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ReminderPreviewDialog
import com.example.ui.components.ReminderTimeDialog
import com.example.ui.components.SemesterConfigDialog
import com.example.ui.components.SubjectChecklistDialog
import com.example.ui.components.WarningBanner
import com.example.ui.model.ThemeMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.ClassWakeUiState

@Composable
fun SettingsScreen(
    uiState: ClassWakeUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleAutoAlarm: (Boolean) -> Unit,
    onToggleMathChallenge: (Boolean) -> Unit,
    onToggleEveningReminder: (Boolean) -> Unit,
    onChangeEveningTime: (String) -> Unit,
    onToggleWeeklyReminder: (Boolean) -> Unit,
    onChangeWeeklyTime: (String) -> Unit,
    onSaveChecklist: (subjectName: String, itemsNewline: String) -> Unit,
    onDeleteChecklist: (String) -> Unit,
    onBuildEveningPreview: () -> ReminderFireDecision,
    onOpenNextWeekOverview: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onSaveSemester: (SemesterConfigEntity) -> Unit,
    onSaveCampus: (CampusEntity) -> Unit,
    onDeleteCampus: (CampusEntity) -> Unit,
    onAdjustPrepMinutes: (Int) -> Unit,
    onAdjustDefaultCommuteMinutes: (Int) -> Unit,
    onAdjustSafetyBufferMinutes: (Int) -> Unit,
    onLoadSampleTimetable: () -> Unit,
    onClearAllTimetable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSemesterDialog by remember { mutableStateOf(false) }
    var showCampusDialog by remember { mutableStateOf(false) }
    var editingCampus by remember { mutableStateOf<CampusEntity?>(null) }
    var deletingCampus by remember { mutableStateOf<CampusEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showEveningTimeDialog by remember { mutableStateOf(false) }
    var showWeeklyTimeDialog by remember { mutableStateOf(false) }
    var showChecklistDialog by remember { mutableStateOf(false) }
    var previewDecision by remember { mutableStateOf<ReminderFireDecision?>(null) }

    val availableSubjects = remember(uiState.classes, uiState.makeupClasses, uiState.subjectChecklists) {
        (uiState.classes.map { it.subject } +
            uiState.makeupClasses.map { it.subject } +
            uiState.subjectChecklists.map { it.subjectDisplayName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { ReminderPlanEngine.normalizeSubjectKey(it) }
            .sorted()
    }
    val hasReminderCollision = remember(uiState.reminderConfig) {
        ReminderPlanEngine.isSameTimeCollision(uiState.reminderConfig)
    }

    val startDisplay = SimpleDate.parseIso(uiState.semesterConfig.startDateIso)?.toDisplayString()
        ?: uiState.semesterConfig.startDateIso
    val endDisplay = SimpleDate.parseIso(uiState.semesterConfig.endDateIso)?.toDisplayString()
        ?: uiState.semesterConfig.endDateIso
    val anchorDate = SimpleDate.parseIso(uiState.semesterConfig.weekAnchorDateIso)
    val anchorWeekInfo = anchorDate?.let { TimetableEngine.computeWeekInfo(it, uiState.semesterConfig) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item { AdditionalSettings() }
            item {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { index, mode ->
                                val icon = when (mode) {
                                    ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                                    ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                    ThemeMode.DARK -> Icons.Outlined.DarkMode
                                }
                                SegmentedButton(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = ThemeMode.entries.size,
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = stringResource(R.string.cd_theme_option),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("theme_option_${mode.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_alarm)) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_auto_alarm_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.settings_auto_alarm_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.wakeProfile.autoAlarmEnabled,
                                onCheckedChange = onToggleAutoAlarm,
                                modifier = Modifier.testTag("settings_auto_alarm_switch"),
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_math_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.settings_math_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.wakeProfile.mathChallengeEnabled,
                                onCheckedChange = onToggleMathChallenge,
                                modifier = Modifier.testTag("settings_math_switch"),
                            )
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_reminders)) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        if (!uiState.hasNotificationPermission) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WarningBanner(
                                    text = stringResource(R.string.reminder_perm_denied),
                                    modifier = Modifier.testTag("reminder_perm_denied_banner"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = onRequestNotificationPermission,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reminder_grant_perm_button"),
                                    ) {
                                        Text(stringResource(R.string.action_grant_permission))
                                    }
                                    OutlinedButton(
                                        onClick = onOpenNotificationSettings,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reminder_open_notif_settings_button"),
                                    ) {
                                        Text(stringResource(R.string.reminder_perm_open_settings))
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }

                        // Evening reminder
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.reminder_evening_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.reminder_evening_desc,
                                            uiState.reminderConfig.eveningTime,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.reminderConfig.eveningEnabled,
                                    onCheckedChange = onToggleEveningReminder,
                                    modifier = Modifier.testTag("settings_evening_reminder_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { showEveningTimeDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_evening_time_button"),
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${stringResource(R.string.reminder_change_time)} (${uiState.reminderConfig.eveningTime})",
                                        maxLines = 1,
                                    )
                                }
                                TextButton(
                                    onClick = { previewDecision = onBuildEveningPreview() },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_evening_preview_button"),
                                ) {
                                    Icon(Icons.Outlined.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.reminder_preview_evening), maxLines = 1)
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // Sunday weekly-check reminder
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.reminder_weekly_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.reminder_weekly_desc,
                                            uiState.reminderConfig.weeklyTime,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.reminderConfig.weeklyEnabled,
                                    onCheckedChange = onToggleWeeklyReminder,
                                    modifier = Modifier.testTag("settings_weekly_reminder_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { showWeeklyTimeDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_weekly_time_button"),
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${stringResource(R.string.reminder_change_time)} (${uiState.reminderConfig.weeklyTime})",
                                        maxLines = 1,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onOpenNextWeekOverview,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_open_next_week_button"),
                                ) {
                                    Text(stringResource(R.string.reminder_open_next_week), maxLines = 1)
                                }
                            }
                        }

                        if (hasReminderCollision) {
                            WarningBanner(
                                text = stringResource(R.string.reminder_collision_note),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("reminder_collision_banner"),
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // Subject packing checklists
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Backpack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.reminder_checklist_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = if (uiState.subjectChecklists.isEmpty()) {
                                            stringResource(R.string.reminder_checklist_empty)
                                        } else {
                                            stringResource(R.string.reminder_checklist_desc)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = { showChecklistDialog = true },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp).testTag("settings_manage_checklist_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.reminder_checklist_manage, uiState.subjectChecklists.size),
                                    maxLines = 1,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // Next scheduled reminder status & battery saver note
                        val nextRun = uiState.plannedReminders.firstOrNull()
                        val nextSummary = if (nextRun != null) {
                            val kindLabel = when (nextRun.kind) {
                                ReminderKind.EVENING -> "Nhắc tối"
                                ReminderKind.WEEKLY -> "Nhắc tuần mới"
                                ReminderKind.MERGED -> "Gộp tuần mới & ngày mai"
                            }
                            val hh = (nextRun.triggerMinutesOfDay / 60).toString().padStart(2, '0')
                            val mm = (nextRun.triggerMinutesOfDay % 60).toString().padStart(2, '0')
                            stringResource(
                                R.string.reminder_next_scheduled,
                                "$kindLabel • ${nextRun.triggerDate.toDisplayString()} lúc $hh:$mm",
                            )
                        } else {
                            stringResource(R.string.reminder_none_scheduled)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = nextSummary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.reminder_battery_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_semester)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = uiState.semesterConfig.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_semester_range, startDisplay, endDisplay),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (anchorDate != null && anchorWeekInfo != null) {
                                Text(
                                    text = stringResource(
                                        R.string.settings_semester_anchor,
                                        anchorDate.toDisplayString(),
                                        anchorWeekInfo.weekNumber,
                                        stringResource(anchorWeekInfo.parity.labelRes),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        TextButton(onClick = { showSemesterDialog = true }) {
                            Text(stringResource(R.string.settings_edit_semester))
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_campus)) {
                    Column {
                        if (uiState.campuses.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_no_campus),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        } else {
                            uiState.campuses.forEachIndexed { index, campus ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = campus.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (campus.address.isNotBlank()) {
                                            Text(
                                                text = campus.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.settings_campus_commute, campus.commuteMinutes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingCampus = campus
                                            showCampusDialog = true
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_item))
                                    }
                                    IconButton(onClick = { deletingCampus = campus }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_item),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    editingCampus = null
                                    showCampusDialog = true
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_add_campus))
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_routine)) {
                    Column {
                        RoutineStepperRow(
                            icon = Icons.Outlined.Schedule,
                            title = stringResource(R.string.settings_prep_time_title),
                            description = stringResource(R.string.settings_prep_time_desc),
                            minutes = uiState.wakeProfile.prepMinutes,
                            onDecrease = { onAdjustPrepMinutes(-5) },
                            onIncrease = { onAdjustPrepMinutes(5) },
                            decreaseTag = "prep_decrease_button",
                            increaseTag = "prep_increase_button",
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        RoutineStepperRow(
                            icon = Icons.Outlined.DirectionsRun,
                            title = stringResource(R.string.settings_commute_time_title),
                            description = stringResource(R.string.settings_commute_time_desc),
                            minutes = uiState.wakeProfile.defaultCommuteMinutes,
                            onDecrease = { onAdjustDefaultCommuteMinutes(-5) },
                            onIncrease = { onAdjustDefaultCommuteMinutes(5) },
                            decreaseTag = "commute_decrease_button",
                            increaseTag = "commute_increase_button",
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        RoutineStepperRow(
                            icon = Icons.Outlined.Timer,
                            title = stringResource(R.string.settings_buffer_time_title),
                            description = stringResource(R.string.settings_buffer_time_desc),
                            minutes = uiState.wakeProfile.safetyBufferMinutes,
                            onDecrease = { onAdjustSafetyBufferMinutes(-5) },
                            onIncrease = { onAdjustSafetyBufferMinutes(5) },
                            decreaseTag = "buffer_decrease_button",
                            increaseTag = "buffer_increase_button",
                        )
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_data)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.settings_data_stats,
                                uiState.classes.size,
                                uiState.campuses.size,
                                uiState.holidays.size,
                                uiState.makeupClasses.size,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_data_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = onLoadSampleTimetable,
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .weight(1f)
                                    .testTag("settings_load_sample_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_load_sample), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showClearAllDialog = true },
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_clear_all_button"),
                            ) {
                                Text(stringResource(R.string.action_clear_all), maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_roadmap)) {
                    Column {
                        RoadmapInfoRow(
                            icon = Icons.Outlined.DocumentScanner,
                            title = stringResource(R.string.settings_roadmap_ocr_title),
                            description = stringResource(R.string.settings_roadmap_ocr_desc),
                            showComingSoonPill = false,
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        RoadmapInfoRow(
                            icon = Icons.Outlined.EventAvailable,
                            title = stringResource(R.string.settings_roadmap_holiday_title),
                            description = stringResource(R.string.settings_roadmap_holiday_desc),
                        )
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_about)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = stringResource(R.string.cd_brand_logo),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_about_version),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.settings_about_package),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.settings_about_offline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    if (showSemesterDialog) {
        SemesterConfigDialog(
            current = uiState.semesterConfig,
            onDismiss = { showSemesterDialog = false },
            onSave = { config ->
                onSaveSemester(config)
                showSemesterDialog = false
            },
        )
    }

    if (showCampusDialog) {
        CampusEditorDialog(
            existing = editingCampus,
            onDismiss = { showCampusDialog = false },
            onSave = { campus ->
                onSaveCampus(campus)
                showCampusDialog = false
            },
        )
    }

    deletingCampus?.let { campus ->
        ConfirmDeleteDialog(
            itemLabel = campus.name,
            onDismiss = { deletingCampus = null },
            onConfirm = {
                onDeleteCampus(campus)
                deletingCampus = null
            },
        )
    }

    if (showClearAllDialog) {
        ConfirmDeleteDialog(
            itemLabel = stringResource(R.string.action_clear_all),
            onDismiss = { showClearAllDialog = false },
            onConfirm = {
                onClearAllTimetable()
                showClearAllDialog = false
            },
        )
    }

    if (showEveningTimeDialog) {
        ReminderTimeDialog(
            titleRes = R.string.reminder_time_dialog_evening,
            currentTime = uiState.reminderConfig.eveningTime,
            onDismiss = { showEveningTimeDialog = false },
            onSave = { time ->
                onChangeEveningTime(time)
                showEveningTimeDialog = false
            },
        )
    }

    if (showWeeklyTimeDialog) {
        ReminderTimeDialog(
            titleRes = R.string.reminder_time_dialog_weekly,
            currentTime = uiState.reminderConfig.weeklyTime,
            onDismiss = { showWeeklyTimeDialog = false },
            onSave = { time ->
                onChangeWeeklyTime(time)
                showWeeklyTimeDialog = false
            },
        )
    }

    if (showChecklistDialog) {
        SubjectChecklistDialog(
            availableSubjects = availableSubjects,
            existingChecklists = uiState.subjectChecklists,
            onDismiss = { showChecklistDialog = false },
            onSave = { subj, items ->
                onSaveChecklist(subj, items)
            },
            onDelete = onDeleteChecklist,
        )
    }

    previewDecision?.let { decision ->
        ReminderPreviewDialog(
            title = if (decision.shouldSend) decision.title else stringResource(R.string.reminder_preview_title),
            body = if (decision.shouldSend) {
                decision.body
            } else {
                decision.skipReason ?: "Ngày mai không có buổi học để gửi nhắc tối."
            },
            onDismiss = { previewDecision = null },
        )
    }
}

@Composable
internal fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun RoutineStepperRow(
    icon: ImageVector,
    title: String,
    description: String,
    minutes: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseTag: String,
    increaseTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            FilledTonalIconButton(
                onClick = onDecrease,
                modifier = Modifier.testTag(decreaseTag),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = stringResource(R.string.cd_decrease_time),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_minutes_format, minutes),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = onIncrease,
                modifier = Modifier.testTag(increaseTag),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_increase_time),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun RoadmapInfoRow(
    icon: ImageVector,
    title: String,
    description: String,
    showComingSoonPill: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showComingSoonPill) {
            ComingSoonPill()
        }
    }
}
