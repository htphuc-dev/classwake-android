package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.util.parseMinutesOfDay
import com.example.domain.ocr.OcrDraftClass
import com.example.domain.ocr.OcrGridConfig
import com.example.domain.ocr.PeriodTimeSlot
import com.example.ui.model.WeekRule
import com.example.ui.model.Weekday

@Composable
fun OcrDraftEditorDialog(
    existing: OcrDraftClass?,
    campuses: List<CampusEntity>,
    gridConfig: OcrGridConfig,
    onDismiss: () -> Unit,
    onSave: (OcrDraftClass) -> Unit,
) {
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var weekdayOrder by remember(existing) { mutableStateOf(existing?.weekdayOrder) }
    var periodStartText by remember(existing) { mutableStateOf(existing?.periodStart?.toString().orEmpty()) }
    var periodEndText by remember(existing) { mutableStateOf(existing?.periodEnd?.toString().orEmpty()) }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime.orEmpty()) }
    var endTime by remember(existing) { mutableStateOf(existing?.endTime.orEmpty()) }
    var room by remember(existing) { mutableStateOf(existing?.room.orEmpty()) }
    var campusId by remember(existing, campuses) {
        mutableStateOf(existing?.campusId ?: gridConfig.defaultCampusId ?: campuses.firstOrNull()?.id)
    }
    var weekRule by remember(existing) { mutableStateOf(existing?.weekRule ?: WeekRule.WEEKLY) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (existing == null) R.string.ocr_add_draft_title else R.string.ocr_edit_draft_title,
                ),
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
                    onValueChange = { subject = it; errorMessage = null },
                    label = { Text(stringResource(R.string.field_subject)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ocr_draft_subject_input"),
                )

                Text(
                    text = stringResource(R.string.field_weekday),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Weekday.entries.forEach { day ->
                        FilterChip(
                            selected = weekdayOrder == day.order,
                            onClick = { weekdayOrder = day.order; errorMessage = null },
                            label = { Text(stringResource(day.shortLabelRes)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = periodStartText,
                        onValueChange = { periodStartText = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.ocr_field_period_start)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = periodEndText,
                        onValueChange = { periodEndText = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.ocr_field_period_end)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                TextButton(
                    onClick = {
                        val p1 = periodStartText.toIntOrNull()
                        val p2 = periodEndText.toIntOrNull() ?: p1
                        if (p1 != null && p2 != null) {
                            val resolved = gridConfig.resolvePeriodRange(p1, p2)
                            if (resolved != null) {
                                startTime = resolved.first
                                endTime = resolved.second
                                errorMessage = null
                            } else {
                                errorMessage = "Không tìm thấy tiết trong bảng giờ tiết."
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ocr_apply_period_time))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it; errorMessage = null },
                        label = { Text(stringResource(R.string.field_start_time)) },
                        placeholder = { Text("07:30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it; errorMessage = null },
                        label = { Text(stringResource(R.string.field_end_time)) },
                        placeholder = { Text("09:15") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text(stringResource(R.string.field_room)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.field_campus_required),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (campuses.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_no_campus),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        campuses.forEach { campus ->
                            FilterChip(
                                selected = campusId == campus.id,
                                onClick = { campusId = campus.id; errorMessage = null },
                                label = { Text(campus.name) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.field_week_rule),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WeekRule.entries.forEach { rule ->
                        FilterChip(
                            selected = weekRule == rule,
                            onClick = { weekRule = rule },
                            label = { Text(stringResource(rule.labelRes)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startMin = parseMinutesOfDay(startTime)
                    val endMin = parseMinutesOfDay(endTime)
                    when {
                        subject.isBlank() -> errorMessage = "Vui lòng nhập tên môn học."
                        weekdayOrder == null -> errorMessage = "Vui lòng chọn thứ trong tuần."
                        startMin == null || endMin == null -> errorMessage = "Giờ phải đúng định dạng HH:mm."
                        endMin <= startMin -> errorMessage = "Giờ kết thúc phải sau giờ bắt đầu."
                        campusId == null -> errorMessage = "Vui lòng chọn cơ sở học."
                        else -> {
                            val draft = (existing ?: OcrDraftClass(
                                subject = subject.trim(),
                                weekdayOrder = weekdayOrder,
                                isManualEntry = true,
                            )).copy(
                                subject = subject.trim(),
                                weekdayOrder = weekdayOrder,
                                periodStart = periodStartText.toIntOrNull(),
                                periodEnd = periodEndText.toIntOrNull() ?: periodStartText.toIntOrNull(),
                                startTime = startTime.trim(),
                                endTime = endTime.trim(),
                                room = room.trim(),
                                campusId = campusId,
                                weekRule = weekRule,
                                warnings = emptyList(), // re-evaluated by parser validator
                                selected = true,
                            )
                            onSave(draft)
                        }
                    }
                },
                modifier = Modifier.testTag("ocr_draft_save_button"),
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
fun OcrPeriodTableDialog(
    initialSlots: List<PeriodTimeSlot>,
    onDismiss: () -> Unit,
    onApply: (List<PeriodTimeSlot>) -> Unit,
) {
    val editable = remember(initialSlots) {
        mutableStateListOf<PeriodTimeSlot>().apply { addAll(initialSlots) }
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ocr_period_table_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.ocr_period_table_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(editable, key = { _, item -> item.periodNumber }) { idx, slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "T${slot.periodNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.width(34.dp),
                            )
                            OutlinedTextField(
                                value = slot.startTime,
                                onValueChange = {
                                    editable[idx] = slot.copy(startTime = it)
                                    errorText = null
                                },
                                label = { Text("Bắt đầu") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = slot.endTime,
                                onValueChange = {
                                    editable[idx] = slot.copy(endTime = it)
                                    errorText = null
                                },
                                label = { Text("Kết thúc") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                errorText?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val invalidSlot = editable.firstOrNull { slot ->
                        val s = parseMinutesOfDay(slot.startTime)
                        val e = parseMinutesOfDay(slot.endTime)
                        s == null || e == null || e <= s
                    }
                    if (invalidSlot != null) {
                        errorText = "Tiết ${invalidSlot.periodNumber} có giờ không hợp lệ (HH:mm, kết thúc sau bắt đầu)."
                    } else {
                        onApply(editable.toList())
                    }
                },
            ) {
                Text(stringResource(R.string.ocr_apply_reparse))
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
fun OcrConfirmOverlapDialog(
    overlapCount: Int,
    onDismiss: () -> Unit,
    onConfirmSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ocr_confirm_overlap_title)) },
        text = { Text(stringResource(R.string.ocr_confirm_overlap_desc, overlapCount)) },
        confirmButton = {
            Button(
                onClick = onConfirmSave,
                modifier = Modifier.testTag("ocr_confirm_overlap_save"),
            ) {
                Text(stringResource(R.string.ocr_confirm_overlap_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
