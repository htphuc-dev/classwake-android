package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SubjectChecklistEntity
import com.example.data.util.parseMinutesOfDay
import com.example.domain.ReminderPlanEngine

@Composable
fun ReminderTimeDialog(
    titleRes: Int,
    currentTime: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var timeInput by remember(currentTime) { mutableStateOf(currentTime) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = timeInput,
                    onValueChange = { timeInput = it; errorText = null },
                    label = { Text(stringResource(R.string.reminder_time_field)) },
                    placeholder = { Text("21:00") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_time_input"),
                )
                errorText?.let {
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
                    if (parseMinutesOfDay(timeInput) == null) {
                        errorText = "Giờ phải đúng định dạng HH:mm (ví dụ 21:00)."
                    } else {
                        onSave(timeInput.trim())
                    }
                },
                modifier = Modifier.testTag("reminder_time_save_button"),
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
fun SubjectChecklistDialog(
    availableSubjects: List<String>,
    existingChecklists: List<SubjectChecklistEntity>,
    onDismiss: () -> Unit,
    onSave: (subjectName: String, itemsNewline: String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val checklistByKey = remember(existingChecklists) {
        existingChecklists.associateBy { it.subjectKey }
    }
    var subjectName by remember {
        mutableStateOf(availableSubjects.firstOrNull() ?: existingChecklists.firstOrNull()?.subjectDisplayName.orEmpty())
    }
    var itemsText by remember(subjectName, checklistByKey) {
        val key = ReminderPlanEngine.normalizeSubjectKey(subjectName)
        mutableStateOf(checklistByKey[key]?.itemsNewline.orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val existingKey = ReminderPlanEngine.normalizeSubjectKey(subjectName)
    val hasSavedRecord = existingKey in checklistByKey

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_checklist_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.reminder_checklist_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (availableSubjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableSubjects.forEach { subj ->
                            FilterChip(
                                selected = ReminderPlanEngine.normalizeSubjectKey(subjectName) ==
                                    ReminderPlanEngine.normalizeSubjectKey(subj),
                                onClick = {
                                    subjectName = subj
                                    val k = ReminderPlanEngine.normalizeSubjectKey(subj)
                                    itemsText = checklistByKey[k]?.itemsNewline.orEmpty()
                                    errorText = null
                                },
                                label = { Text(subj) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subjectName,
                    onValueChange = {
                        subjectName = it
                        val k = ReminderPlanEngine.normalizeSubjectKey(it)
                        itemsText = checklistByKey[k]?.itemsNewline.orEmpty()
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.reminder_checklist_subject_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_subject_input"),
                )

                OutlinedTextField(
                    value = itemsText,
                    onValueChange = { itemsText = it; errorText = null },
                    label = { Text(stringResource(R.string.reminder_checklist_items_label)) },
                    placeholder = { Text(stringResource(R.string.reminder_checklist_items_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_items_input"),
                )

                errorText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (hasSavedRecord) {
                    Spacer(Modifier.height(2.dp))
                    TextButton(
                        onClick = {
                            onDelete(existingKey)
                            itemsText = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subjectName.isBlank()) {
                        errorText = "Vui lòng nhập hoặc chọn tên môn học."
                    } else {
                        onSave(subjectName.trim(), itemsText)
                    }
                },
                modifier = Modifier.testTag("checklist_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
fun ReminderPreviewDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title.ifBlank { stringResource(R.string.reminder_preview_title) }) },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}
