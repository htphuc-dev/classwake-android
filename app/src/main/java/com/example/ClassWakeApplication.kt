package com.example

import android.app.Application
import com.example.alarm.AlarmScheduler
import com.example.data.local.ClassWakeDatabase
import com.example.data.repository.TimetableRepository

class AppContainer(application: Application) {
    val database: ClassWakeDatabase by lazy {
        ClassWakeDatabase.getInstance(application)
    }
    val timetableRepository: TimetableRepository by lazy {
        TimetableRepository(
            campusDao = database.campusDao(),
            semesterConfigDao = database.semesterConfigDao(),
            wakeProfileDao = database.wakeProfileDao(),
            timetableClassDao = database.timetableClassDao(),
            holidayDao = database.holidayDao(),
            makeupClassDao = database.makeupClassDao(),
            alarmOverrideDao = database.alarmOverrideDao(),
            alarmSuppressionDao = database.alarmSuppressionDao(),
            scheduledAlarmDao = database.scheduledAlarmDao(),
            reminderConfigDao = database.reminderConfigDao(),
            subjectChecklistDao = database.subjectChecklistDao(),
        )
    }
    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(
            context = application,
            repository = timetableRepository,
        )
    }
}

class ClassWakeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
