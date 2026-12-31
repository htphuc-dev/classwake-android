package com.example.domain.ocr

import com.example.data.local.CampusEntity
import com.example.data.local.TimetableClassEntity
import com.example.data.util.parseMinutesOfDay
import com.example.ui.model.WeekRule
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Configurable timetable grid parser that converts pure [OcrDocumentSnapshot]
 * text + bounding boxes into unconfirmed [OcrDraftClass] entries.
 *
 * NOTE: No real university screenshot template has been confirmed yet.
 * Every grid rule, period table, and parity token pattern is configurable.
 */
object OcrGridParser {

    private data class WeekdayHeaderDetection(
        val columns: Map<Int, Int>,
        val blocks: Set<OcrTextBlock>,
        val top: Int,
        val bottom: Int,
    )

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val TIME_RANGE_REGEX = Regex(
        """(\d{1,2})\s*[:hH]\s*(\d{2})\s*(?:[-–—~]|->|→|➜|den|to)\s*(\d{1,2})\s*[:hH]\s*(\d{2})""",
    )
    private val TIME_TOKEN_REGEX = Regex("""(?<!\d)(\d{1,2})\s*[:hH.]\s*(\d{2})(?!\d)""")
    private val PERIOD_RANGE_REGEX = Regex(
        """(?:tiet|tiết|\bt)\s*\.?\s*(\d{1,2})(?:\s*(?:[-–—~,]|->|den|to)\s*(\d{1,2}))?""",
        RegexOption.IGNORE_CASE,
    )
    private val ROOM_REGEX = Regex(
        """(?:phong|phòng|\bp\.?\s*|lab\s*|giang\s*duong\s*|gd\s*)\s*([A-Za-z]{0,3}\d[A-Za-z0-9.\-_]{0,8})""",
        RegexOption.IGNORE_CASE,
    )
    private val BARE_ROOM_CODE_REGEX = Regex("""\b([A-FGHLP]{1,3}\s?-?\d{2,4}[A-Z]?)\b""")
    private val COMPACT_ROOM_ONLY_REGEX = Regex("""^[A-Z]{1,2}\d{3}[A-Z]?$""")
    private val COURSE_CODE_ONLY_REGEX = Regex("""^\(?[A-Z]{2,6}\d{2,6}[A-Z]?\)?$""", RegexOption.IGNORE_CASE)

