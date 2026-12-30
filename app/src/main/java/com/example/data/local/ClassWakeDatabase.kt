package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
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
        AlarmOverrideEntity::class,
        AlarmSuppressionEntity::class,
        ScheduledAlarmEntity::class,
        ReminderConfigEntity::class,
        SubjectChecklistEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class ClassWakeDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao
    abstract fun semesterConfigDao(): SemesterConfigDao
    abstract fun wakeProfileDao(): WakeProfileDao
    abstract fun timetableClassDao(): TimetableClassDao
    abstract fun holidayDao(): HolidayDao
    abstract fun makeupClassDao(): MakeupClassDao
    abstract fun alarmOverrideDao(): AlarmOverrideDao
    abstract fun alarmSuppressionDao(): AlarmSuppressionDao
    abstract fun scheduledAlarmDao(): ScheduledAlarmDao
    abstract fun reminderConfigDao(): ReminderConfigDao
    abstract fun subjectChecklistDao(): SubjectChecklistDao

    companion object {
        @Volatile
        private var INSTANCE: ClassWakeDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE wake_profile ADD COLUMN autoAlarmEnabled INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE wake_profile ADD COLUMN mathChallengeEnabled INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS alarm_overrides (
                        alarmKey TEXT NOT NULL PRIMARY KEY,
                        sourceFingerprint TEXT NOT NULL,
                        customPrepMinutes INTEGER,
                        customCommuteMinutes INTEGER,
                        customBufferMinutes INTEGER,
                        manualWakeDateIso TEXT,
                        manualWakeTime TEXT,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS alarm_suppressions (
                        suppressionKey TEXT NOT NULL PRIMARY KEY,
                        scope TEXT NOT NULL,
                        dateIso TEXT,
                        weekdayOrder INTEGER,
                        campusId INTEGER NOT NULL,
                        firstStartTime TEXT,
                        label TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scheduled_alarms (
                        alarmKey TEXT NOT NULL PRIMARY KEY,
                        requestCode INTEGER NOT NULL,
                        triggerEpochMillis INTEGER NOT NULL,
                        sourceFingerprint TEXT NOT NULL,
                        isSnooze INTEGER NOT NULL,
                        snoozeCount INTEGER NOT NULL,
                        parentAlarmKey TEXT,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        classDateIso TEXT NOT NULL,
                        wakeDateIso TEXT NOT NULL,
                        wakeTime TEXT NOT NULL,
                        campusName TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reminder_config (
                        id INTEGER NOT NULL PRIMARY KEY,
                        eveningEnabled INTEGER NOT NULL,
                        eveningTime TEXT NOT NULL,
                        weeklyEnabled INTEGER NOT NULL,
                        weeklyTime TEXT NOT NULL,
                        lastEveningSentDateIso TEXT,
                        lastWeeklySentDateIso TEXT,
                        lastMergedSentDateIso TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subject_checklists (
                        subjectKey TEXT NOT NULL PRIMARY KEY,
                        subjectDisplayName TEXT NOT NULL,
                        itemsNewline TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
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
            if (database.reminderConfigDao().get() == null) {
                database.reminderConfigDao().upsert(ReminderConfigEntity())
            }
        }
    }
}
