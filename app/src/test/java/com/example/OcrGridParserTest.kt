package com.example

import com.example.data.local.CampusEntity
import com.example.data.local.TimetableClassEntity
import com.example.domain.ocr.OcrDocumentSnapshot
import com.example.domain.ocr.OcrDraftClass
import com.example.domain.ocr.OcrDraftWarning
import com.example.domain.ocr.OcrGridConfig
import com.example.domain.ocr.OcrGridParser
import com.example.domain.ocr.OcrParseStatus
import com.example.domain.ocr.OcrRect
import com.example.domain.ocr.OcrTextBlock
import com.example.domain.ocr.PeriodTimeSlot
import com.example.domain.ocr.WeekParityTokenMode
import com.example.ui.model.WeekRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrGridParserTest {

    private val campus1 = CampusEntity(id = 1, name = "Cơ sở chính", commuteMinutes = 20)
    private val campus2 = CampusEntity(id = 2, name = "Cơ sở 2", commuteMinutes = 35)
    private val campuses = listOf(campus1, campus2)

    @Test
    fun `demo snapshot parses weekday headers period labels room campus and parity accurately`() {
        val snapshot = OcrGridParser.buildDemoSnapshotForTesting()
        val config = OcrGridConfig(defaultCampusId = campus1.id)

        val result = OcrGridParser.parse(
            snapshot = snapshot,
            config = config,
            campuses = campuses,
            existingClasses = emptyList(),
        )

        assertEquals(OcrParseStatus.SUCCESS, result.status)
        assertTrue(result.usedAutoHeaderDetection)
        assertTrue(result.isUnverifiedTemplate)
        assertEquals(4, result.drafts.size)

        // Monday class: mapped via period table T1-T3
        val mon = result.drafts.first { it.weekdayOrder == 0 }
        assertTrue(mon.subject.contains("Lập trình Android"))
        assertEquals("07:00", mon.startTime)
        assertEquals("09:40", mon.endTime)
        assertEquals("A302", mon.room)
        assertEquals(campus1.id, mon.campusId)
        assertEquals(WeekRule.WEEKLY, mon.weekRule)
        assertTrue(OcrDraftWarning.UNVERIFIED_PERIOD_TABLE in mon.warnings)

        // Tuesday class: explicit time & odd week
        val tue = result.drafts.first { it.weekdayOrder == 1 }
        assertEquals("08:00", tue.startTime)
        assertEquals("10:00", tue.endTime)
        assertEquals("C201", tue.room)
        assertEquals(WeekRule.ODD, tue.weekRule)

        // Wednesday class: missing room warning & even week
        val wed = result.drafts.first { it.weekdayOrder == 2 }
        assertEquals(WeekRule.EVEN, wed.weekRule)
        assertTrue(OcrDraftWarning.MISSING_ROOM in wed.warnings)
        assertFalse(wed.hasBlockingErrors)

        // Friday class: campus 2 inferred from CS2
        val fri = result.drafts.first { it.weekdayOrder == 4 }
        assertEquals(campus2.id, fri.campusId)
        assertEquals("13:30", fri.startTime)
        assertEquals("16:00", fri.endTime)
        assertTrue(fri.room.contains("204"))
    }

    @Test
    fun `fallback normalized grid bounds map weekday when headers are missing and flag uncertainty`() {
        val snapshot = OcrDocumentSnapshot(
            imageWidth = 1000,
            imageHeight = 1000,
            blocks = listOf(
                // Right in column 0 (Monday) of 6-column grid [100..900]
                OcrTextBlock("Toán cao cấp\n07:30-09:00\nP.B102", OcrRect(120, 200, 220, 300)),
                // Right in column 2 (Wednesday) of 6-column grid [100..900]
                OcrTextBlock("Mạng máy tính\n09:30-11:00\nP.B204", OcrRect(380, 200, 480, 300)),
            ),
        )
        val config = OcrGridConfig(
            includeSunday = false,
            autoDetectHeaders = false,
            gridLeftFraction = 0.1f,
            gridRightFraction = 0.9f,
            gridTopFraction = 0.1f,
            gridBottomFraction = 0.9f,
            defaultCampusId = campus1.id,
        )

        val result = OcrGridParser.parse(snapshot, config, campuses, emptyList())
        assertEquals(OcrParseStatus.SUCCESS, result.status)
        assertFalse(result.usedAutoHeaderDetection)
        assertEquals(2, result.drafts.size)
        assertEquals(0, result.drafts[0].weekdayOrder)
        assertTrue(OcrDraftWarning.UNCERTAIN_WEEKDAY in result.drafts[0].warnings)
        assertEquals(2, result.drafts[1].weekdayOrder)
    }

    @Test
    fun `custom period table overrides default start and end times`() {
        val customSlots = listOf(
            PeriodTimeSlot(1, "07:15", "08:05"),
            PeriodTimeSlot(2, "08:10", "09:00"),
            PeriodTimeSlot(3, "09:10", "10:00"),
        )
        val snapshot = OcrDocumentSnapshot(
            imageWidth = 1000,
            imageHeight = 600,
            blocks = listOf(
                OcrTextBlock("T2", OcrRect(150, 20, 250, 60)),
                OcrTextBlock("T3", OcrRect(350, 20, 450, 60)),
                OcrTextBlock("Cơ sở dữ liệu\nTiết 1-3\nP.A101", OcrRect(130, 120, 270, 260)),
            ),
        )
        val config = OcrGridConfig(
            periodSlots = customSlots,
            defaultCampusId = campus1.id,
        )

        val result = OcrGridParser.parse(snapshot, config, campuses, emptyList())
        assertEquals(OcrParseStatus.SUCCESS, result.status)
        val draft = result.drafts.single()
        assertEquals("07:15", draft.startTime)
        assertEquals("10:00", draft.endTime)
    }

    @Test
    fun `week parity modes support labels symbols all weekly and conflicting tokens`() {
        val autoConfig = OcrGridConfig(weekParityMode = WeekParityTokenMode.AUTO_LABELS)
        assertEquals(WeekRule.ODD to false, OcrGridParser.extractWeekRule("Tuần lẻ", autoConfig))
        assertEquals(WeekRule.EVEN to false, OcrGridParser.extractWeekRule("Tuan chan", autoConfig))
        assertEquals(WeekRule.ODD to false, OcrGridParser.extractWeekRule("ODD week", autoConfig))
        assertEquals(WeekRule.WEEKLY to true, OcrGridParser.extractWeekRule("Tuần lẻ và tuần chẵn", autoConfig))

        val symbolConfig = OcrGridConfig(weekParityMode = WeekParityTokenMode.SYMBOL_BASED)
        assertEquals(WeekRule.ODD to false, OcrGridParser.extractWeekRule("Vật lý (L)", symbolConfig))
        assertEquals(WeekRule.EVEN to false, OcrGridParser.extractWeekRule("Hóa học (C)", symbolConfig))

        val weeklyOnlyConfig = OcrGridConfig(weekParityMode = WeekParityTokenMode.ALL_WEEKLY)
        assertEquals(WeekRule.WEEKLY to false, OcrGridParser.extractWeekRule("Tuần lẻ", weeklyOnlyConfig))
    }

    @Test
    fun `missing required fields block confirmation and prevent entity conversion`() {
        val drafts = listOf(
            OcrDraftClass(
                subject = "",
                weekdayOrder = null,
                startTime = "10:00",
                endTime = "09:00", // invalid order
                room = "",
                campusId = null,
                selected = true,
            ),
        )
        val validated = OcrGridParser.validateDrafts(drafts, emptyList())
        val item = validated.single()

        assertTrue(OcrDraftWarning.MISSING_SUBJECT in item.warnings)
        assertTrue(OcrDraftWarning.MISSING_WEEKDAY in item.warnings)
        assertTrue(OcrDraftWarning.INVALID_TIME_ORDER in item.warnings)
        assertTrue(OcrDraftWarning.MISSING_CAMPUS in item.warnings)
        assertTrue(OcrDraftWarning.MISSING_ROOM in item.warnings)
        assertTrue(item.hasBlockingErrors)
        assertNull(item.toEntityOrNull())

        val result = com.example.domain.ocr.OcrParseResult(
            status = OcrParseStatus.SUCCESS,
            drafts = validated,
        )
        assertFalse(result.canConfirmImport)
        assertEquals(1, result.blockingErrorCount)
    }

    @Test
    fun `overlap validation respects odd and even week parity`() {
        val existing = listOf(
            TimetableClassEntity(
                id = 10,
                subject = "Môn cũ tuần lẻ",
                weekdayOrder = 1,
                startTime = "08:00",
                endTime = "10:00",
                room = "A1",
                weekRule = "ODD",
                campusId = campus1.id,
            ),
        )

        val oddConflict = OcrDraftClass(
            subject = "Trùng tuần lẻ",
            weekdayOrder = 1,
            startTime = "09:00",
            endTime = "11:00",
            room = "A2",
            campusId = campus1.id,
            weekRule = WeekRule.ODD,
        )
        val evenNoConflict = OcrDraftClass(
            subject = "Khác tuần chẵn",
            weekdayOrder = 1,
            startTime = "09:00",
            endTime = "11:00",
            room = "A3",
            campusId = campus1.id,
            weekRule = WeekRule.EVEN,
        )
        val weeklyConflict = OcrDraftClass(
            subject = "Hàng tuần đè lên",
            weekdayOrder = 1,
            startTime = "08:30",
            endTime = "09:30",
            room = "A4",
            campusId = campus1.id,
            weekRule = WeekRule.WEEKLY,
        )

        val validated = OcrGridParser.validateDrafts(listOf(oddConflict, evenNoConflict, weeklyConflict), existing)
        assertTrue(OcrDraftWarning.OVERLAPS_EXISTING in validated[0].warnings)
        assertTrue(OcrDraftWarning.OVERLAPS_IN_DRAFT in validated[0].warnings)
        assertFalse(OcrDraftWarning.OVERLAPS_EXISTING in validated[1].warnings)
        assertTrue(OcrDraftWarning.OVERLAPS_IN_DRAFT in validated[1].warnings) // overlaps weeklyConflict
        assertTrue(OcrDraftWarning.OVERLAPS_EXISTING in validated[2].warnings)
    }

    @Test
    fun `empty and unrelated images return no text or unsuitable layout without saving`() {
        val emptySnapshot = OcrDocumentSnapshot(1000, 800, emptyList())
        val emptyResult = OcrGridParser.parse(emptySnapshot, OcrGridConfig(), campuses, emptyList())
        assertEquals(OcrParseStatus.NO_TEXT, emptyResult.status)
        assertTrue(emptyResult.drafts.isEmpty())
        assertFalse(emptyResult.canConfirmImport)

        val receiptSnapshot = OcrDocumentSnapshot(
            imageWidth = 1000,
            imageHeight = 1200,
            blocks = listOf(
                OcrTextBlock("Hóa đơn cà phê", OcrRect(100, 100, 500, 160)),
                OcrTextBlock("Cảm ơn quý khách", OcrRect(100, 300, 600, 360)),
                OcrTextBlock("Tổng cộng 45000", OcrRect(100, 500, 500, 560)),
            ),
        )
        val unsuitableResult = OcrGridParser.parse(receiptSnapshot, OcrGridConfig(), campuses, emptyList())
        assertEquals(OcrParseStatus.UNSUITABLE_LAYOUT, unsuitableResult.status)
        assertFalse(unsuitableResult.canConfirmImport)
    }

    @Test
    fun `confirmed valid draft converts to TimetableClassEntity cleanly`() {
        val draft = OcrDraftClass(
            subject = "Hệ điều hành",
            weekdayOrder = 3,
            periodStart = 1,
            periodEnd = 3,
            startTime = "07:00",
            endTime = "09:40",
            room = "C301",
            campusId = campus2.id,
            weekRule = WeekRule.ODD,
            rawText = "Hệ điều hành\nTiết 1-3\nP.C301",
            selected = true,
        )
        val validated = OcrGridParser.validateDrafts(listOf(draft), emptyList()).single()
        assertFalse(validated.hasBlockingErrors)

        val entity = validated.toEntityOrNull()
        assertNotNull(entity)
        assertEquals("Hệ điều hành", entity!!.subject)
        assertEquals(3, entity.weekdayOrder)
        assertEquals("07:00", entity.startTime)
        assertEquals("09:40", entity.endTime)
        assertEquals("C301", entity.room)
        assertEquals(campus2.id, entity.campusId)
        assertEquals("ODD", entity.weekRule)
    }
}