    fun normalizeForMatch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun parse(
        snapshot: OcrDocumentSnapshot,
        config: OcrGridConfig,
        campuses: List<CampusEntity>,
        existingClasses: List<TimetableClassEntity>,
    ): OcrParseResult {
        val validBlocks = deduplicateBlocks(snapshot.blocks)
            .mapNotNull { block ->
                val cleaned = block.text.trim()
                if (cleaned.isEmpty()) null else block.copy(text = cleaned)
            }
        if (validBlocks.isEmpty() || snapshot.imageWidth <= 0 || snapshot.imageHeight <= 0) {
            return OcrParseResult(
                status = OcrParseStatus.NO_TEXT,
                message = "Không phát hiện chữ trong ảnh. Hãy thử ảnh rõ nét hơn, xoay đúng chiều hoặc nhập tay.",
            )
        }

        // Find a horizontally aligned weekday band anywhere in the upper part of the image.
        // Phone screenshots often include a browser/app toolbar above the actual timetable.
        val headerDetection = if (config.autoDetectHeaders) {
            detectWeekdayHeaderBand(validBlocks, snapshot.imageWidth, snapshot.imageHeight, config.includeSunday)
        } else {
            WeekdayHeaderDetection(emptyMap(), emptySet(), 0, 0)
        }
        val detectedColumns = headerDetection.columns
        val usedAutoHeaders = detectedColumns.size >= 2

        // The period labels at the far left should not be mistaken for weekday headers.
        val rowHeaderRight = (snapshot.imageWidth * 0.20f).toInt()
        val weekdayHeaderBlocks = if (usedAutoHeaders) headerDetection.blocks else emptySet()
        val detectedRows = detectPeriodRows(
            validBlocks.filterNot { it in weekdayHeaderBlocks },
            snapshot.imageWidth,
            snapshot.imageHeight,
            config.rowCount,
        )

        val headerBlockSet = buildSet {
            addAll(weekdayHeaderBlocks)
            validBlocks.forEach { block ->
                val isRepeatedWeekdayHeader = usedAutoHeaders &&
                    block.bounds.centerY > headerDetection.bottom &&
                    block.bounds.centerX >= snapshot.imageWidth * 0.08f &&
                    matchWeekdayHeader(block.text, config.includeSunday) != null
                val isPeriodHeader = detectedRows.isNotEmpty() &&
                    block.bounds.centerX <= rowHeaderRight &&
                    matchPeriodHeader(block.text, config.rowCount) != null
                val isCornerHeader = usedAutoHeaders &&
                    block.bounds.centerY <= headerDetection.bottom + 24 &&
                    isGenericTableHeader(block.text)
                if (isRepeatedWeekdayHeader || isPeriodHeader || isCornerHeader) {
                    add(block)
                }
            }
        }

        val bodyBlocks = validBlocks.filter { it !in headerBlockSet }
        if (bodyBlocks.isEmpty()) {
            return OcrParseResult(
                status = OcrParseStatus.UNSUITABLE_LAYOUT,
                detectedWeekdayColumns = detectedColumns,
                detectedPeriodRows = detectedRows,
                usedAutoHeaderDetection = usedAutoHeaders,
                message = "Chỉ thấy tiêu đề bảng, không tìm thấy ô môn học phù hợp. Bạn có thể chỉnh vùng lưới hoặc nhập tay.",
            )
        }

        // 3. Use header alignment to estimate the table's horizontal extent. Long grid rules
        // detected in the image can snap those extents to actual borders when they are nearby.
        val inferredHorizontalBounds = if (usedAutoHeaders) {
            inferColumnBounds(
                detectedColumns,
                snapshot.imageWidth,
                snapshot.verticalGridLines,
            )
        } else {
            null
        }

        // 4. Anchor the table body under the detected header, optionally snapped to its first rule.
        val bodyTop = if (weekdayHeaderBlocks.isNotEmpty()) {
            val headerBottom = headerDetection.bottom
            val nearbyRule = snapshot.horizontalGridLines
                .filter { it >= headerBottom - 3 && it <= headerBottom + snapshot.imageHeight * 0.10f }
                .minOrNull()
            (nearbyRule ?: headerBottom + 4) + if (nearbyRule != null) 2 else 0
        } else {
            (snapshot.imageHeight * config.gridTopFraction).toInt()
        }
        val bodyBottom = (snapshot.imageHeight * config.gridBottomFraction).toInt().coerceAtLeast(bodyTop + 10)
        val bodyLeft = inferredHorizontalBounds?.first ?: (snapshot.imageWidth * config.gridLeftFraction).toInt()
        val bodyRight = inferredHorizontalBounds?.second
            ?: (snapshot.imageWidth * config.gridRightFraction).toInt().coerceAtLeast(bodyLeft + 10)

        // 5. Keep blocks inside the inferred table rectangle; toolbar, profile, and browser text
        // outside the weekday columns will no longer become timetable drafts.
        val candidateBlocks = bodyBlocks.filter { block ->
            block.bounds.centerX in (bodyLeft - 16)..(bodyRight + 16) &&
                block.bounds.centerY in (bodyTop - 16)..(bodyBottom + 16)
        }

        if (candidateBlocks.isEmpty()) {
            return OcrParseResult(
                status = OcrParseStatus.UNSUITABLE_LAYOUT,
                detectedWeekdayColumns = detectedColumns,
                detectedPeriodRows = detectedRows,
                usedAutoHeaderDetection = usedAutoHeaders,
                message = "Bố cục ảnh không khớp với vùng lưới hiện tại. Hãy điều chỉnh biên lưới hoặc thêm môn thủ công.",
            )
        }

        // Assign each block to a column (weekday) and tentative row (period).
        data class MappedBlock(
            val block: OcrTextBlock,
            val weekdayOrder: Int?,
            val uncertainWeekday: Boolean,
            val periodRow: Int?,
        )

        val mapped = candidateBlocks.map { block ->
            val colResult = mapXToWeekday(
                centerX = block.bounds.centerX,
                detectedColumns = detectedColumns,
                usedAutoHeaders = usedAutoHeaders,
                bodyLeft = bodyLeft,
                bodyRight = bodyRight,
                config = config,
            )
            val row = mapYToPeriod(
                centerY = block.bounds.centerY,
                detectedRows = detectedRows,
                bodyTop = bodyTop,
                bodyBottom = bodyBottom,
                rowCount = config.rowCount,
            )
            MappedBlock(block, colResult.first, colResult.second, row)
        }

        // Cluster vertically close blocks in the same column into single class cards.
        val clusteredCells = mutableListOf<List<MappedBlock>>()
        val sortedMapped = mapped.sortedWith(
            compareBy<MappedBlock>({ it.weekdayOrder ?: 99 }, { it.block.bounds.top }, { it.block.bounds.left }),
        )
        val mergeThresholdPx = ((bodyBottom - bodyTop).toFloat() / config.rowCount.coerceAtLeast(1) * 0.95f)
            .toInt()
            .coerceIn(28, 120)

        sortedMapped.forEach { item ->
            val lastCluster = clusteredCells.lastOrNull()
            val lastItem = lastCluster?.lastOrNull()
            val canMerge = lastItem != null &&
                lastItem.weekdayOrder == item.weekdayOrder &&
                item.block.bounds.top - lastItem.block.bounds.bottom <= mergeThresholdPx &&
                !looksLikeNewSubjectStart(item.block.text, lastCluster.joinToString(" ") { it.block.text })

            if (canMerge) {
                clusteredCells[clusteredCells.lastIndex] = lastCluster + item
            } else {
                clusteredCells.add(listOf(item))
            }
        }

        // 6. Convert each cell cluster into one editable draft class entry.
        var explicitSignalCount = 0
        val drafts = clusteredCells.mapNotNull { cluster ->
            val combinedLines = cluster.map { it.block.text }.distinct()
            val rawText = combinedLines.joinToString("\n").trim()
            if (isNoiseOnly(rawText)) return@mapNotNull null

            val weekday = cluster.firstNotNullOfOrNull { it.weekdayOrder }
            val uncertainWeekday = cluster.any { it.uncertainWeekday }

            val extractedTime = extractTimeRange(rawText)
            val extractedPeriods = extractPeriodRange(rawText)
            val rowMin = cluster.mapNotNull { it.periodRow }.minOrNull()
            val rowMax = cluster.mapNotNull { it.periodRow }.maxOrNull()

            val periodStart = extractedPeriods?.first ?: rowMin
            val periodEnd = extractedPeriods?.second ?: rowMax ?: periodStart

            var usedPeriodTable = false
            val (startTime, endTime) = when {
                extractedTime != null -> extractedTime
                periodStart != null && periodEnd != null -> {
                    val mappedTimes = config.resolvePeriodRange(periodStart, periodEnd)
                    if (mappedTimes != null) {
                        usedPeriodTable = true
                        mappedTimes
                    } else {
                        "" to ""
                    }
                }
                else -> "" to ""
            }

            val room = extractRoom(rawText)
            if (extractedTime != null || extractedPeriods != null || room.isNotBlank()) {
                explicitSignalCount++
            }
            val parityResult = extractWeekRule(rawText, config)
            val campusId = inferCampusId(rawText, campuses, config.defaultCampusId)
            val subject = cleanSubjectName(rawText, room)

            val initialWarnings = mutableListOf<OcrDraftWarning>()
            if (uncertainWeekday) initialWarnings.add(OcrDraftWarning.UNCERTAIN_WEEKDAY)
            if (parityResult.second) initialWarnings.add(OcrDraftWarning.UNCERTAIN_WEEK_RULE)
            if (usedPeriodTable) initialWarnings.add(OcrDraftWarning.UNVERIFIED_PERIOD_TABLE)

            OcrDraftClass(
                subject = subject,
                weekdayOrder = weekday,
                periodStart = periodStart,
                periodEnd = periodEnd,
                startTime = startTime,
                endTime = endTime,
                room = room,
                campusId = campusId,
                weekRule = parityResult.first,
                rawText = rawText,
                warnings = initialWarnings,
                selected = true,
            )
        }.distinctBy { draft ->
            listOf(
                draft.weekdayOrder,
                normalizeForMatch(draft.subject),
                draft.startTime,
                draft.endTime,
                normalizeForMatch(draft.room),
            ).joinToString("|")
        }

        // Guard against random photos containing unrelated text (no headers, no explicit time/period/room signals).
        val hasAnyTimetableSignal = usedAutoHeaders ||
            detectedRows.isNotEmpty() ||
            explicitSignalCount > 0

        if (drafts.isEmpty() || !hasAnyTimetableSignal) {
            return OcrParseResult(
                status = OcrParseStatus.UNSUITABLE_LAYOUT,
                detectedWeekdayColumns = detectedColumns,
                detectedPeriodRows = detectedRows,
                usedAutoHeaderDetection = usedAutoHeaders,
                message = "Ảnh có chữ nhưng không giống bảng thời khóa biểu. Hãy thử ảnh rõ bảng hơn, chỉnh cấu hình lưới hoặc nhập tay.",
            )
        }

        val validated = validateDrafts(drafts, existingClasses)
        val statusMsg = buildString {
            append("Đã trích xuất ${validated.size} mục bản nháp")
            if (usedAutoHeaders) {
                append(" (nhận dạng ${detectedColumns.size} cột thứ).")
            } else {
                append(" (dùng vùng lưới cấu hình thủ công).")
            }
            append(" Chưa lưu vào lịch — vui lòng kiểm tra và xác nhận.")
        }

        return OcrParseResult(
            status = OcrParseStatus.SUCCESS,
            drafts = validated,
            detectedWeekdayColumns = detectedColumns,
            detectedPeriodRows = detectedRows,
            usedAutoHeaderDetection = usedAutoHeaders,
            message = statusMsg,
            isUnverifiedTemplate = true,
        )
    }

