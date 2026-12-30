package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.ResolvedOccurrence
import com.example.domain.SessionGroup
import com.example.ui.model.OccurrenceSource
import com.example.ui.model.SessionType
import com.example.ui.theme.HolidayBgDark
import com.example.ui.theme.HolidayBgLight
import com.example.ui.theme.HolidayFgDark
import com.example.ui.theme.HolidayFgLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MakeupBgDark
import com.example.ui.theme.MakeupBgLight
import com.example.ui.theme.MakeupFgDark
import com.example.ui.theme.MakeupFgLight
import com.example.ui.theme.PreviewBannerBgDark
import com.example.ui.theme.PreviewBannerBgLight
import com.example.ui.theme.PreviewBannerFgDark
import com.example.ui.theme.PreviewBannerFgLight
import com.example.ui.theme.WarningBgDark
import com.example.ui.theme.WarningBgLight
import com.example.ui.theme.WarningFgDark
import com.example.ui.theme.WarningFgLight

@Composable
fun isDarkSurfaceActive(): Boolean = MaterialTheme.colorScheme.background.red < 0.5f

@Composable
fun PreviewNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceActive()
    val containerColor = if (isDark) PreviewBannerBgDark else PreviewBannerBgLight
    val contentColor = if (isDark) PreviewBannerFgDark else PreviewBannerFgLight

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.cd_info_notice),
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun WarningBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceActive()
    val containerColor = if (isDark) WarningBgDark else WarningBgLight
    val contentColor = if (isDark) WarningFgDark else WarningFgLight

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = stringResource(R.string.cd_warning),
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun HolidayBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isDarkSurfaceActive()
    val containerColor = if (isDark) HolidayBgDark else HolidayBgLight
    val contentColor = if (isDark) HolidayFgDark else HolidayFgLight

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.BeachAccess,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun ComingSoonPill(
    modifier: Modifier = Modifier,
) {
    StatusPill(
        label = stringResource(R.string.status_coming_soon),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
fun SessionGroupCard(
    group: SessionGroup,
    modifier: Modifier = Modifier,
    showDateHeader: Boolean = false,
    onEditOccurrence: ((ResolvedOccurrence) -> Unit)? = null,
    onDeleteOccurrence: ((ResolvedOccurrence) -> Unit)? = null,
) {
    val isDark = isDarkSurfaceActive()
    val warnBg = if (isDark) WarningBgDark else WarningBgLight
    val warnFg = if (isDark) WarningFgDark else WarningFgLight

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Group header: Campus, time span, suggested wake time
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (group.hasOverlap) warnBg.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = if (group.hasOverlap) warnFg else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (showDateHeader) {
                                "${stringResource(group.date.weekday.shortLabelRes)} ${group.date.toShortDisplay()} • ${group.campusName}"
                            } else {
                                group.campusName
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (group.hasOverlap) {
                            StatusPill(
                                label = stringResource(R.string.badge_overlap),
                                containerColor = warnBg,
                                contentColor = warnFg,
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            R.string.schedule_group_summary,
                            group.occurrences.size,
                            group.firstStartTime,
                            group.lastEndTime,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = group.suggestedWakeTime,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (group.hasOverlap) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    group.overlaps.forEach { warning ->
                        WarningBanner(
                            text = stringResource(
                                R.string.schedule_overlap_warning,
                                warning.overlapMinutes,
                                warning.firstSubject,
                                warning.secondSubject,
                            ),
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                group.occurrences.forEachIndexed { index, occ ->
                    if (index > 0) {
                        val gap = group.gapsBetweenMinutes.getOrNull(index - 1) ?: 0
                        GapDividerRow(gapMinutes = gap)
                    }
                    OccurrenceRow(
                        occurrence = occ,
                        onEdit = onEditOccurrence?.let { cb -> { cb(occ) } },
                        onDelete = onDeleteOccurrence?.let { cb -> { cb(occ) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun GapDividerRow(gapMinutes: Int) {
    val isDark = isDarkSurfaceActive()
    val isOverlap = gapMinutes < 0
    val color = when {
        isOverlap && isDark -> WarningFgDark
        isOverlap -> WarningFgLight
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = color.copy(alpha = 0.25f),
        )
        Text(
            text = when {
                gapMinutes < 0 -> stringResource(R.string.badge_overlap) + " (${-gapMinutes}p)"
                gapMinutes == 0 -> stringResource(R.string.schedule_gap_back_to_back)
                else -> stringResource(R.string.schedule_gap_minutes, gapMinutes)
            },
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = color.copy(alpha = 0.25f),
        )
    }
}

@Composable
private fun OccurrenceRow(
    occurrence: ResolvedOccurrence,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val isDark = isDarkSurfaceActive()
    val accentColor = when {
        occurrence.source == OccurrenceSource.MAKEUP -> MaterialTheme.colorScheme.tertiary
        occurrence.sessionType == SessionType.LAB -> MaterialTheme.colorScheme.tertiary
        occurrence.sessionType == SessionType.SEMINAR -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.width(50.dp),
        ) {
            Text(
                text = occurrence.startTime,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = occurrence.endTime,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(accentColor),
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = occurrence.subject,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.schedule_room_prefix, occurrence.room),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (occurrence.source == OccurrenceSource.MAKEUP) {
                    StatusPill(
                        label = stringResource(R.string.badge_makeup),
                        containerColor = if (isDark) MakeupBgDark else MakeupBgLight,
                        contentColor = if (isDark) MakeupFgDark else MakeupFgLight,
                    )
                } else {
                    occurrence.weekRule?.let { rule ->
                        StatusPill(
                            label = stringResource(rule.shortLabelRes),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            if (occurrence.lecturer.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = occurrence.lecturer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (onEdit != null || onDelete != null) {
            Row {
                if (onEdit != null) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    @DrawableRes imageRes: Int,
    imageContentDescription: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null,
    actionTestTag: String = "empty_state_action_button",
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(imageRes)
    } else {
        null
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = imageRes,
                contentDescription = imageContentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .widthIn(max = 210.dp)
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large),
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(18.dp))
                FilledTonalButton(
                    onClick = onActionClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(actionTestTag),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (secondaryActionLabel != null && onSecondaryActionClick != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSecondaryActionClick,
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(
                        text = secondaryActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
