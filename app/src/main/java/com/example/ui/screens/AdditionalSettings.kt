package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.AppLanguage
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily

const val CLASSWAKE_GITHUB_ISSUES_URL = "https://github.com/htphuc-dev/classwake-android/issues"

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
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            sound = uri?.toString()
            prefs.edit().putString("uri", sound).apply()
        }
    }
    SettingsSection(title = stringResource(R.string.extra_settings_title)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.extra_language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("vi" to "Tiếng Việt", "en" to "English").forEach { (code, label) ->
                    FilterChip(
                        selected = language == code,
                        onClick = {
                            if (activity != null) {
                                language = code
                                AppLanguage.change(activity, code)
                            }
                        },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            HorizontalDivider()
            Text(stringResource(R.string.extra_sound), style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, sound?.let { Uri.parse(it) })
                    }
                    if (intent.resolveActivity(context.packageManager) != null) picker.launch(intent)
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.extra_choose_sound))
            }
            Text(stringResource(R.string.extra_snooze), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text(stringResource(R.string.extra_data), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.extra_data_desc), style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            TextButton(
                onClick = { info = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_about_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.extra_about), modifier = Modifier.weight(1f))
            }
            TextButton(
                onClick = { privacy = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_privacy_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PrivacyTip,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.extra_privacy), modifier = Modifier.weight(1f))
            }
        }
    }

    if (info) {
        AboutClassWakeDialog(
            versionName = BuildConfig.VERSION_NAME,
            onOpenFeedback = { openExternalUrl(context, CLASSWAKE_GITHUB_ISSUES_URL) },
            onDismiss = { info = false },
        )
    }
    if (privacy) {
        PrivacyPolicyDialog(
            onOpenFeedback = { openExternalUrl(context, CLASSWAKE_GITHUB_ISSUES_URL) },
            onDismiss = { privacy = false },
        )
    }
}

@Composable
internal fun AboutClassWakeDialog(
    versionName: String,
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.classwake_icon_1798557340082),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.about_version_format, versionName),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("about_dialog_scroll"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_about_package),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                InfoDialogSection(
                    title = stringResource(R.string.about_contact_title),
                    body = stringResource(R.string.about_contact_body),
                )
                OutlinedButton(
                    onClick = onOpenFeedback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("about_feedback_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_feedback_button))
                }
                HorizontalDivider()
                InfoDialogSection(
                    title = stringResource(R.string.about_guide_title),
                    body = stringResource(R.string.about_guide_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.about_warnings_title),
                    body = stringResource(R.string.about_warnings_body),
                )
                HorizontalDivider()
                InfoDialogSection(
                    title = stringResource(R.string.about_licenses_title),
                    body = stringResource(R.string.about_licenses_body),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
internal fun PrivacyPolicyDialog(
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.extra_privacy),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("privacy_dialog_scroll"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.privacy_draft_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.privacy_updated_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_images_title),
                    body = stringResource(R.string.privacy_section_images_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_storage_title),
                    body = stringResource(R.string.privacy_section_storage_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_backend_title),
                    body = stringResource(R.string.privacy_section_backend_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_mlkit_title),
                    body = stringResource(R.string.privacy_section_mlkit_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_backup_title),
                    body = stringResource(R.string.privacy_section_backup_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_permissions_title),
                    body = stringResource(R.string.privacy_section_permissions_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_delete_title),
                    body = stringResource(R.string.privacy_section_delete_body),
                )
                InfoDialogSection(
                    title = stringResource(R.string.privacy_section_contact_title),
                    body = stringResource(R.string.privacy_section_contact_body),
                )
                OutlinedButton(
                    onClick = onOpenFeedback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("privacy_feedback_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_feedback_button))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun InfoDialogSection(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    if (!opened) {
        Toast.makeText(
            context,
            context.getString(R.string.about_open_link_error),
            Toast.LENGTH_SHORT,
        ).show()
    }
}