    /**
     * Re-evaluates blocking errors and warnings (including overlaps against existing Room
     * schedule and among selected drafts, respecting odd/even parity rules).
     */
    fun validateDrafts(
        drafts: List<OcrDraftClass>,
        existingClasses: List<TimetableClassEntity>,
    ): List<OcrDraftClass> {
        return drafts.mapIndexed { idx, draft ->
            val warnings = linkedSetOf<OcrDraftWarning>()

            // Preserve parser uncertainty flags that can't be re-derived purely from fields.
            if (OcrDraftWarning.UNCERTAIN_WEEKDAY in draft.warnings && draft.weekdayOrder != null) {
                warnings.add(OcrDraftWarning.UNCERTAIN_WEEKDAY)
            }
            if (OcrDraftWarning.UNCERTAIN_WEEK_RULE in draft.warnings) {
                warnings.add(OcrDraftWarning.UNCERTAIN_WEEK_RULE)
            }
            if (OcrDraftWarning.UNVERIFIED_PERIOD_TABLE in draft.warnings && draft.periodStart != null) {
                warnings.add(OcrDraftWarning.UNVERIFIED_PERIOD_TABLE)
            }

            if (draft.subject.isBlank()) warnings.add(OcrDraftWarning.MISSING_SUBJECT)
            if (draft.weekdayOrder == null || draft.weekdayOrder !in 0..6) {
                warnings.add(OcrDraftWarning.MISSING_WEEKDAY)
            }
            if (draft.room.isBlank()) warnings.add(OcrDraftWarning.MISSING_ROOM)
            if (draft.campusId == null) warnings.add(OcrDraftWarning.MISSING_CAMPUS)

            val startMin = parseMinutesOfDay(draft.startTime)
            val endMin = parseMinutesOfDay(draft.endTime)
            when {
                startMin == null || endMin == null -> warnings.add(OcrDraftWarning.MISSING_TIME)
                endMin <= startMin -> warnings.add(OcrDraftWarning.INVALID_TIME_ORDER)
            }

            if (draft.selected && draft.weekdayOrder != null && startMin != null && endMin != null && endMin > startMin) {
                val overlapsExisting = existingClasses.any { existing ->
                    existing.weekdayOrder == draft.weekdayOrder &&
                        weekRulesCanOverlap(draft.weekRule, WeekRule.fromName(existing.weekRule)) &&
                        rangesOverlap(
                            startMin,
                            endMin,
                            parseMinutesOfDay(existing.startTime) ?: return@any false,
                            parseMinutesOfDay(existing.endTime) ?: return@any false,
                        )
                }
                if (overlapsExisting) warnings.add(OcrDraftWarning.OVERLAPS_EXISTING)

                val overlapsDraft = drafts.withIndex().any { (otherIdx, other) ->
                    if (otherIdx == idx || !other.selected || other.weekdayOrder != draft.weekdayOrder) return@any false
                    if (!weekRulesCanOverlap(draft.weekRule, other.weekRule)) return@any false
                    val oStart = parseMinutesOfDay(other.startTime) ?: return@any false
                    val oEnd = parseMinutesOfDay(other.endTime) ?: return@any false
                    oEnd > oStart && rangesOverlap(startMin, endMin, oStart, oEnd)
                }
                if (overlapsDraft) warnings.add(OcrDraftWarning.OVERLAPS_IN_DRAFT)
            }

            draft.copy(warnings = warnings.toList())
        }
    }

