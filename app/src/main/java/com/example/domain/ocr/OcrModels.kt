package com.example.domain.ocr

import com.example.data.local.TimetableClassEntity
import com.example.ui.model.WeekRule
import java.util.UUID

data class OcrRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val centerX: Int get() = left + width / 2
    val centerY: Int get() = top + height / 2
}

data class OcrTextBlock(
    val text: String,
    val bounds: OcrRect,
)

/**
 * Pure Kotlin snapshot of OCR output (upright image coordinates), decoupled from ML Kit.
 */
data class OcrDocumentSnapshot(
    val imageWidth: Int,
    val imageHeight: Int,
    val blocks: List<OcrTextBlock>,
    val sourceRotationDegrees: Int = 0,
    val isIllustrativeDemo: Boolean = false,
    /** Candidate horizontal grid rules detected from the source image, in upright pixels. */
    val horizontalGridLines: List<Int> = emptyList(),
    /** Candidate vertical grid rules detected from the source image, in upright pixels. */
    val verticalGridLines: List<Int> = emptyList(),
)

data class PeriodTimeSlot(
    val periodNumber: Int,
    val startTime: String,
    val endTime: String,
)

enum class WeekParityTokenMode {
    /** Parse explicit Vietnamese/English words or configured regex tokens (default). */
    AUTO_LABELS,

    /** Match compact symbols/markers configured in odd/even patterns (e.g. "(L)", "(C)", "T.L"). */
    SYMBOL_BASED,

    /** Ignore parity tokens and default every imported draft to WEEKLY. */
    ALL_WEEKLY,
}

data class OcrGridConfig(
    val includeSunday: Boolean = true,
    val autoDetectHeaders: Boolean = true,
    /** Normalized grid body region (0f..1f) used as fallback when headers aren't found. */
    val gridLeftFraction: Float = 0.12f,
    val gridRightFraction: Float = 0.98f,
    val gridTopFraction: Float = 0.12f,
    val gridBottomFraction: Float = 0.95f,
    val rowCount: Int = 12,
    val periodSlots: List<PeriodTimeSlot> = defaultUnverifiedPeriodSlots(),
    val weekParityMode: WeekParityTokenMode = WeekParityTokenMode.AUTO_LABELS,
    val oddTokenPattern: String = "tuan le|tuần lẻ|\\ble\\b|\\blẻ\\b|\\bodd\\b|t\\.le|\\(l\\)",
    val evenTokenPattern: String = "tuan chan|tuần chẵn|\\bchan\\b|\\bchẵn\\b|\\beven\\b|t\\.chan|\\(c\\)",
    val defaultCampusId: Long? = null,
    val templateNote: String = "Cấu hình mẫu mặc định — chưa xác nhận với mẫu ảnh của trường",
) {
    val columnCount: Int get() = if (includeSunday) 7 else 6

    fun resolvePeriodRange(startPeriod: Int, endPeriod: Int): Pair<String, String>? {
        val from = minOf(startPeriod, endPeriod)
        val to = maxOf(startPeriod, endPeriod)
        val startSlot = periodSlots.firstOrNull { it.periodNumber == from } ?: return null
        val endSlot = periodSlots.firstOrNull { it.periodNumber == to } ?: return null
        return startSlot.startTime to endSlot.endTime
    }

    companion object {
        /**
         * Illustrative common Vietnamese university 50-min period schedule.
         * Explicitly NOT confirmed for any specific school — user can edit in UI.
         */
        fun defaultUnverifiedPeriodSlots(): List<PeriodTimeSlot> = listOf(
            PeriodTimeSlot(1, "07:00", "07:50"),
            PeriodTimeSlot(2, "07:55", "08:45"),
            PeriodTimeSlot(3, "08:50", "09:40"),
            PeriodTimeSlot(4, "09:50", "10:40"),
            PeriodTimeSlot(5, "10:45", "11:35"),
            PeriodTimeSlot(6, "12:30", "13:20"),
            PeriodTimeSlot(7, "13:25", "14:15"),
            PeriodTimeSlot(8, "14:20", "15:10"),
            PeriodTimeSlot(9, "15:20", "16:10"),
            PeriodTimeSlot(10, "16:15", "17:05"),
            PeriodTimeSlot(11, "17:30", "18:20"),
            PeriodTimeSlot(12, "18:25", "19:15"),
        )
    }
}

