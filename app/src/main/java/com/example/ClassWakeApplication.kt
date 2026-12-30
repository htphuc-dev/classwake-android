package com.example

import android.app.Application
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