    fun weekRulesCanOverlap(a: WeekRule, b: WeekRule): Boolean {
        if (a == WeekRule.WEEKLY || b == WeekRule.WEEKLY) return true
        return a == b
    }

    private fun rangesOverlap(aStart: Int, aEnd: Int, bStart: Int, bEnd: Int): Boolean =
        aStart < bEnd && bStart < aEnd

    internal fun detectWeekdayHeaders(
        blocks: List<OcrTextBlock>,
        imageWidth: Int,
        imageHeight: Int,
        includeSunday: Boolean,
    ): Map<Int, Int> = detectWeekdayHeaderBand(blocks, imageWidth, imageHeight, includeSunday).columns

    private fun detectWeekdayHeaderBand(
        blocks: List<OcrTextBlock>,
        imageWidth: Int,
        imageHeight: Int,
        includeSunday: Boolean,
    ): WeekdayHeaderDetection {
        val maxHeaderY = (imageHeight * 0.70f).toInt()
        val minHeaderX = (imageWidth * 0.08f).toInt()
        val tolerance = maxOf(16, (imageHeight * 0.025f).toInt())
        val candidates = blocks.mapNotNull { block ->
            val day = matchWeekdayHeader(block.text, includeSunday) ?: return@mapNotNull null
            if (block.bounds.centerY > maxHeaderY || block.bounds.centerX < minHeaderX) return@mapNotNull null
            block to day
        }.sortedBy { it.first.bounds.centerY }

        val band = candidates.map { (anchor, _) ->
            candidates.filter { (block, _) -> abs(block.bounds.centerY - anchor.bounds.centerY) <= tolerance }
                .distinctBy { it.second }
                .let { matching -> anchor to matching }
        }.maxWithOrNull(
            compareBy<Pair<OcrTextBlock, List<Pair<OcrTextBlock, Int>>>> { it.second.size }
                .thenBy { -it.first.bounds.centerY },
        ) ?: return WeekdayHeaderDetection(emptyMap(), emptySet(), 0, 0)

        if (band.second.size < 2) return WeekdayHeaderDetection(emptyMap(), emptySet(), 0, 0)
        val selectedBlocks = band.second.map { it.first }
        val centerY = selectedBlocks.map { it.bounds.centerY }.sorted()[selectedBlocks.size / 2]
        val alignedBlocks = candidates
            .filter { (block, _) -> abs(block.bounds.centerY - centerY) <= tolerance }
            .map { it.first }
            .toSet()
        val columns = candidates
            .filter { (block, _) -> block in alignedBlocks }
            .groupBy { it.second }
            .mapValues { (_, entries) -> entries.minBy { abs(it.first.bounds.centerY - centerY) }.first.bounds.centerX }

        return WeekdayHeaderDetection(
            columns = columns,
            blocks = alignedBlocks,
            top = alignedBlocks.minOf { it.bounds.top },
            bottom = alignedBlocks.maxOf { it.bounds.bottom },
        )
    }

