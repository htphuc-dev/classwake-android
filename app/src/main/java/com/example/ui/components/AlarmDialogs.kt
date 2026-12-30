package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AlarmOverrideEntity
import com.example.data.util.SimpleDate
import com.example.data.util.parseMinutesOfDay
import com.example.domain.PlannedAlarm
import com.example.domain.SuppressionScope
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun AutoAlarmConsentDialog(
    upcomingAlarms: List<PlannedAlarm>,
    hasExactAlarmPermission: Boolean,
    onDismiss: () -> Unit,
    onEnableAutoAlarm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_consent_title),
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
                Text(
                    text = stringResource(R.string.dialog_consent_desc),
                    style = MaterialTheme.typography.bodyMedium,
                )
                upcomingAlarms.take(4).forEach { planned ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = planned.group.occurrences.firstOrNull()?.subject ?: planned.group.campusName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${stringResource(planned.group.date.weekday.shortLabelRes)} ${planned.group.date.toShortDisplay()} • ${planned.group.campusName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = planned.wakeTime,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (!hasExactAlarmPermission) {
                    WarningBanner(text = stringResource(R.string.dialog_consent_perm_note))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEnableAutoAlarm,
                modifier = Modifier.testTag("consent_enable_alarm_button"),
            ) {
                Text(stringResource(R.string.dialog_consent_enable))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_later))
            }
        },
    )
}

@Composable
fun AlarmOverrideDialog(
    planned: PlannedAlarm,
    existing: AlarmOverrideEntity?,
    onDismiss: () -> Unit,
    onSave: (AlarmOverrideEntity) -> Unit,
    onReset: () -> Unit,
) {
    var customPrep by remember { mutableStateOf(existing?.customPrepMinutes?.toString().orEmpty()) }
    var customCommute by remember { mutableStateOf(existing?.customCommuteMinutes?.toString().orEmpty()) }
    var customBuffer by remember { mutableStateOf(existing?.customBufferMinutes?.toString().orEmpty()) }
    var manualDate by remember { mutableStateOf(existing?.manualWakeDateIso ?: planned.wakeDate.toIsoString()) }
    var manualTime by remember { mutableStateOf(existing?.manualWakeTime.orEmpty()) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_override_title),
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
                Text(
                    text = stringResource(R.string.dialog_override_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = customPrep,
                    onValueChange = { customPrep = it; errorRes = null },
                    label = { Text(stringResource(R.string.dialog_override_prep)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customCommute,
                    onValueChange = { customCommute = it; errorRes = null },
                    label = { Text(stringResource(R.string.dialog_override_commute)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customBuffer,
                    onValueChange = { customBuffer = it; errorRes = null },
                    label = { Text(stringResource(R.string.dialog_override_buffer)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = manualDate,
                    onValueChange = { manualDate = it; errorRes = null },
                    label = { Text(stringResource(R.string.dialog_override_manual_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = manualTime,
                    onValueChange = { manualTime = it; errorRes = null },
                    label = { Text(stringResource(R.string.dialog_override_manual_time)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorRes?.let { res ->
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (existing != null) {
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.action_reset))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val prepInt = customPrep.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                    val commuteInt = customCommute.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                    val bufferInt = customBuffer.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()

                    val prepInvalid = customPrep.isNotBlank() && (prepInt == null || prepInt !in 0..240)
                    val commuteInvalid = customCommute.isNotBlank() && (commuteInt == null || commuteInt !in 0..240)
                    val bufferInvalid = customBuffer.isNotBlank() && (bufferInt == null || bufferInt !in 0..120)

                    val mTimeRaw = manualTime.trim()
                    val mDateRaw = manualDate.trim()
                    val mTimeParsed = if (mTimeRaw.isNotEmpty()) parseMinutesOfDay(mTimeRaw) else null
                    val mDateParsed = if (mTimeRaw.isNotEmpty()) SimpleDate.parseIso(mDateRaw) else null

                    when {
                        prepInvalid || commuteInvalid || bufferInvalid -> errorRes = R.string.error_positive_number
                        mTimeRaw.isNotEmpty() && mTimeParsed == null -> errorRes = R.string.error_time_format
                        mTimeRaw.isNotEmpty() && mDateParsed == null -> errorRes = R.string.error_date_format
                        else -> onSave(
                            AlarmOverrideEntity(
                                alarmKey = planned.alarmKey,
                                sourceFingerprint = planned.sourceFingerprint,
                                customPrepMinutes = prepInt,
                                customCommuteMinutes = commuteInt,
                                customBufferMinutes = bufferInt,
                                manualWakeDateIso = if (mTimeRaw.isNotEmpty()) mDateParsed?.toIsoString() else null,
                                manualWakeTime = if (mTimeRaw.isNotEmpty()) mTimeRaw else null,
                                updatedAtMillis = System.currentTimeMillis(),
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
fun SuppressAlarmDialog(
    planned: PlannedAlarm,
    onDismiss: () -> Unit,
    onSelectScope: (SuppressionScope) -> Unit,
) {
    val firstTitle = planned.group.occurrences.firstOrNull()?.subject ?: planned.group.campusName
    val weekdayFull = stringResource(planned.group.date.weekday.fullLabelRes)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_suppress_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dialog_suppress_desc, firstTitle, planned.wakeTime),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FilledTonalButton(
                    onClick = { onSelectScope(SuppressionScope.SINGLE_DATE) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.dialog_suppress_single, planned.group.date.toDisplayString()))
                }
                OutlinedButton(
                    onClick = { onSelectScope(SuppressionScope.RECURRING_SEMESTER) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.dialog_suppress_recurring, weekdayFull, planned.group.firstStartTime))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
