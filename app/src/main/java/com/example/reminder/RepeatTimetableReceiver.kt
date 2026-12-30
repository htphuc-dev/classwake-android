package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.room.withTransaction
import com.example.ClassWakeApplication
import com.example.data.local.ClassWakeDatabase
import com.example.data.util.SimpleDate
import com.example.domain.TimetableEngine
import com.example.domain.TimetableRepeatRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Copies a bounded timetable only after the user selects the notification action. */
class RepeatTimetableReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REPEAT) return
        val start = SimpleDate.parseIso(intent.getStringExtra(EXTRA_START)) ?: return
        val end = SimpleDate.parseIso(intent.getStringExtra(EXTRA_END)) ?: return
        val range = TimetableRepeatRange(start, end)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val result = try {
                val db = ClassWakeDatabase.getInstance(context)
                val today = SimpleDate.today()
                val copied = db.withTransaction {
                    val classes = db.timetableClassDao().getAll()
                    if (TimetableRepeatRange.recent(classes, today) != range || range.nextStart <= today) {
                        return@withTransaction false
                    }
                    val copies = range.copies(classes)
                    if (copies.isEmpty()) return@withTransaction false
                    val semester = db.semesterConfigDao().get() ?: ClassWakeDatabase.defaultSemesterConfig(today)
                    if (classes.any { item ->
                            val startDate = SimpleDate.parseIso(item.startDateIso)
                            val endDate = SimpleDate.parseIso(item.endDateIso)
                            startDate != null && endDate != null && startDate <= range.nextEnd && endDate >= range.nextStart
                        }) return@withTransaction false
                    val campuses = db.campusDao().getAll()
                    val holidays = db.holidayDao().getAll()
                    val makeups = db.makeupClassDao().getAll()
                    val profile = db.wakeProfileDao().get() ?: com.example.data.local.WakeProfileEntity()
                    val days = (0..(range.nextEnd.toEpochDay() - range.nextStart.toEpochDay()).toInt())
                    if (days.any { offset ->
                            TimetableEngine.resolveDaySchedule(
                                range.nextStart.plusDays(offset), semester, campuses, classes, holidays, makeups, profile,
                            ).occurrences.isNotEmpty()
                        }) return@withTransaction false
                    copies.forEach { db.timetableClassDao().insert(it) }
                    true
                }
                if (copied) {
                    try {
                        (context.applicationContext as ClassWakeApplication).container.alarmScheduler.syncAlarms()
                        ReminderScheduler.syncReminders(context)
                    } catch (_: Exception) {
                        // Saved data remains available; the app resyncs when opened.
                    }
                    ReminderNotifications.cancelAll(context)
                }
                if (copied) "Đã giữ lịch cho tuần sau." else "Lịch đã thay đổi hoặc tuần sau đã có lịch. Hãy mở ClassWake để kiểm tra."
            } catch (_: Exception) {
                "Chưa thể giữ lịch. Hãy mở ClassWake để kiểm tra."
            }
            try {
                withContext(Dispatchers.Main) { Toast.makeText(context, result, Toast.LENGTH_LONG).show() }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REPEAT = "com.classwake.app.REPEAT_TIMETABLE"
        const val EXTRA_START = "repeat_start"
        const val EXTRA_END = "repeat_end"
    }
}