    private fun inferColumnBounds(
        columns: Map<Int, Int>,
        imageWidth: Int,
        verticalGridLines: List<Int>,
    ): Pair<Int, Int>? {
        val points = columns.entries.sortedBy { it.key }
        if (points.size < 2) return null
        val steps = points.zipWithNext().mapNotNull { (left, right) ->
            val dayDelta = right.key - left.key
            if (dayDelta <= 0) null else (right.value - left.value).toFloat() / dayDelta
        }.filter { it > 0f }
        if (steps.isEmpty()) return null
        val step = steps.sorted()[steps.size / 2]
        val offsets = points.map { it.value - it.key * step }.sorted()
        val offset = offsets[offsets.size / 2]
        // Bound the detected weekday span itself. Some school portals show only weekdays even
        // when the app supports Sunday, so extending by `columnCount` would admit site chrome.
        val firstDay = points.first().key
        val lastDay = points.last().key
        val expectedLeft = (offset + (firstDay - 0.52f) * step).toInt()
        val expectedRight = (offset + (lastDay + 0.52f) * step).toInt()
        val leftRule = verticalGridLines.minByOrNull { abs(it - expectedLeft) }
            ?.takeIf { abs(it - expectedLeft) <= step * 0.30f }
        val rightRule = verticalGridLines.minByOrNull { abs(it - expectedRight) }
            ?.takeIf { abs(it - expectedRight) <= step * 0.30f }
        val left = (leftRule ?: expectedLeft).coerceIn(0, (imageWidth - 1).coerceAtLeast(0))
        val right = (rightRule ?: expectedRight).coerceIn(left + 1, imageWidth)
        return left to right
    }

    private fun deduplicateBlocks(blocks: List<OcrTextBlock>): List<OcrTextBlock> {
        val unique = mutableListOf<OcrTextBlock>()
        blocks.forEach { candidate ->
            val normalized = normalizeForMatch(candidate.text)
            val duplicateIndex = unique.indexOfFirst { current ->
                if (normalizeForMatch(current.text) != normalized) return@indexOfFirst false
                val overlapWidth = (minOf(current.bounds.right, candidate.bounds.right) -
                    maxOf(current.bounds.left, candidate.bounds.left)).coerceAtLeast(0)
                val overlapHeight = (minOf(current.bounds.bottom, candidate.bounds.bottom) -
                    maxOf(current.bounds.top, candidate.bounds.top)).coerceAtLeast(0)
                val smallerArea = minOf(current.bounds.width * current.bounds.height, candidate.bounds.width * candidate.bounds.height)
                smallerArea > 0 && overlapWidth * overlapHeight >= smallerArea * 0.55f
            }
            if (duplicateIndex < 0) unique.add(candidate)
        }
        return unique
    }

    internal fun detectPeriodRows(
        blocks: List<OcrTextBlock>,
        imageWidth: Int,
        imageHeight: Int,
        maxPeriod: Int,
    ): Map<Int, Int> {
        val maxHeaderX = (imageWidth * 0.20f).toInt()
        val minHeaderY = (imageHeight * 0.10f).toInt()
        val found = mutableMapOf<Int, Int>()
        blocks
            .filter { it.bounds.centerX <= maxHeaderX && it.bounds.centerY >= minHeaderY }
            .forEach { block ->
                val period = matchPeriodHeader(block.text, maxPeriod)
                if (period != null && period !in found) {
                    found[period] = block.bounds.centerY
                }
            }
        return found
    }

