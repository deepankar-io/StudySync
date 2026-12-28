package com.studysync.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ChapterStatus(val label: String, val colorHex: Long) {
    NOT_STARTED("Not Started", 0xFFEF5350),
    MID_WAY("Mid-Way", 0xFFFFCA28),
    PRACTICE_LEFT("Practice Left", 0xFF42A5F5),
    COMPLETED("Completed", 0xFF66BB6A);

    fun next(): ChapterStatus {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

enum class EventType(val label: String, val colorHex: Long) {
    EXAM("Exam", 0xFFEF5350),
    DUE("Due / Assignment", 0xFFFFCA28),
    STUDY_PLAN("Study Plan", 0xFF42A5F5),
    EVENT("Personal Event", 0xFFAB47BC)
}

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val colorHex: Long = 0xFF7E57C2,
    val studyMinutes: Int = 0
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId")]
)
data class Chapter(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subjectId: Int,
    val title: String,
    val status: ChapterStatus = ChapterStatus.NOT_STARTED,
    val notes: String = ""
)

@Entity(tableName = "calendar_items")
data class CalendarItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val title: String,
    val type: EventType,
    val subjectName: String = "",
    val reminderTime: String = "",
    val isDone: Boolean = false
)

@Entity(tableName = "study_alarms")
data class StudyAlarm(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true
)

data class Holiday(
    val date: String,
    val name: String,
    val type: String
)