enum class OcrDraftWarning(val isBlocking: Boolean) {
    MISSING_SUBJECT(isBlocking = true),
    MISSING_WEEKDAY(isBlocking = true),
    MISSING_TIME(isBlocking = true),
    INVALID_TIME_ORDER(isBlocking = true),
    MISSING_CAMPUS(isBlocking = true),
    MISSING_ROOM(isBlocking = false),
    UNCERTAIN_WEEKDAY(isBlocking = false),
    UNCERTAIN_WEEK_RULE(isBlocking = false),
    UNVERIFIED_PERIOD_TABLE(isBlocking = false),
    OVERLAPS_EXISTING(isBlocking = false),
    OVERLAPS_IN_DRAFT(isBlocking = false),
}

data class OcrDraftClass(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val weekdayOrder: Int?,
    val periodStart: Int? = null,
    val periodEnd: Int? = null,
    val startTime: String = "",
    val endTime: String = "",
    val room: String = "",
    val campusId: Long? = null,
    val weekRule: WeekRule = WeekRule.WEEKLY,
    val rawText: String = "",
    val warnings: List<OcrDraftWarning> = emptyList(),
    val selected: Boolean = true,
    val isManualEntry: Boolean = false,
) {
    val hasBlockingErrors: Boolean
        get() = warnings.any { it.isBlocking }

    val hasAnyWarnings: Boolean
        get() = warnings.isNotEmpty()

    fun toEntityOrNull(): TimetableClassEntity? {
        val day = weekdayOrder ?: return null
        val cid = campusId ?: return null
        if (subject.isBlank() || hasBlockingErrors) return null
        return TimetableClassEntity(
            subject = subject.trim(),
            weekdayOrder = day,
            startTime = startTime.trim(),
            endTime = endTime.trim(),
            room = room.trim().ifBlank { "Chưa rõ" },
            lecturer = "",
            sessionType = if (rawText.contains("thuc hanh", ignoreCase = true) ||
                rawText.contains("thực hành", ignoreCase = true) ||
                rawText.contains("lab", ignoreCase = true)
            ) {
                "LAB"
            } else {
                "LECTURE"
            },
            weekRule = weekRule.name,
            campusId = cid,
            note = if (isManualEntry) "Nhập tay từ màn quét ảnh" else "Nhập từ OCR (đã xác nhận)",
        )
    }
}

enum class OcrParseStatus {
    SUCCESS,
    NO_TEXT,
    UNSUITABLE_LAYOUT,
    ERROR,
}

data class OcrParseResult(
    val status: OcrParseStatus,
    val drafts: List<OcrDraftClass> = emptyList(),
    val detectedWeekdayColumns: Map<Int, Int> = emptyMap(),
    val detectedPeriodRows: Map<Int, Int> = emptyMap(),
    val usedAutoHeaderDetection: Boolean = false,
    val message: String = "",
    val isUnverifiedTemplate: Boolean = true,
) {
    val selectedDrafts: List<OcrDraftClass>
        get() = drafts.filter { it.selected }

    val blockingErrorCount: Int
        get() = selectedDrafts.count { it.hasBlockingErrors }

    val overlapWarningCount: Int
        get() = selectedDrafts.count { draft ->
            OcrDraftWarning.OVERLAPS_EXISTING in draft.warnings ||
                OcrDraftWarning.OVERLAPS_IN_DRAFT in draft.warnings
        }

    val canConfirmImport: Boolean
        get() = selectedDrafts.isNotEmpty() && blockingErrorCount == 0
}