    internal fun matchWeekdayHeader(raw: String, includeSunday: Boolean): Int? {
        val n = normalizeForMatch(raw)
            .replace(Regex("\\s*\\(?\\s*\\d{1,2}[./-]\\d{1,2}(?:[./-]\\d{2,4})?\\s*\\)?$"), "")
            .trim()
        if (n.length > 16) return null
        return when {
            n in setOf("t2", "thu 2", "thu hai", "mon", "monday", "2") -> 0
            n in setOf("t3", "thu 3", "thu ba", "tue", "tuesday", "3") -> 1
            n in setOf("t4", "thu 4", "thu tu", "wed", "wednesday", "4") -> 2
            n in setOf("t5", "thu 5", "thu nam", "thu", "thursday", "5") -> 3
            n in setOf("t6", "thu 6", "thu sau", "fri", "friday", "6") -> 4
            n in setOf("t7", "thu 7", "thu bay", "sat", "saturday", "7") -> 5
            includeSunday && n in setOf("cn", "chu nhat", "sun", "sunday") -> 6
            else -> null
        }
    }

    private fun isGenericTableHeader(raw: String): Boolean {
        val n = normalizeForMatch(raw)
        return n in setOf("tiet", "gio", "ca", "thu", "tiet/thu", "buoi", "thoi khoa bieu", "tkb")
    }

    private fun matchPeriodHeader(raw: String, maxPeriod: Int): Int? {
        val n = normalizeForMatch(raw)
        val m = Regex("""^(?:tiet|t)?\s*\.?\s*(\d{1,2})$""").matchEntire(n) ?: return null
        val p = m.groupValues[1].toIntOrNull() ?: return null
        return if (p in 1..maxPeriod) p else null
    }

    private fun mapXToWeekday(
        centerX: Int,
        detectedColumns: Map<Int, Int>,
        usedAutoHeaders: Boolean,
        bodyLeft: Int,
        bodyRight: Int,
        config: OcrGridConfig,
    ): Pair<Int?, Boolean> {
        if (usedAutoHeaders && detectedColumns.isNotEmpty()) {
            val closest = detectedColumns.minByOrNull { abs(it.value - centerX) } ?: return null to true
            val ordered = detectedColumns.entries.sortedBy { it.key }
            val columnStep = ordered.zipWithNext().mapNotNull { (left, right) ->
                val dayDelta = right.key - left.key
                if (dayDelta <= 0) null else (right.value - left.value).toFloat() / dayDelta
            }.filter { it > 0f }.sorted().let { steps ->
                steps.getOrNull(steps.size / 2)
            } ?: run {
                (bodyRight - bodyLeft).toFloat() / config.columnCount.coerceAtLeast(1)
            }
            val distance = abs(closest.value - centerX)
            // Text centered near the boundary between two days is retained in the draft,
            // but explicitly marked so it is reviewed before import.
            val uncertain = distance > columnStep * 0.42f
            return closest.key to uncertain
        }

        val width = (bodyRight - bodyLeft).coerceAtLeast(1)
        val normalized = ((centerX - bodyLeft).toFloat() / width).coerceIn(0f, 0.9999f)
        val colIdx = (normalized * config.columnCount).toInt().coerceIn(0, config.columnCount - 1)
        return colIdx to true // fallback mapping marked uncertain so user double-checks
    }

    private fun mapYToPeriod(
        centerY: Int,
        detectedRows: Map<Int, Int>,
        bodyTop: Int,
        bodyBottom: Int,
        rowCount: Int,
    ): Int? {
        if (detectedRows.isNotEmpty()) {
            return detectedRows.minByOrNull { abs(it.value - centerY) }?.key
        }
        val height = (bodyBottom - bodyTop).coerceAtLeast(1)
        if (centerY < bodyTop || centerY > bodyBottom) return null
        val fraction = (centerY - bodyTop).toFloat() / height
        return ((fraction * rowCount).toInt() + 1).coerceIn(1, rowCount)
    }

    internal fun extractTimeRange(raw: String): Pair<String, String>? {
        val normalized = normalizeForMatch(raw)
        val range = TIME_RANGE_REGEX.find(normalized)
        val (h1, m1, h2, m2) = if (range != null) {
            listOf(
                range.groupValues[1].toIntOrNull(),
                range.groupValues[2].toIntOrNull(),
                range.groupValues[3].toIntOrNull(),
                range.groupValues[4].toIntOrNull(),
            )
        } else {
            val tokens = TIME_TOKEN_REGEX.findAll(normalized).take(2).map { match ->
                match.groupValues[1].toIntOrNull() to match.groupValues[2].toIntOrNull()
            }.toList()
            if (tokens.size != 2) return null
            listOf(tokens[0].first, tokens[0].second, tokens[1].first, tokens[1].second)
        }
        if (h1 == null || m1 == null || h2 == null || m2 == null) return null
        if (h1 !in 0..23 || m1 !in 0..59 || h2 !in 0..23 || m2 !in 0..59) return null
        val start = String.format(Locale.US, "%02d:%02d", h1, m1)
        val end = String.format(Locale.US, "%02d:%02d", h2, m2)
        return start to end
    }

