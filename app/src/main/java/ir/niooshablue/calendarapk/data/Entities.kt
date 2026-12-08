package ir.niooshablue.calendarapk.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object EventType {
    const val NORMAL = "normal"
    const val COURT = "court"
    const val APPEAL = "appeal"
    const val EXAM = "exam"

    fun label(t: String): String = when (t) {
        COURT -> "جلسه دادگاه"
        APPEAL -> "تجدیدنظرخواهی"
        EXAM -> "امتحان"
        else -> "عادی"
    }
}

object ReminderType {
    const val NONE = 0
    const val HOUR_BEFORE = 1
    const val DAY_BEFORE = 2
    const val CUSTOM = 3
}

object TaskStatus {
    const val ACTIVE = 0
    const val DONE = 1
    const val ARCHIVED = 2
}

object RepeatType {
    const val NONE = 0
    const val DAILY = 1
    const val WEEKLY = 2
    const val MONTHLY = 3

    fun label(t: Int): String = when (t) {
        DAILY -> "هر روز"
        WEEKLY -> "هر هفته"
        MONTHLY -> "هر ماه"
        else -> "بدون تکرار"
    }
}

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val jy: Int = 1404,
    val jm: Int = 1,
    val jd: Int = 1,
    val hour: Int = 9,
    val minute: Int = 0,
    val color: Int = 0xFF6366F1.toInt(),
    val eventType: String = EventType.NORMAL,
    val caseNumber: String = "",
    val courtBranch: String = "",
    val client: String = "",
    val caseSubject: String = "",
    val rulingDate: String = "",
    val courseName: String = "",
    val rem1Type: Int = ReminderType.NONE,
    val rem1Millis: Long = 0L,
    val rem2Type: Int = ReminderType.NONE,
    val rem2Millis: Long = 0L,
    val repeatType: Int = RepeatType.NONE,
    val repeatEndJy: Int = 0,
    val repeatEndJm: Int = 0,
    val repeatEndJd: Int = 0,
    val excludedDates: String = ""
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courtBranch: String = "",
    val caseNumber: String = "",
    val client: String = "",
    val subject: String = "",
    val description: String = "",
    val status: Int = TaskStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Long = 0,
    val dueJy: Int = 0,
    val dueJm: Int = 0,
    val dueJd: Int = 0
)
