package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CampusEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.MakeupClassEntity
import com.example.data.local.SemesterConfigEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.util.SimpleDate
import com.example.data.util.parseMinutesOfDay
import com.example.ui.model.SessionType
import com.example.ui.model.WeekRule
import com.example.ui.model.Weekday

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassEditorDialog(
    existing: TimetableClassEntity?,
    defaultWeekday: Weekday,
    campuses: List<CampusEntity>,
    onDismiss: () -> Unit,
    onSave: (TimetableClassEntity) -> Unit,
) {
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var room by remember { mutableStateOf(existing?.room.orEmpty()) }
    var lecturer by remember { mutableStateOf(existing?.lecturer.orEmpty()) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "07:30") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "09:15") }
    var weekday by remember {
        mutableStateOf(existing?.let { Weekday.fromOrder(it.weekdayOrder) } ?: defaultWeekday)
    }
    var weekRule by remember {
        mutableStateOf(existing?.let { WeekRule.fromName(it.weekRule) } ?: WeekRule.WEEKLY)
    }
    var sessionType by remember {
        mutableStateOf(existing?.let { SessionType.fromName(it.sessionType) } ?: SessionType.LECTURE)
    }
    var selectedCampusId by remember { mutableStateOf<Long?>(existing?.campusId) }
    var startDateOverride by remember { mutableStateOf(existing?.startDateIso.orEmpty()) }
    var endDateOverride by remember { mutableStateOf(existing?.endDateIso.orEmpty()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (existing == null) R.string.dialog_add_class else R.string.dialog_edit_class),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_subject)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("class_subject_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_start_time)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("class_start_input"),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_end_time)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("class_end_input"),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_room)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("class_room_input"),
                    )
                    OutlinedTextField(
                        value = lecturer,
                        onValueChange = { lecturer = it },
                        label = { Text(stringResource(R.string.field_lecturer)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.field_campus_required),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedCampusId == null && errorRes == R.string.error_campus_required) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (campuses.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_no_campus),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        campuses.forEach { campus ->
                            FilterChip(
                                selected = selectedCampusId == campus.id,
                                onClick = { selectedCampusId = campus.id; errorRes = null },
                                label = { Text("${campus.name} (${campus.commuteMinutes}p)") },
                                modifier = Modifier.testTag("class_campus_chip_${campus.id}"),
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.field_weekday),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Weekday.entries.forEach { day ->
                        FilterChip(
                            selected = weekday == day,
                            onClick = { weekday = day },
                            label = { Text(stringResource(day.shortLabelRes)) },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.field_week_rule),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeekRule.entries.forEach { rule ->
                        FilterChip(
                            selected = weekRule == rule,
                            onClick = { weekRule = rule },
                            label = { Text(stringResource(rule.labelRes)) },
                            modifier = Modifier.testTag("class_rule_chip_${rule.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.field_session_type),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SessionType.entries.forEach { type ->
                        FilterChip(
                            selected = sessionType == type,
                            onClick = { sessionType = type },
                            label = { Text(stringResource(type.labelRes)) },
                        )
                    }
                }

                OutlinedTextField(
                    value = startDateOverride,
                    onValueChange = { startDateOverride = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_optional_start_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endDateOverride,
                    onValueChange = { endDateOverride = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_optional_end_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.field_note)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                errorRes?.let { res ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedSubject = subject.trim()
                    val trimmedRoom = room.trim()
                    val startMin = parseMinutesOfDay(startTime)
                    val endMin = parseMinutesOfDay(endTime)
                    val campusId = selectedCampusId
                    val optStart = startDateOverride.trim().ifBlank { null }
                    val optEnd = endDateOverride.trim().ifBlank { null }
                    val parsedOptStart = optStart?.let { SimpleDate.parseIso(it) }
                    val parsedOptEnd = optEnd?.let { SimpleDate.parseIso(it) }

                    when {
                        trimmedSubject.isEmpty() -> errorRes = R.string.error_subject_required
                        startMin == null || endMin == null -> errorRes = R.string.error_time_format
                        endMin <= startMin -> errorRes = R.string.error_time_order
                        trimmedRoom.isEmpty() -> errorRes = R.string.error_room_required
                        campusId == null -> errorRes = R.string.error_campus_required
                        optStart != null && parsedOptStart == null -> errorRes = R.string.error_date_format
                        optEnd != null && parsedOptEnd == null -> errorRes = R.string.error_date_format
                        parsedOptStart != null && parsedOptEnd != null && parsedOptEnd < parsedOptStart -> {
                            errorRes = R.string.error_date_order
                        }
                        else -> onSave(
                            TimetableClassEntity(
                                id = existing?.id ?: 0L,
                                subject = trimmedSubject,
                                weekdayOrder = weekday.order,
                                startTime = startTime.trim(),
                                endTime = endTime.trim(),
                                room = trimmedRoom,
                                lecturer = lecturer.trim(),
                                sessionType = sessionType.name,
                                weekRule = weekRule.name,
                                campusId = campusId,
                                startDateIso = optStart,
                                endDateIso = optEnd,
                                note = note.trim(),
                            ),
                        )
                    }
                },
                modifier = Modifier.testTag("class_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun HolidayEditorDialog(
    existing: HolidayEntity?,
    defaultDate: SimpleDate,
    onDismiss: () -> Unit,
    onSave: (HolidayEntity) -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var isRange by remember {
        mutableStateOf(existing != null && existing.startDateIso != existing.endDateIso)
    }
    var startDate by remember { mutableStateOf(existing?.startDateIso ?: defaultDate.toIsoString()) }
    var endDate by remember { mutableStateOf(existing?.endDateIso ?: defaultDate.toIsoString()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (existing == null) R.string.dialog_add_holiday else R.string.dialog_edit_holiday),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_holiday_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.field_holiday_range),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = isRange,
                        onCheckedChange = {
                            isRange = it
                            if (!it) endDate = startDate
                        },
                    )
                }
                OutlinedTextField(
                    value = startDate,
                    onValueChange = {
                        startDate = it
                        if (!isRange) endDate = it
                        errorRes = null
                    },
                    label = {
                        Text(stringResource(if (isRange) R.string.field_start_date_iso else R.string.field_date_iso))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isRange) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_end_date_iso)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.field_note)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val parsedStart = SimpleDate.parseIso(startDate)
                    val parsedEnd = if (isRange) SimpleDate.parseIso(endDate) else parsedStart
                    when {
                        trimmedTitle.isEmpty() -> errorRes = R.string.error_title_required
                        parsedStart == null || parsedEnd == null -> errorRes = R.string.error_date_format
                        parsedEnd < parsedStart -> errorRes = R.string.error_date_order
                        else -> onSave(
                            HolidayEntity(
                                id = existing?.id ?: 0L,
                                title = trimmedTitle,
                                startDateIso = parsedStart.toIsoString(),
                                endDateIso = parsedEnd.toIsoString(),
                                note = note.trim(),
                            ),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MakeupEditorDialog(
    existing: MakeupClassEntity?,
    defaultDate: SimpleDate,
    campuses: List<CampusEntity>,
    onDismiss: () -> Unit,
    onSave: (MakeupClassEntity) -> Unit,
) {
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var dateIso by remember { mutableStateOf(existing?.dateIso ?: defaultDate.toIsoString()) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "08:00") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "10:00") }
    var room by remember { mutableStateOf(existing?.room.orEmpty()) }
    var lecturer by remember { mutableStateOf(existing?.lecturer.orEmpty()) }
    var sessionType by remember {
        mutableStateOf(existing?.let { SessionType.fromName(it.sessionType) } ?: SessionType.LECTURE)
    }
    var selectedCampusId by remember { mutableStateOf<Long?>(existing?.campusId) }
    var replacesDateIso by remember { mutableStateOf(existing?.replacesDateIso.orEmpty()) }
    var isConfirmed by remember { mutableStateOf(existing?.isConfirmed ?: true) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (existing == null) R.string.dialog_add_makeup else R.string.dialog_edit_makeup),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_subject)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_date_iso)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_start_time)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_end_time)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it; errorRes = null },
                        label = { Text(stringResource(R.string.field_room)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lecturer,
                        onValueChange = { lecturer = it },
                        label = { Text(stringResource(R.string.field_lecturer)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.field_campus_required),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedCampusId == null && errorRes == R.string.error_campus_required) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    campuses.forEach { campus ->
                        FilterChip(
                            selected = selectedCampusId == campus.id,
                            onClick = { selectedCampusId = campus.id; errorRes = null },
                            label = { Text(campus.name) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.field_makeup_confirmed),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = isConfirmed,
                        onCheckedChange = { isConfirmed = it },
                    )
                }

                OutlinedTextField(
                    value = replacesDateIso,
                    onValueChange = { replacesDateIso = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_replaces_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.makeup_original_date_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.field_note)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedSubject = subject.trim()
                    val trimmedRoom = room.trim()
                    val parsedDate = SimpleDate.parseIso(dateIso)
                    val startMin = parseMinutesOfDay(startTime)
                    val endMin = parseMinutesOfDay(endTime)
                    val campusId = selectedCampusId
                    val replaces = replacesDateIso.trim().ifBlank { null }
                    val parsedReplaces = replaces?.let { SimpleDate.parseIso(it) }

                    when {
                        trimmedSubject.isEmpty() -> errorRes = R.string.error_subject_required
                        parsedDate == null -> errorRes = R.string.error_date_format
                        startMin == null || endMin == null -> errorRes = R.string.error_time_format
                        endMin <= startMin -> errorRes = R.string.error_time_order
                        trimmedRoom.isEmpty() -> errorRes = R.string.error_room_required
                        campusId == null -> errorRes = R.string.error_campus_required
                        replaces != null && parsedReplaces == null -> errorRes = R.string.error_date_format
                        else -> onSave(
                            MakeupClassEntity(
                                id = existing?.id ?: 0L,
                                subject = trimmedSubject,
                                dateIso = parsedDate.toIsoString(),
                                startTime = startTime.trim(),
                                endTime = endTime.trim(),
                                room = trimmedRoom,
                                lecturer = lecturer.trim(),
                                sessionType = sessionType.name,
                                campusId = campusId,
                                replacesDateIso = parsedReplaces?.toIsoString(),
                                isConfirmed = isConfirmed,
                                note = note.trim(),
                            ),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun SemesterConfigDialog(
    current: SemesterConfigEntity,
    onDismiss: () -> Unit,
    onSave: (SemesterConfigEntity) -> Unit,
) {
    var name by remember { mutableStateOf(current.name) }
    var startDate by remember { mutableStateOf(current.startDateIso) }
    var endDate by remember { mutableStateOf(current.endDateIso) }
    var anchorDate by remember { mutableStateOf(current.weekAnchorDateIso) }
    var anchorWeekNumber by remember { mutableStateOf(current.anchorWeekNumber.toString()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_edit_semester), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_semester_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_start_date_iso)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_end_date_iso)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = anchorDate,
                    onValueChange = { anchorDate = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_anchor_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = anchorWeekNumber,
                    onValueChange = { anchorWeekNumber = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_anchor_week_num)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val sDate = SimpleDate.parseIso(startDate)
                    val eDate = SimpleDate.parseIso(endDate)
                    val aDate = SimpleDate.parseIso(anchorDate)
                    val aWeek = anchorWeekNumber.trim().toIntOrNull()
                    when {
                        trimmedName.isEmpty() -> errorRes = R.string.error_title_required
                        sDate == null || eDate == null || aDate == null -> errorRes = R.string.error_date_format
                        eDate < sDate -> errorRes = R.string.error_date_order
                        aWeek == null || aWeek < 1 -> errorRes = R.string.error_positive_number
                        else -> onSave(
                            SemesterConfigEntity(
                                id = 1,
                                name = trimmedName,
                                startDateIso = sDate.toIsoString(),
                                endDateIso = eDate.toIsoString(),
                                weekAnchorDateIso = aDate.toIsoString(),
                                anchorWeekNumber = aWeek,
                            ),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun CampusEditorDialog(
    existing: CampusEntity?,
    onDismiss: () -> Unit,
    onSave: (CampusEntity) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var commute by remember { mutableStateOf((existing?.commuteMinutes ?: 20).toString()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (existing == null) R.string.dialog_add_campus else R.string.dialog_edit_campus),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_campus_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.field_campus_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = commute,
                    onValueChange = { commute = it; errorRes = null },
                    label = { Text(stringResource(R.string.field_campus_commute)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val minutes = commute.trim().toIntOrNull()
                    when {
                        trimmedName.isEmpty() -> errorRes = R.string.error_title_required
                        minutes == null || minutes !in 0..180 -> errorRes = R.string.error_positive_number
                        else -> onSave(
                            CampusEntity(
                                id = existing?.id ?: 0L,
                                name = trimmedName,
                                address = address.trim(),
                                commuteMinutes = minutes,
                            ),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun ConfirmDeleteDialog(
    itemLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_confirm_delete_title)) },
        text = { Text(stringResource(R.string.dialog_confirm_delete_desc, itemLabel)) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
