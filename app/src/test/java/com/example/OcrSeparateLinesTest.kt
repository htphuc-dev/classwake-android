package com.example

import com.example.data.local.CampusEntity
import com.example.domain.ocr.*
import com.example.ui.model.WeekRule
import org.junit.Assert.assertEquals
import org.junit.Test

class OcrSeparateLinesTest {
    @Test
    fun `room and parity blocks stay with their subject`() {
        val snapshot = OcrDocumentSnapshot(1000, 800, listOf(
            OcrTextBlock("Thứ 2", OcrRect(150, 30, 230, 60)),
            OcrTextBlock("Thứ 3", OcrRect(300, 30, 380, 60)),
            OcrTextBlock("Toán rời rạc", OcrRect(150, 120, 250, 138)),
            OcrTextBlock("Tiết 1-3", OcrRect(150, 140, 220, 158)),
            OcrTextBlock("Phòng A302", OcrRect(150, 160, 240, 178)),
            OcrTextBlock("Tuần lẻ", OcrRect(150, 180, 210, 198)),
        ))
        val result = OcrGridParser.parse(snapshot, OcrGridConfig(defaultCampusId = 1),
            listOf(CampusEntity(id = 1, name = "Cơ sở chính", commuteMinutes = 20)), emptyList())
        val draft = result.drafts.single()
        assertEquals("Toán rời rạc", draft.subject)
        assertEquals("A302", draft.room)
        assertEquals(WeekRule.ODD, draft.weekRule)
        assertEquals("07:00", draft.startTime)
        assertEquals("09:40", draft.endTime)
    }
}