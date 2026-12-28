package com.studysync.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

@Dao
interface StudyDao {
    @Query("SELECT * FROM subjects ORDER BY id ASC")
    fun getAllSubjects(): Flow<List<Subject>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: Subject)

    @Update
    suspend fun updateSubject(subject: Subject)

    @Delete
    suspend fun deleteSubject(subject: Subject)

    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY id ASC")
    fun getChaptersForSubject(subjectId: Int): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters")
    fun getAllChapters(): Flow<List<Chapter>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter)

    @Update
    suspend fun updateChapter(chapter: Chapter)

    @Delete
    suspend fun deleteChapter(chapter: Chapter)

    @Query("SELECT * FROM calendar_items ORDER BY date ASC, id ASC")
    fun getAllCalendarItems(): Flow<List<CalendarItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarItem(item: CalendarItem): Long

    @Update
    suspend fun updateCalendarItem(item: CalendarItem)

    @Delete
    suspend fun deleteCalendarItem(item: CalendarItem)

    @Query("SELECT * FROM study_alarms ORDER BY hour ASC, minute ASC")
    fun getAllAlarms(): Flow<List<StudyAlarm>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: StudyAlarm): Long

    @Update
    suspend fun updateAlarm(alarm: StudyAlarm)

    @Delete
    suspend fun deleteAlarm(alarm: StudyAlarm)
}

class Converters {
    @TypeConverter
    fun fromStatus(status: ChapterStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): ChapterStatus = ChapterStatus.valueOf(value)

    @TypeConverter
    fun fromEventType(type: EventType): String = type.name

    @TypeConverter
    fun toEventType(value: String): EventType = EventType.valueOf(value)
}

@Database(
    entities = [Subject::class, Chapter::class, CalendarItem::class, StudyAlarm::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: StudyDatabase? = null

        fun getDatabase(context: Context): StudyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StudyDatabase::class.java,
                    "studysync_full_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }

        fun loadHolidays(context: Context): List<Holiday> {
            return try {
                val jsonStr = context.assets.open("holidays.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(jsonStr)
                List(arr.length()) { i ->
                    val obj = arr.getJSONObject(i)
                    Holiday(
                        date = obj.getString("date"),
                        name = obj.getString("name"),
                        type = obj.getString("type")
                    )
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}