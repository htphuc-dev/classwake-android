package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "campuses")
data class CampusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val commuteMinutes: Int = 20,
)

@Entity(tableName = "semester_config")
data class SemesterConfigEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val startDateIso: String,
    val endDateIso: String,
    val weekAnchorDateIso: String,
    val anchorWeekNumber: Int = 1,
)

@Entity(tableName = "wake_profile")
data class WakeProfileEntity(
    @PrimaryKey val id: Int = 1,
    val prepMinutes: Int = 45,
    val defaultCommuteMinutes: Int = 20,
    val safetyBufferMinutes: Int = 10,
    val themeMode: String = "SYSTEM",
)

@Entity(
    tableName = "timetable_classes",
    foreignKeys = [
        ForeignKey(
            entity = CampusEntity::class,
            parentColumns = ["id"],
            childColumns = ["campusId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["campusId"])],
)
data class TimetableClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    /** 0 = Monday .. 6 = Sunday */
    val weekdayOrder: Int,
    /** "HH:mm" */
    val startTime: String,
    /** "HH:mm" */
    val endTime: String,
    val room: String,
    val lecturer: String = "",
    /** LECTURE, LAB, SEMINAR */
    val sessionType: String = "LECTURE",
    /** WEEKLY, ODD, EVEN */
    val weekRule: String = "WEEKLY",
    val campusId: Long,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val note: String = "",
)

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startDateIso: String,
    val endDateIso: String,
    val note: String = "",
)

@Entity(
    tableName = "makeup_classes",
    foreignKeys = [
        ForeignKey(
            entity = CampusEntity::class,
            parentColumns = ["id"],
            childColumns = ["campusId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["campusId"])],
)
data class MakeupClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val lecturer: String = "",
    val sessionType: String = "LECTURE",
    val campusId: Long,
    val replacesDateIso: String? = null,
    val isConfirmed: Boolean = false,
    val note: String = "",
)
