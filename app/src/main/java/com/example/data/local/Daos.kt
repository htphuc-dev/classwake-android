package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CampusDao {
    @Query("SELECT * FROM campuses ORDER BY id ASC")
    fun observeAll(): Flow<List<CampusEntity>>

    @Query("SELECT * FROM campuses ORDER BY id ASC")
    suspend fun getAll(): List<CampusEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(campus: CampusEntity): Long

    @Update
    suspend fun update(campus: CampusEntity)

    @Delete
    suspend fun delete(campus: CampusEntity)

    @Query("SELECT COUNT(*) FROM timetable_classes WHERE campusId = :campusId")
    suspend fun countClassesUsingCampus(campusId: Long): Int

    @Query("SELECT COUNT(*) FROM makeup_classes WHERE campusId = :campusId")
    suspend fun countMakeupsUsingCampus(campusId: Long): Int
}

@Dao
interface SemesterConfigDao {
    @Query("SELECT * FROM semester_config WHERE id = 1")
    fun observe(): Flow<SemesterConfigEntity?>

    @Query("SELECT * FROM semester_config WHERE id = 1")
    suspend fun get(): SemesterConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: SemesterConfigEntity)
}

@Dao
interface WakeProfileDao {
    @Query("SELECT * FROM wake_profile WHERE id = 1")
    fun observe(): Flow<WakeProfileEntity?>

    @Query("SELECT * FROM wake_profile WHERE id = 1")
    suspend fun get(): WakeProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: WakeProfileEntity)
}

@Dao
interface TimetableClassDao {
    @Query("SELECT * FROM timetable_classes ORDER BY weekdayOrder ASC, startTime ASC")
    fun observeAll(): Flow<List<TimetableClassEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TimetableClassEntity): Long

    @Update
    suspend fun update(entity: TimetableClassEntity)

    @Delete
    suspend fun delete(entity: TimetableClassEntity)

    @Query("DELETE FROM timetable_classes")
    suspend fun deleteAll()
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY startDateIso ASC")
    fun observeAll(): Flow<List<HolidayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HolidayEntity): Long

    @Update
    suspend fun update(entity: HolidayEntity)

    @Delete
    suspend fun delete(entity: HolidayEntity)

    @Query("DELETE FROM holidays")
    suspend fun deleteAll()
}

@Dao
interface MakeupClassDao {
    @Query("SELECT * FROM makeup_classes ORDER BY dateIso ASC, startTime ASC")
    fun observeAll(): Flow<List<MakeupClassEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MakeupClassEntity): Long

    @Update
    suspend fun update(entity: MakeupClassEntity)

    @Delete
    suspend fun delete(entity: MakeupClassEntity)

    @Query("DELETE FROM makeup_classes")
    suspend fun deleteAll()
}
