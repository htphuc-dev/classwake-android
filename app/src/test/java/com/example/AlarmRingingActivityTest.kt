package com.example

import android.content.Intent
import com.example.alarm.AlarmRingingActivity
import com.example.alarm.AlarmScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlarmRingingActivityTest {
    @Test fun newAlarmUpdatesActivityIntent() {
        val first = Intent().putExtra(AlarmScheduler.EXTRA_TITLE, "Toán")
        val controller = Robolectric.buildActivity(AlarmRingingActivity::class.java, first)
            .create().start().resume()
        try {
            val second = Intent().putExtra(AlarmScheduler.EXTRA_TITLE, "Vật lý")
                .putExtra(AlarmScheduler.EXTRA_WAKE_TIME, "08:00")
                .putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 2)
            controller.newIntent(second)
            assertEquals("Vật lý", controller.get().intent.getStringExtra(AlarmScheduler.EXTRA_TITLE))
            assertEquals("08:00", controller.get().intent.getStringExtra(AlarmScheduler.EXTRA_WAKE_TIME))
            assertEquals(2, controller.get().intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0))
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
