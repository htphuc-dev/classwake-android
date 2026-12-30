package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.util.SimpleDate
import com.example.domain.ReminderFireDecision
import com.example.domain.ReminderKind
import com.example.domain.ReminderPlanEngine
import com.example.reminder.ReminderNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderNavigationTest {

    @Test
    fun `evening notification intent targets tomorrow schedule with date extra`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = ReminderNotifications.buildNavigationIntent(
            context = context,
            target = ReminderPlanEngine.TARGET_TOMORROW,
            dateIso = "2026-09-07",
        )

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(
            ReminderPlanEngine.TARGET_TOMORROW,
            intent.getStringExtra(ReminderNotifications.EXTRA_REMINDER_TARGET),
        )
        assertEquals(
            "2026-09-07",
            intent.getStringExtra(ReminderNotifications.EXTRA_REMINDER_DATE_ISO),
        )
    }

    @Test
    fun `weekly notification intent targets next week overview`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = ReminderNotifications.buildNavigationIntent(
            context = context,
            target = ReminderPlanEngine.TARGET_NEXT_WEEK,
            dateIso = "2026-09-07",
        )

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(
            ReminderPlanEngine.TARGET_NEXT_WEEK,
            intent.getStringExtra(ReminderNotifications.EXTRA_REMINDER_TARGET),
        )
        assertEquals(
            "2026-09-07",
            intent.getStringExtra(ReminderNotifications.EXTRA_REMINDER_DATE_ISO),
        )
    }

    @Test
    fun `show returns false when decision is skipped`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val skipped = ReminderFireDecision(
            kind = ReminderKind.EVENING,
            shouldSend = false,
            fireDate = SimpleDate.parseIso("2026-09-06")!!,
            skipReason = "Ngày mai không có lịch.",
        )

        assertFalse(ReminderNotifications.show(context, skipped))
    }
}