    internal fun extractPeriodRange(raw: String): Pair<Int, Int>? {
        val normalized = normalizeForMatch(raw)
        val m = PERIOD_RANGE_REGEX.find(normalized) ?: return null
        val p1 = m.groupValues[1].toIntOrNull() ?: return null
        val p2 = m.groupValues[2].toIntOrNull() ?: p1
        if (p1 !in 1..16 || p2 !in 1..16) return null
        return minOf(p1, p2) to maxOf(p1, p2)
    }

    internal fun extractRoom(raw: String): String {
        val lines = raw.lines()
        for (line in lines) {
            val norm = normalizeForMatch(line)
            ROOM_REGEX.find(norm)?.let { match ->
                val code = match.groupValues[1].uppercase(Locale.ROOT).replace(" ", "")
                return if (norm.contains("lab") && !code.startsWith("LAB")) "Lab $code" else code
            }
            val upperTrim = line.trim().uppercase(Locale.ROOT)
            if (COMPACT_ROOM_ONLY_REGEX.matches(upperTrim)) return upperTrim
        }
        BARE_ROOM_CODE_REGEX.find(raw.uppercase(Locale.ROOT))?.let {
            return it.groupValues[1].replace(" ", "")
        }
        return ""
    }

    internal fun extractWeekRule(raw: String, config: OcrGridConfig): Pair<WeekRule, Boolean> {
        if (config.weekParityMode == WeekParityTokenMode.ALL_WEEKLY) {
            return WeekRule.WEEKLY to false
        }
        val normalized = normalizeForMatch(raw)
        val oddRegex = runCatching { Regex(config.oddTokenPattern, RegexOption.IGNORE_CASE) }.getOrNull()
        val evenRegex = runCatching { Regex(config.evenTokenPattern, RegexOption.IGNORE_CASE) }.getOrNull()

        val matchesOdd = when (config.weekParityMode) {
            WeekParityTokenMode.AUTO_LABELS -> oddRegex?.containsMatchIn(normalized) == true ||
                oddRegex?.containsMatchIn(raw) == true
            WeekParityTokenMode.SYMBOL_BASED -> oddRegex?.containsMatchIn(raw) == true ||
                raw.contains("(L)", ignoreCase = false)
            WeekParityTokenMode.ALL_WEEKLY -> false
        }
        val matchesEven = when (config.weekParityMode) {
            WeekParityTokenMode.AUTO_LABELS -> evenRegex?.containsMatchIn(normalized) == true ||
                evenRegex?.containsMatchIn(raw) == true
            WeekParityTokenMode.SYMBOL_BASED -> evenRegex?.containsMatchIn(raw) == true ||
                raw.contains("(C)", ignoreCase = false)
            WeekParityTokenMode.ALL_WEEKLY -> false
        }

        return when {
            matchesOdd && matchesEven -> WeekRule.WEEKLY to true // conflicting markers
            matchesOdd -> WeekRule.ODD to false
            matchesEven -> WeekRule.EVEN to false
            else -> WeekRule.WEEKLY to false
        }
    }

    private fun inferCampusId(
        raw: String,
        campuses: List<CampusEntity>,
        defaultCampusId: Long?,
    ): Long? {
        if (campuses.isEmpty()) return null
        val norm = normalizeForMatch(raw)
        campuses.forEach { campus ->
            val campusNorm = normalizeForMatch(campus.name)
            if (campusNorm.isNotBlank() && norm.contains(campusNorm)) {
                return campus.id
            }
            val digit = Regex("""\d+""").find(campusNorm)?.value
            if (digit != null && (norm.contains("cs$digit") || norm.contains("cs $digit") || norm.contains("co so $digit"))) {
                return campus.id
            }
        }
        if (norm.contains("cs1") || norm.contains("co so chinh")) {
            return campuses.firstOrNull()?.id
        }
        if (defaultCampusId != null && campuses.any { it.id == defaultCampusId }) {
            return defaultCampusId
        }
        return if (campuses.size == 1) campuses.first().id else null
    }

