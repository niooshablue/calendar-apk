package ir.niooshablue.calendarapk.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.twoFa
import ir.niooshablue.calendarapk.notifications.ReminderReceiver
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {

    fun eventMillis(e: EventEntity): Long {
        val g = Jalali.toGregorian(e.jy, e.jm, e.jd)
        return LocalDateTime.of(g[0], g[1], g[2], e.hour, e.minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun times(e: EventEntity): List<Pair<Int, Long>> {
        val list = mutableListOf(0 to eventMillis(e))
        if (e.rem1Millis > 0L) list += 1 to e.rem1Millis
        if (e.rem2Millis > 0L) list += 2 to e.rem2Millis
        return list
    }

    fun schedule(context: Context, e: EventEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancel(context, e)
        val now = System.currentTimeMillis()
        times(e).forEach { (which, at) ->
            if (at > now) {
                val code = (e.id * 10 + which).toInt()
                val timeText = "${e.hour.twoFa()}:${e.minute.twoFa()}"
                val typeInfo = when (e.eventType) {
                    EventType.COURT -> if (e.courtBranch.isNotBlank()) " • شعبه ${e.courtBranch}" else ""
                    EventType.APPEAL -> if (e.caseNumber.isNotBlank()) " • پرونده ${e.caseNumber}" else ""
                    else -> ""
                }
                val (title, text) = if (which == 0) {
                    "زمان رویداد فرا رسید" to "${e.title}\nساعت $timeText$typeInfo"
                } else {
                    "یادآوری رویداد" to "${e.title}\nساعت $timeText$typeInfo"
                }
                val intent = Intent(context, ReminderReceiver::class.java)
                    .putExtra("code", code)
                    .putExtra("title", title)
                    .putExtra("text", text)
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

    fun cancel(context: Context, e: EventEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (which in 0..2) {
            val code = (e.id * 10 + which).toInt()
            val intent = Intent(context, ReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) am.cancel(pi)
        }
    }

    suspend fun rescheduleAll(context: Context, events: List<EventEntity>) {
        val now = System.currentTimeMillis()
        events.forEach { e ->
            if (times(e).any { it.second > now }) schedule(context, e)
        }
    }
}
