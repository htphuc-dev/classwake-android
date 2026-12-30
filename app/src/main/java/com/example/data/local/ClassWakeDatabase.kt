package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.util.SimpleDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CampusEntity::class,
        SemesterConfigEntity::class,
        WakeProfileEntity::class,
        TimetableClassEntity::class,
        HolidayEntity::class,
        MakeupClassEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ClassWakeDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao
    abstract fun semesterConfigDao(): SemesterConfigDao
    abstract fun wakeProfileDao(): WakeProfileDao
    abstract fun timetableClassDao(): TimetableClassDao
    abstract fun holidayDao(): HolidayDao
    abstract fun makeupClassDao(): MakeupClassDao

    companion object {
        @Volatile
        private var INSTANCE: ClassWakeDatabase? = null

        fun getInstance(context: Context): ClassWakeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): ClassWakeDatabase {
            val scope = CoroutineScope(Dispatchers.IO)
            return Room.databaseBuilder(
                appContext,
                ClassWakeDatabase::class.java,
                "classwake_local.db",
            )
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch {
                                INSTANCE?.let { seedStructuralDefaults(it) }
                            }
                        }
                    },
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }

        fun defaultSemesterConfig(today: SimpleDate = SimpleDate.today()): SemesterConfigEntity {
            val anchorMonday = today.startOfWeek()
            val startDate = anchorMonday.plusDays(-7 * 4)
            val endDate = anchorMonday.plusDays(7 * 14 + 6)
            return SemesterConfigEntity(
                id = 1,
                name = "Học kỳ hiện tại",
                startDateIso = startDate.toIsoString(),
                endDateIso = endDate.toIsoString(),
                weekAnchorDateIso = anchorMonday.toIsoString(),
                anchorWeekNumber = 1,
            )
        }

        suspend fun seedStructuralDefaults(database: ClassWakeDatabase) {
            if (database.campusDao().getAll().isEmpty()) {
                database.campusDao().insert(
                    CampusEntity(
                        name = "Cơ sở chính",
                        address = "Khu A – Trung tâm",
                        commuteMinutes = 20,
                    ),
                )
                database.campusDao().insert(
                    CampusEntity(
                        name = "Cơ sở 2",
                        address = "Khu thực hành",
                        commuteMinutes = 35,
                    ),
                )
            }
            if (database.semesterConfigDao().get() == null) {
                database.semesterConfigDao().upsert(defaultSemesterConfig())
            }
            if (database.wakeProfileDao().get() == null) {
                database.wakeProfileDao().upsert(WakeProfileEntity())
            }
        }
    }
}

