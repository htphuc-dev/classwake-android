package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.AppLanguage
import com.example.R

@Composable
fun AdditionalSettings() {
    val context = LocalContext.current
    val activity = context as? Activity
    var language by remember { mutableStateOf(AppLanguage.selected(context)) }
    var info by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    val prefs = remember { context.getSharedPreferences("alarm_audio", 0) }
    var sound by remember { mutableStateOf(prefs.getString("uri", null)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            sound = uri?.toString()
            prefs.edit().putString("uri", sound).apply()
        }
    }
    SettingsSection(title = stringResource(R.string.extra_settings_title)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.extra_language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("vi" to "Tiếng Việt", "en" to "English").forEach { (code, label) ->
                    FilterChip(selected = language == code, onClick = {
                        if (activity != null) { language = code; AppLanguage.change(activity, code) }
                    }, label = { Text(label) })
                }
            }
            HorizontalDivider()
            Text(stringResource(R.string.extra_sound), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, sound?.let { android.net.Uri.parse(it) })
                }
                if (intent.resolveActivity(context.packageManager) != null) picker.launch(intent)
            }) { Text(stringResource(R.string.extra_choose_sound)) }
            Text(stringResource(R.string.extra_snooze), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text(stringResource(R.string.extra_data), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.extra_data_desc), style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            TextButton(onClick = { info = true }) { Text(stringResource(R.string.extra_about)) }
            TextButton(onClick = { privacy = true }) { Text(stringResource(R.string.extra_privacy)) }
        }
    }
    if (info) AlertDialog(onDismissRequest = { info = false },
        title = { Text("ClassWake") },
        text = { Text(stringResource(R.string.extra_about_desc, com.example.BuildConfig.VERSION_NAME)) },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(R.string.action_close)) } })
    if (privacy) AlertDialog(onDismissRequest = { privacy = false },
        title = { Text(stringResource(R.string.extra_privacy)) },
        text = { Text(stringResource(R.string.extra_privacy_desc)) },
        confirmButton = { TextButton(onClick = { privacy = false }) { Text(stringResource(R.string.action_close)) } })
}