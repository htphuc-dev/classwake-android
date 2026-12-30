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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.util.SimpleDate
import com.example.domain.DayScheduleResult
import com.example.ui.components.ClassEditorDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HolidayBanner
import com.example.ui.components.HolidayEditorDialog
import com.example.ui.components.MakeupEditorDialog
import com.example.ui.components.PreviewNoticeBanner
import com.example.ui.components.SessionGroupCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WarningBanner
import com.example.ui.components.isDarkSurfaceActive
import com.example.ui.model.OccurrenceSource
import com.example.ui.model.ScheduleTab
import com.example.ui.model.WeekRule
import com.example.ui.model.Weekday
import com.example.ui.theme.HolidayBgDark
import com.example.ui.theme.HolidayBgLight
import com.example.ui.theme.HolidayFgDark
import com.example.ui.theme.HolidayFgLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MakeupBgDark
import com.example.ui.theme.MakeupBgLight
import com.example.ui.theme.MakeupFgDark
import com.example.ui.theme.MakeupFgLight
import com.example.ui.theme.WarningBgDark
import com.example.ui.theme.WarningBgLight
import com.example.ui.theme.WarningFgDark
import com.example.ui.theme.WarningFgLight
import com.example.ui.viewmodel.ClassWakeUiState

private sealed interface PendingDeleteTarget {
    val label: String
    data class RegularClass(val entity: TimetableClassEntity) : PendingDeleteTarget {
        override val label: String get() = entity.subject
    }
    data class Holiday(val entity: HolidayEntity) : PendingDeleteTarget {
        override val label: String get() = entity.title
    }
    data class Makeup(val entity: MakeupClassEntity) : PendingDeleteTarget {
        override val label: String get() = entity.subject
    }
}

