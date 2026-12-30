package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ClassWakeDatabase
import com.example.data.local.SubjectChecklistEntity
import com.example.data.repository.TimetableRepository
import com.example.domain.ReminderPlanEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubjectChecklistRepositoryTest {

    private lateinit var database: ClassWakeDatabase
    private lateinit var repository: TimetableRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ClassWakeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TimetableRepository(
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

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `concurrent initialization creates default campuses only once`() = runBlocking {
        kotlinx.coroutines.coroutineScope {
            (1..12).map {
                async(kotlinx.coroutines.Dispatchers.IO) {
                    repository.ensureDefaultsSeeded()
                }
            }.forEach { it.await() }
        }
        assertEquals(2, database.campusDao().getAll().size)
    }

    @Test
    fun `saving empty or whitespace checklist deletes existing record and keeps count accurate`() = runBlocking {
        val key = ReminderPlanEngine.normalizeSubjectKey("Lập trình Android")

        repository.saveSubjectChecklist(
            SubjectChecklistEntity(
                subjectKey = key,
                subjectDisplayName = "  Lập trình Android  ",
                itemsNewline = "  Laptop \n\n  Thẻ sinh viên  ",
            ),
        )
        val afterSave = repository.subjectChecklists.first()
        assertEquals(1, afterSave.size)
        assertEquals("Lập trình Android", afterSave.first().subjectDisplayName)
        assertEquals("Laptop\nThẻ sinh viên", afterSave.first().itemsNewline)

        // Saving empty or blank lines removes the record completely
        repository.saveSubjectChecklist(
            SubjectChecklistEntity(
                subjectKey = key,
                subjectDisplayName = "Lập trình Android",
                itemsNewline = "   \n\t\n  ",
            ),
        )
        val afterClear = repository.subjectChecklists.first()
        assertTrue(afterClear.isEmpty())
    }

    @Test
    fun `saving empty checklist for new subject does not insert a record`() = runBlocking {
        val key = ReminderPlanEngine.normalizeSubjectKey("Giải tích 1")

        repository.saveSubjectChecklist(
            SubjectChecklistEntity(
                subjectKey = key,
                subjectDisplayName = "Giải tích 1",
                itemsNewline = "",
            ),
        )
        assertTrue(repository.subjectChecklists.first().isEmpty())
    }
}
