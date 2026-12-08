package ir.niooshablue.calendarapk.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import ir.niooshablue.calendarapk.R
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.nav.AppNav

object Notifier {
    private const val CHANNEL_ID = "reminders"

    fun ensure(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآوری رویدادها",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "نوتیفیکیشن یادآوری رویدادها و جلسات"
        }
        manager.createNotificationChannel(channel)
    }

    fun show(
        context: Context,
        id: Int,
        title: String,
        text: String,
        eventId: Long = 0L,
        occurrence: JDate? = null
    ) {
        ensure(context)
        // با لمس نوتیفیکیشن، برنامه باز می‌شود، به تاریخ رویداد می‌رود و همان رویداد نمایش داده می‌شود
        val open = PendingIntent.getActivity(
            context,
            id,
            AppNav.intent(context, AppNav.TAB_CALENDAR, occurrence, eventId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(open)
            .addAction(0, "مشاهده رویداد", open)
            .setAutoCancel(true)
            .setColor(0xFF4F46E5.toInt())
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, builder.build())
    }
}