@Composable
fun ScheduleScreen(
    uiState: ClassWakeUiState,
    onSelectDate: (SimpleDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectTab: (ScheduleTab) -> Unit,
    onSaveClass: (TimetableClassEntity) -> Unit,
    onDeleteClass: (TimetableClassEntity) -> Unit,
    onSaveHoliday: (HolidayEntity) -> Unit,
    onDeleteHoliday: (HolidayEntity) -> Unit,
    onSaveMakeup: (MakeupClassEntity) -> Unit,
    onSetMakeupConfirmed: (MakeupClassEntity, Boolean) -> Unit,
    onDeleteMakeup: (MakeupClassEntity) -> Unit,
    onLoadSampleTimetable: () -> Unit,
    onOpenOcrImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClassDialog by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<TimetableClassEntity?>(null) }

    var showHolidayDialog by remember { mutableStateOf(false) }
    var editingHoliday by remember { mutableStateOf<HolidayEntity?>(null) }

    var showMakeupDialog by remember { mutableStateOf(false) }
    var editingMakeup by remember { mutableStateOf<MakeupClassEntity?>(null) }

    var pendingDelete by remember { mutableStateOf<PendingDeleteTarget?>(null) }

    val campusMap = remember(uiState.campuses) { uiState.campuses.associateBy { it.id } }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("schedule_screen_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.schedule_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.schedule_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onJumpToToday) {
                                Text(stringResource(R.string.action_today))
                            }
                        }
                        FilledTonalButton(
                            onClick = onOpenOcrImport,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("schedule_open_ocr_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.schedule_import_ocr), maxLines = 1)
                        }
                    }
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ScheduleTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = uiState.scheduleTab == tab,
                                onClick = { onSelectTab(tab) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ScheduleTab.entries.size,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("schedule_tab_${tab.name.lowercase()}"),
                            ) {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                when (uiState.scheduleTab) {
                    ScheduleTab.DAY -> {
                        item {
                            WeekHeaderBar(
                                uiState = uiState,
                                onShiftWeek = onShiftWeek,
                            )
                        }

                        item {
                            WeekDayDateStrip(
                                weekResults = uiState.weekDaySchedules,
                                selectedDate = uiState.selectedDate,
                                onSelectDate = onSelectDate,
                            )
                        }

                        val dayResult = uiState.daySchedule
                        if (dayResult != null) {
                            if (!dayResult.isWithinSemester) {
                                item {
                                    PreviewNoticeBanner(stringResource(R.string.schedule_outside_semester))
                                }
                            }

                            dayResult.holiday?.let { holiday ->
                                item {
                                    val text = if (dayResult.regularSuppressedByHoliday) {
                                        stringResource(R.string.schedule_holiday_suppressed, holiday.title)
                                    } else {
                                        stringResource(R.string.schedule_holiday_no_classes, holiday.title)
                                    }
                                    HolidayBanner(text = text)
                                }
                            }

                            if (dayResult.crossCampusOverlaps.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        dayResult.crossCampusOverlaps.forEach { warning ->
                                            WarningBanner(
                                                text = stringResource(
                                                    R.string.schedule_cross_campus_warning,
                                                    warning.overlapMinutes,
                                                    warning.firstSubject,
                                                    warning.secondSubject,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            if (dayResult.groups.isEmpty()) {
                                item {
                                    val isDbEmpty = uiState.classes.isEmpty() && uiState.makeupClasses.isEmpty()
                                    EmptyStateCard(
                                        imageRes = R.drawable.img_empty_schedule_1798557342080,
                                        imageContentDescription = stringResource(R.string.schedule_empty_img_cd),
                                        title = stringResource(
                                            if (isDbEmpty) R.string.schedule_empty_title else R.string.schedule_free_day_title,
                                        ),
                                        description = stringResource(
                                            if (isDbEmpty) R.string.schedule_empty_desc else R.string.schedule_free_day_desc,
                                        ),
                                        actionLabel = if (isDbEmpty) stringResource(R.string.schedule_import_ocr) else null,
                                        onActionClick = if (isDbEmpty) onOpenOcrImport else null,
                                        actionTestTag = "schedule_import_empty_button",
                                    )
                                }
                            } else {
                                items(dayResult.groups, key = { it.id }) { group ->
                                    SessionGroupCard(
                                        group = group,
                                        onEditOccurrence = { occ ->
                                            if (occ.source == OccurrenceSource.REGULAR) {
                                                uiState.classes.firstOrNull { it.id == occ.sourceId }?.let {
                                                    editingClass = it
                                                    showClassDialog = true
                                                }
                                            } else {
                                                uiState.makeupClasses.firstOrNull { it.id == occ.sourceId }?.let {
                                                    editingMakeup = it
                                                    showMakeupDialog = true
                                                }
                                            }
                                        },
                                        onDeleteOccurrence = { occ ->
                                            if (occ.source == OccurrenceSource.REGULAR) {
                                                uiState.classes.firstOrNull { it.id == occ.sourceId }?.let {
                                                    pendingDelete = PendingDeleteTarget.RegularClass(it)
                                                }
                                            } else {
                                                uiState.makeupClasses.firstOrNull { it.id == occ.sourceId }?.let {
                                                    pendingDelete = PendingDeleteTarget.Makeup(it)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    ScheduleTab.CLASSES -> {
                        if (uiState.classes.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    imageRes = R.drawable.img_empty_schedule_1798557342080,
                                    imageContentDescription = stringResource(R.string.schedule_empty_img_cd),
                                    title = stringResource(R.string.schedule_empty_title),
                                    description = stringResource(R.string.schedule_empty_desc),
                                    actionLabel = stringResource(R.string.home_add_class),
                                    onActionClick = { editingClass = null; showClassDialog = true },
                                )
                            }
                        } else {
                            items(uiState.classes, key = { "cls_${it.id}" }) { cls ->
                                val campusName = campusMap[cls.campusId]?.name ?: "Cơ sở #${cls.campusId}"
                                RegularClassManageCard(
                                    entity = cls,
                                    campusName = campusName,
                                    onEdit = {
                                        editingClass = cls
                                        showClassDialog = true
                                    },
                                    onDelete = {
                                        pendingDelete = PendingDeleteTarget.RegularClass(cls)
                                    },
                                )
                            }
                        }
                    }

                    ScheduleTab.EVENTS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.schedule_section_holidays),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                FilledTonalButton(
                                    onClick = {
                                        editingHoliday = null
                                        showHolidayDialog = true
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.schedule_add_holiday))
                                }
                            }
                        }

                        if (uiState.holidays.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.schedule_no_holidays),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(uiState.holidays, key = { "hol_${it.id}" }) { holiday ->
                                HolidayCard(
                                    entity = holiday,
                                    onEdit = {
                                        editingHoliday = holiday
                                        showHolidayDialog = true
                                    },
                                    onDelete = { pendingDelete = PendingDeleteTarget.Holiday(holiday) },
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.schedule_section_makeups),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                FilledTonalButton(
                                    onClick = {
                                        editingMakeup = null
                                        showMakeupDialog = true
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.schedule_add_makeup))
                                }
                            }
                        }

                        if (uiState.makeupClasses.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.schedule_no_makeups),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(uiState.makeupClasses, key = { "mk_${it.id}" }) { mk ->
                                val campusName = campusMap[mk.campusId]?.name ?: "Cơ sở #${mk.campusId}"
                                MakeupClassCard(
                                    entity = mk,
                                    campusName = campusName,
                                    onToggleConfirmed = { confirmed -> onSetMakeupConfirmed(mk, confirmed) },
                                    onEdit = {
                                        editingMakeup = mk
                                        showMakeupDialog = true
                                    },
                                    onDelete = { pendingDelete = PendingDeleteTarget.Makeup(mk) },
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                when (uiState.scheduleTab) {
                    ScheduleTab.EVENTS -> {
                        editingMakeup = null
                        showMakeupDialog = true
                    }
                    else -> {
                        editingClass = null
                        showClassDialog = true
                    }
                }
            },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = {
                Text(
                    stringResource(
                        if (uiState.scheduleTab == ScheduleTab.EVENTS) R.string.schedule_add_makeup
                        else R.string.dialog_add_class,
                    ),
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("schedule_fab_add"),
        )
    }

    if (showClassDialog) {
        ClassEditorDialog(
            existing = editingClass,
            defaultWeekday = uiState.selectedDate.weekday,
            campuses = uiState.campuses,
            onDismiss = { showClassDialog = false },
            onSave = { entity ->
                onSaveClass(entity)
                showClassDialog = false
            },
        )
    }

    if (showHolidayDialog) {
        HolidayEditorDialog(
            existing = editingHoliday,
            defaultDate = uiState.selectedDate,
            onDismiss = { showHolidayDialog = false },
            onSave = { entity ->
                onSaveHoliday(entity)
                showHolidayDialog = false
            },
        )
    }

    if (showMakeupDialog) {
        MakeupEditorDialog(
            existing = editingMakeup,
            defaultDate = uiState.selectedDate,
            campuses = uiState.campuses,
            onDismiss = { showMakeupDialog = false },
            onSave = { entity ->
                onSaveMakeup(entity)
                showMakeupDialog = false
            },
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemLabel = target.label,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                when (target) {
                    is PendingDeleteTarget.RegularClass -> onDeleteClass(target.entity)
                    is PendingDeleteTarget.Holiday -> onDeleteHoliday(target.entity)
                    is PendingDeleteTarget.Makeup -> onDeleteMakeup(target.entity)
                }
                pendingDelete = null
            },
        )
    }
}

@Composable
private fun WeekHeaderBar(
    uiState: ClassWakeUiState,
    onShiftWeek: (Int) -> Unit,
) {
    val weekInfo = uiState.selectedWeekInfo
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onShiftWeek(-1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_week),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = weekInfo?.let {
                        stringResource(R.string.week_label_format, it.weekNumber, stringResource(it.parity.labelRes))
                    } ?: uiState.semesterConfig.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${uiState.selectedDate.startOfWeek().toShortDisplay()} – ${uiState.selectedDate.startOfWeek().plusDays(6).toDisplayString()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onShiftWeek(1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_week),
                )
            }
        }
    }
}

@Composable
private fun WeekDayDateStrip(
    weekResults: List<DayScheduleResult>,
    selectedDate: SimpleDate,
    onSelectDate: (SimpleDate) -> Unit,
) {
    val isDark = isDarkSurfaceActive()
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(weekResults, key = { it.date.toIsoString() }) { result ->
            val isSelected = result.date == selectedDate
            val dotColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                result.hasAnyOverlap -> if (isDark) WarningFgDark else WarningFgLight
                result.holiday != null -> if (isDark) HolidayFgDark else HolidayFgLight
                result.occurrences.isNotEmpty() -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }

            Surface(
                onClick = { onSelectDate(result.date) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .widthIn(min = 50.dp)
                    .height(68.dp)
                    .testTag("date_chip_${result.date.weekdayOrder}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(result.date.weekday.shortLabelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${result.date.day}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = CircleShape,
                        color = dotColor,
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (result.occurrences.isNotEmpty() || result.holiday != null) 14.dp else 5.dp),
                        content = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun RegularClassManageCard(
    entity: TimetableClassEntity,
    campusName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val rule = WeekRule.fromName(entity.weekRule)
    val day = Weekday.fromOrder(entity.weekdayOrder)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entity.subject,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${stringResource(day.fullLabelRes)} • ${entity.startTime}–${entity.endTime} • P. ${entity.room}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        label = stringResource(rule.labelRes),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = campusName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_item))
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun HolidayCard(
    entity: HolidayEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = isDarkSurfaceActive()
    val rangeLabel = if (entity.startDateIso == entity.endDateIso) {
        SimpleDate.parseIso(entity.startDateIso)?.toDisplayString() ?: entity.startDateIso
    } else {
        "${SimpleDate.parseIso(entity.startDateIso)?.toDisplayString() ?: entity.startDateIso} – ${SimpleDate.parseIso(entity.endDateIso)?.toDisplayString() ?: entity.endDateIso}"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) HolidayBgDark else HolidayBgLight,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.BeachAccess,
                        contentDescription = null,
                        tint = if (isDark) HolidayFgDark else HolidayFgLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = rangeLabel,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entity.note.isNotBlank()) {
                    Text(
                        text = entity.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_item))
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun MakeupClassCard(
    entity: MakeupClassEntity,
    campusName: String,
    onToggleConfirmed: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = isDarkSurfaceActive()
    val dateLabel = SimpleDate.parseIso(entity.dateIso)?.toDisplayString() ?: entity.dateIso

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) MakeupBgDark else MakeupBgLight,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = if (isDark) MakeupFgDark else MakeupFgLight,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entity.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$dateLabel • ${entity.startTime}–${entity.endTime} • P. ${entity.room} • $campusName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    entity.replacesDateIso?.let { rep ->
                        val formatted = SimpleDate.parseIso(rep)?.toDisplayString() ?: rep
                        Text(
                            text = stringResource(R.string.schedule_replaces_date, formatted),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_item))
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(
                        label = stringResource(
                            if (entity.isConfirmed) R.string.badge_makeup_confirmed else R.string.badge_makeup_pending,
                        ),
                        containerColor = if (entity.isConfirmed) {
                            if (isDark) MakeupBgDark else MakeupBgLight
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (entity.isConfirmed) {
                            if (isDark) MakeupFgDark else MakeupFgLight
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (!entity.isConfirmed) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.schedule_makeup_unconfirmed_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = entity.isConfirmed,
                    onCheckedChange = onToggleConfirmed,
                )
            }
        }
    }
}
