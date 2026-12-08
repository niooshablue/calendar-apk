package ir.niooshablue.calendarapk.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.ReminderType
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.twoFa
import ir.niooshablue.calendarapk.notifications.ReminderReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {

    private const val HORIZON_DAYS = 45L

    private fun requestCode(id: Long, occIdx: Int, which: Int): Int =
        (id * 1000 + occIdx * 3 + which).toInt()

    private fun epochDay(d: JDate): Long {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        return LocalDate.of(g[0], g[1], g[2]).toEpochDay()
    }

    fun millisOf(d: JDate, hour: Int, minute: Int): Long {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        return LocalDateTime.of(g[0], g[1], g[2], hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun eventMillis(e: EventEntity): Long = millisOf(JDate(e.jy, e.jm, e.jd), e.hour, e.minute)

    fun times(e: EventEntity): List<Pair<Int, Long>> = listOf(
        0 to eventMillis(e),
        1 to e.rem1Millis,
        2 to e.rem2Millis
    ).filter { it.first == 0 || it.second > 0L }

    private fun occurrenceTimes(e: EventEntity, occ: JDate, base: JDate): List<Pair<Int, Long>> {
        val at = millisOf(occ, e.hour, e.minute)
        val out = mutableListOf(0 to at)
        val delta = epochDay(occ) - epochDay(base)
        if (e.rem1Type != ReminderType.NONE) {
            val t = when (e.rem1Type) {
                ReminderType.HOUR_BEFORE -> at - 3_600_000L
                ReminderType.DAY_BEFORE -> at - 86_400_000L
                else -> if (delta == 0L) e.rem1Millis else 0L
            }
            if (t > 0L) out += 1 to t
        }
        if (e.rem2Type != ReminderType.NONE) {
            val t = when (e.rem2Type) {
                ReminderType.HOUR_BEFORE -> at - 3_600_000L
                ReminderType.DAY_BEFORE -> at - 86_400_000L
                else -> if (delta == 0L) e.rem2Millis else 0L
            }
            if (t > 0L) out += 2 to t
        }
        return out
    }

    fun schedule(context: Context, e: EventEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancel(context, e)
        val now = System.currentTimeMillis()
        val today = Jalali.today()
        val horizon = Recurrence.addDays(today, HORIZON_DAYS.toInt())
        val base = JDate(e.jy, e.jm, e.jd)
        val typeInfo = when (e.eventType) {
            EventType.COURT -> if (e.courtBranch.isNotBlank()) " • شعبه ${e.courtBranch}" else ""
            EventType.APPEAL -> if (e.caseNumber.isNotBlank()) " • پرونده ${e.caseNumber}" else ""
            EventType.EXAM -> if (e.courseName.isNotBlank()) " • درس ${e.courseName}" else ""
            else -> ""
        }
        val occs = Recurrence.occurrences(e, today, horizon)
        occs.forEachIndexed { occIdx, occ ->
            occurrenceTimes(e, occ, base).forEach { (which, at) ->
                if (at > now) {
                    val code = requestCode(e.id, occIdx, which)
                    val timeText = "${e.hour.twoFa()}:${e.minute.twoFa()}"
                    val (title, text) = if (which == 0) {
                        "زمان رویداد فرا رسیده" to "${e.title}\nساعت $timeText$typeInfo"
                    } else {
                        "یادآوری رویداد" to "${e.title}\nساعت $timeText$typeInfo"
                    }
                    val intent = Intent(context, ReminderReceiver::class.java)
                        .putExtra("code", code)
                        .putExtra("title", title)
                        .putExtra("text", text)
                        .putExtra("eventId", e.id)
                        .putExtra("jy", occ.jy)
                        .putExtra("jm", occ.jm)
                        .putExtra("jd", occ.jd)
                    val pi = PendingIntent.getBroadcast(
                        context, code, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
                    if (exact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    }
                }
            }
        }
    }

    fun cancel(context: Context, e: EventEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (occIdx in 0..332) {
            for (which in 0..2) {
                val code = requestCode(e.id, occIdx, which)
                val intent = Intent(context, ReminderReceiver::class.java)
                val pi = PendingIntent.getBroadcast(
                    context, code, intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) am.cancel(pi)
            }
        }
    }

    suspend fun rescheduleAll(context: Context, events: List<EventEntity>) {
        val now = System.currentTimeMillis()
        events.forEach { e ->
            if (times(e).any { it.second > now }) schedule(context, e)
        }
    }
}
