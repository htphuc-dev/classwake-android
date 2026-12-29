package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ClassSessionCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PreviewNoticeBanner
import com.example.ui.components.SampleModeToggleChip
import com.example.ui.model.Weekday
import com.example.ui.viewmodel.ClassWakeUiState

@Composable
fun ScheduleScreen(
    uiState: ClassWakeUiState,
    onSelectWeekday: (Weekday) -> Unit,
    onToggleSampleMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSessions = uiState.sessionsForSelectedDay

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("schedule_screen_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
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
                    Spacer(modifier = Modifier.width(12.dp))
                    SampleModeToggleChip(
                        isSampleEnabled = uiState.isPreviewDataEnabled,
                        onToggle = onToggleSampleMode,
                        testTag = "schedule_sample_toggle",
                    )
                }
            }

            if (uiState.isPreviewDataEnabled) {
                item {
                    PreviewNoticeBanner(
                        text = stringResource(R.string.schedule_banner_desc),
                    )
                }
            }

            item {
                WeekdaySelectorRow(
                    selectedWeekday = uiState.selectedWeekday,
                    sessions = uiState.activeSessions,
                    onSelectWeekday = onSelectWeekday,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(uiState.selectedWeekday.fullLabelRes),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (uiState.isPreviewDataEnabled && selectedSessions.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.schedule_class_count, selectedSessions.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item {
                AnimatedContent(
                    targetState = Triple(
                        uiState.isPreviewDataEnabled,
                        uiState.selectedWeekday,
                        selectedSessions,
                    ),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "schedule_content_transition",
                ) { (isPreview, _, daySessions) ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when {
                            !isPreview -> {
                                EmptyStateCard(
                                    imageRes = R.drawable.img_empty_schedule_1798557342080,
                                    imageContentDescription = stringResource(R.string.schedule_empty_img_cd),
                                    title = stringResource(R.string.schedule_empty_title),
                                    description = stringResource(R.string.schedule_empty_desc),
                                    actionLabel = stringResource(R.string.action_show_sample),
                                    onActionClick = { onToggleSampleMode(true) },
                                    actionTestTag = "schedule_restore_sample_button",
                                )
                            }

                            daySessions.isEmpty() -> {
                                EmptyStateCard(
                                    imageRes = R.drawable.img_empty_schedule_1798557342080,
                                    imageContentDescription = stringResource(R.string.schedule_empty_img_cd),
                                    title = stringResource(R.string.schedule_free_day_title),
                                    description = stringResource(R.string.schedule_free_day_desc),
                                )
                            }

                            else -> {
                                daySessions.forEach { session ->
                                    ClassSessionCard(session = session)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun WeekdaySelectorRow(
    selectedWeekday: Weekday,
    sessions: List<com.example.ui.model.ClassSession>,
    onSelectWeekday: (Weekday) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(Weekday.entries, key = { it.name }) { day ->
            val isSelected = day == selectedWeekday
            val hasClass = sessions.any { it.weekday == day }

            Surface(
                onClick = { onSelectWeekday(day) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                tonalElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .widthIn(min = 50.dp)
                    .height(60.dp)
                    .testTag("weekday_chip_${day.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(day.shortLabelRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isSelected && hasClass -> MaterialTheme.colorScheme.onPrimary
                            hasClass -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (hasClass) 14.dp else 5.dp),
                        content = {},
                    )
                }
            }
        }
    }
}
