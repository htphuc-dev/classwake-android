package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ClassWakeApplication
import com.example.R
import com.example.domain.AlarmPlanEngine
import com.example.ui.model.ThemeMode
import com.example.ui.theme.ClassWakeTheme
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class MathChallenge(val a: Int, val b: Int, val isAdd: Boolean) {
    val question: String get() = if (isAdd) "$a + $b = ?" else "$a − $b = ?"
    val answer: Int get() = if (isAdd) a + b else a - b

    companion object {
        fun generate(): MathChallenge {
            val isAdd = Random.nextBoolean()
            return if (isAdd) {
                MathChallenge(Random.nextInt(11, 50), Random.nextInt(11, 50), true)
            } else {
                val big = Random.nextInt(30, 89)
                val small = Random.nextInt(11, big - 5)
                MathChallenge(big, small, false)
            }
        }
    }
}

class AlarmRingingActivity : ComponentActivity() {
    private var currentRingingIntent by mutableStateOf<Intent?>(null)

    private val endedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AlarmPlaybackService.ACTION_RINGING_ENDED) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            )
        }

        currentRingingIntent = intent

        val filter = IntentFilter(AlarmPlaybackService.ACTION_RINGING_ENDED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(endedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(endedReceiver, filter)
        }

        setContent {
            val activeIntent = currentRingingIntent ?: intent
            var mathEnabled by androidx.compose.runtime.remember(activeIntent) { mutableStateOf<Boolean?>(null) }
            var themeMode by androidx.compose.runtime.remember { mutableStateOf(ThemeMode.DARK) }
            LaunchedEffect(activeIntent) {
                val profile = try {
                    (application as ClassWakeApplication).container.timetableRepository.getWakeProfileSnapshot()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                mathEnabled = profile?.mathChallengeEnabled ?: true
                themeMode = profile?.let { ThemeMode.fromName(it.themeMode) } ?: ThemeMode.DARK
            }
            ClassWakeTheme(themeMode = themeMode) {
                androidx.compose.runtime.key(activeIntent) {
                AlarmRingingScreen(
                    wakeTime = activeIntent.getStringExtra(AlarmScheduler.EXTRA_WAKE_TIME) ?: "--:--",
                    title = activeIntent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: getString(R.string.app_name),
                    subtitle = activeIntent.getStringExtra(AlarmScheduler.EXTRA_SUBTITLE).orEmpty(),
                    campusName = activeIntent.getStringExtra(AlarmScheduler.EXTRA_CAMPUS_NAME).orEmpty(),
                    snoozeCount = activeIntent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0),
                    mathChallengeEnabled = mathEnabled,
                    onDismiss = {
                        AlarmPlaybackService.sendAction(this, AlarmPlaybackService.ACTION_DISMISS)
                        finish()
                    },
                    onSnooze = {
                        AlarmPlaybackService.sendAction(this, AlarmPlaybackService.ACTION_SNOOZE)
                        finish()
                    },
                    onEmergencyStop = {
                        AlarmPlaybackService.sendAction(this, AlarmPlaybackService.ACTION_EMERGENCY_STOP)
                        finish()
                    },
                )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentRingingIntent = intent
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(endedReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    companion object {
        fun createIntent(
            context: Context,
            alarmKey: String,
            title: String,
            subtitle: String,
            snoozeCount: Int,
            sourceFingerprint: String,
            parentAlarmKey: String?,
            campusName: String,
            wakeTime: String,
        ): Intent {
            return Intent(context, AlarmRingingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                putExtra(AlarmScheduler.EXTRA_ALARM_KEY, alarmKey)
                putExtra(AlarmScheduler.EXTRA_TITLE, title)
                putExtra(AlarmScheduler.EXTRA_SUBTITLE, subtitle)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
                putExtra(AlarmScheduler.EXTRA_SOURCE_FINGERPRINT, sourceFingerprint)
                putExtra(AlarmScheduler.EXTRA_PARENT_ALARM_KEY, parentAlarmKey ?: alarmKey)
                putExtra(AlarmScheduler.EXTRA_CAMPUS_NAME, campusName)
                putExtra(AlarmScheduler.EXTRA_WAKE_TIME, wakeTime)
            }
        }
    }
}

@Composable
private fun AlarmRingingScreen(
    wakeTime: String,
    title: String,
    subtitle: String,
    campusName: String,
    snoozeCount: Int,
    mathChallengeEnabled: Boolean?,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onEmergencyStop: () -> Unit,
) {
    var showSessionDetails by remember { mutableStateOf(false) }
    var challenge by remember { mutableStateOf(MathChallenge.generate()) }
    var answerInput by remember { mutableStateOf("") }
    var answerError by remember { mutableStateOf(false) }

    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var showSafeFallback by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    val remainingSnoozes = (AlarmPlanEngine.MAX_SNOOZE_COUNT - snoozeCount).coerceAtLeast(0)
    val canSnooze = AlarmPlanEngine.canSnooze(snoozeCount)

    LaunchedEffect(holdProgress) {
        if (holdProgress >= 1f) {
            onEmergencyStop()
        }
    }

    if (showSessionDetails) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSessionDetails = false },
            title = { Text(stringResource(R.string.ringing_session_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(subtitle.substringAfter("\n", subtitle))
                }
            },
            confirmButton = {
                TextButton(onClick = { showSessionDetails = false }) { Text(stringResource(R.string.action_close)) }
            },
        )
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            Text(
                text = wakeTime,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle.substringBefore("\n"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (subtitle.contains("\n")) {
                    TextButton(onClick = { showSessionDetails = true }) {
                        Text(stringResource(R.string.ringing_view_session))
                    }
                }
            }

            if (mathChallengeEnabled == true) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ringing_math_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = challenge.question,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = {
                                    challenge = MathChallenge.generate()
                                    answerInput = ""
                                    answerError = false
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.ringing_math_refresh),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = answerInput,
                            onValueChange = { answerInput = it; answerError = false },
                            label = { Text(stringResource(R.string.ringing_math_hint)) },
                            singleLine = true,
                            isError = answerError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ringing_math_input"),
                        )
                        if (answerError) {
                            Text(
                                text = stringResource(R.string.ringing_math_wrong),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = {
                                val parsed = answerInput.trim().toIntOrNull()
                                if (parsed == challenge.answer) {
                                    onDismiss()
                                } else {
                                    answerError = true
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("ringing_math_submit"),
                        ) {
                            Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ringing_math_submit))
                        }
                    }
                }
            } else if (mathChallengeEnabled == false) {
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("ringing_dismiss_button"),
                ) {
                    Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ringing_dismiss),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            if (mathChallengeEnabled == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (canSnooze) {
                FilledTonalButton(
                    onClick = onSnooze,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ringing_snooze_button"),
                ) {
                    Icon(Icons.Outlined.Snooze, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.ringing_snooze_remaining,
                            AlarmPlanEngine.SNOOZE_DURATION_MINUTES,
                            remainingSnoozes,
                            AlarmPlanEngine.MAX_SNOOZE_COUNT,
                        ),
                    )
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.ringing_snooze_exhausted, AlarmPlanEngine.MAX_SNOOZE_COUNT),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Emergency 5-second hold button (always available)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isHolding = true
                                holdProgress = 0f
                                holdJob?.cancel()
                                holdJob = scope.launch {
                                    val steps = 50
                                    val stepDelay = AlarmPlanEngine.EMERGENCY_HOLD_MILLIS / steps
                                    for (i in 1..steps) {
                                        delay(stepDelay)
                                        holdProgress = i.toFloat() / steps
                                    }
                                }
                                try {
                                    tryAwaitRelease()
                                } catch (_: Exception) {
                                    // Treat interrupted gesture as failed hold
                                }
                                holdJob?.cancel()
                                isHolding = false
                                if (holdProgress < 1f) {
                                    holdProgress = 0f
                                    // Reveal safe fallback whenever hold is released early or interrupted
                                    showSafeFallback = true
                                }
                            },
                        )
                    }
                    .testTag("ringing_emergency_hold"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHolding) {
                                val secLeft = (((1f - holdProgress) * 5f) + 0.9f).toInt().coerceIn(1, 5)
                                stringResource(R.string.ringing_emergency_holding, secLeft)
                            } else {
                                stringResource(R.string.ringing_emergency_hold_label)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { holdProgress },
                        color = MaterialTheme.colorScheme.error,
                        trackColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                }
            }

            if (showSafeFallback) {
                OutlinedButton(
                    onClick = onEmergencyStop,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ringing_safe_fallback_button"),
                ) {
                    Text(stringResource(R.string.ringing_safe_fallback_button))
                }
            } else {
                TextButton(
                    onClick = { showSafeFallback = true },
                    modifier = Modifier.testTag("ringing_reveal_fallback"),
                ) {
                    Text(
                        text = stringResource(R.string.ringing_safe_fallback_hint),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Text(
                text = stringResource(R.string.ringing_autostop_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