    private fun cleanSubjectName(raw: String, room: String): String {
        val joined = raw.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterNot { line -> isScheduleMetadataLine(line, room) }
            .joinToString(" ")
        return joined
            .replace(TIME_RANGE_REGEX, "")
            .replace(PERIOD_RANGE_REGEX, "")
            .replace(Regex("""\(\s*[lLcC]\s*\)"""), "")
            .replace(Regex("""\b(?:tuan le|tuan chan|tuần lẻ|tuần chẵn|odd|even)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim(' ', '-', '•', ',', ';', ':', '|')
    }

    private fun looksLikeNewSubjectStart(nextText: String, existingClusterText: String): Boolean {
        val existingHasScheduleDetail = TIME_RANGE_REGEX.containsMatchIn(normalizeForMatch(existingClusterText)) ||
            PERIOD_RANGE_REGEX.containsMatchIn(normalizeForMatch(existingClusterText)) ||
            extractRoom(existingClusterText).isNotBlank()
        val firstLine = nextText.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val normalized = normalizeForMatch(firstLine)
        // OCR often returns room and week labels as separate blocks below the subject.
        val metadataOnly = TIME_RANGE_REGEX.matches(normalized) ||
            PERIOD_RANGE_REGEX.matches(normalized) ||
            ROOM_REGEX.containsMatchIn(normalized) ||
            extractRoom(firstLine).isNotBlank() ||
            COMPACT_ROOM_ONLY_REGEX.matches(firstLine.uppercase(Locale.ROOT)) ||
            COURSE_CODE_ONLY_REGEX.matches(firstLine) ||
            normalized.startsWith("nhom:") ||
            normalized.startsWith("nhom ") ||
            normalized.startsWith("gv:") ||
            normalized.startsWith("gv ") ||
            normalized.startsWith("giang vien ") ||
            normalized.startsWith("lop ") ||
            normalized.startsWith("ma lop ") ||
            normalized.startsWith("ma hoc phan ") ||
            normalized.startsWith("co so ") ||
            normalized in setOf("tuan le", "tuan chan", "le", "chan", "odd", "even", "(l)", "(c)")
        return existingHasScheduleDetail && firstLine.length >= 6 && !metadataOnly
    }

    private fun isScheduleMetadataLine(line: String, room: String): Boolean {
        val normalized = normalizeForMatch(line)
        val compact = normalized.replace(" ", "")
        val roomCompact = room.lowercase(Locale.ROOT).replace(" ", "")
        return TIME_RANGE_REGEX.containsMatchIn(normalized) ||
            PERIOD_RANGE_REGEX.matches(normalized) ||
            extractRoom(line).isNotBlank() ||
            (roomCompact.isNotBlank() && compact == roomCompact) ||
            normalized.startsWith("phong ") ||
            normalized.startsWith("p.") ||
            COURSE_CODE_ONLY_REGEX.matches(line) ||
            normalized.startsWith("nhom:") ||
            normalized.startsWith("nhom ") ||
            normalized.startsWith("gv:") ||
            normalized.startsWith("gv ") ||
            normalized.startsWith("giang vien ") ||
            normalized.startsWith("lop ") ||
            normalized.startsWith("ma lop ") ||
            normalized.startsWith("ma hoc phan ") ||
            normalized.startsWith("co so ") ||
            normalized in setOf("tuan le", "tuan chan", "le", "chan", "odd", "even", "(l)", "(c)")
    }
    private fun isNoiseOnly(raw: String): Boolean {
        val stripped = raw.replace(Regex("[^\\p{L}\\p{N}]"), "")
        return stripped.length < 2
    }

    /**
     * Illustrative synthetic OCR snapshot for previewing and verifying the grid parser
     * before a real school timetable screenshot is available.
     * Clearly flagged with `isIllustrativeDemo = true`.
     */
    fun buildDemoSnapshotForTesting(): OcrDocumentSnapshot {
        val blocks = listOf(
            // Header row
            OcrTextBlock("Tiết", OcrRect(20, 40, 100, 85)),
            OcrTextBlock("T2", OcrRect(160, 40, 260, 85)),
            OcrTextBlock("T3", OcrRect(320, 40, 420, 85)),
            OcrTextBlock("T4", OcrRect(480, 40, 580, 85)),
            OcrTextBlock("T5", OcrRect(640, 40, 740, 85)),
            OcrTextBlock("T6", OcrRect(800, 40, 900, 85)),
            // Period column
            OcrTextBlock("T1", OcrRect(20, 130, 90, 170)),
            OcrTextBlock("T2", OcrRect(20, 200, 90, 240)),
            OcrTextBlock("T3", OcrRect(20, 270, 90, 310)),
            OcrTextBlock("T4", OcrRect(20, 340, 90, 380)),
            OcrTextBlock("T6", OcrRect(20, 490, 90, 530)),
            // Monday: regular weekly class with period range & room
            OcrTextBlock("Lập trình Android\nTiết 1-3\nP.A302 • CS1", OcrRect(135, 130, 285, 290)),
            // Tuesday: odd week class
            OcrTextBlock("Xác suất thống kê\n08:00-10:00\nP.C201 • Tuần lẻ", OcrRect(295, 200, 445, 340)),
            // Wednesday: even week class with missing room to demonstrate warning badge
            OcrTextBlock("Tiếng Anh chuyên ngành\nTiết 2-4\nTuần chẵn", OcrRect(455, 200, 605, 355)),
            // Friday: afternoon class at campus 2
            OcrTextBlock("Thực hành Lab UI\n13:30-16:00\nLab 204 • CS2", OcrRect(775, 485, 925, 620)),
        )
        return OcrDocumentSnapshot(
            imageWidth = 1000,
            imageHeight = 760,
            blocks = blocks,
            sourceRotationDegrees = 0,
            isIllustrativeDemo = true,
        )
    }
}
