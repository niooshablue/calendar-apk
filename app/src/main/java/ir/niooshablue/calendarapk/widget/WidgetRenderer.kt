package ir.niooshablue.calendarapk.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews
import ir.niooshablue.calendarapk.R
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.data.TaskStatus
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.Occasions
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import ir.niooshablue.calendarapk.nav.AppNav
import ir.niooshablue.calendarapk.prayer.Cities
import ir.niooshablue.calendarapk.prayer.PrayerStore
import ir.niooshablue.calendarapk.prayer.PrayerTimes
import ir.niooshablue.calendarapk.ui.formatTime
import ir.niooshablue.calendarapk.ui.theme.HolidayStore
import ir.niooshablue.calendarapk.ui.theme.OccasionStore

/** داده‌های مشترک یک دور به‌روزرسانی ویجت‌ها — یک بار از دیتابیس خوانده می‌شود */
internal class WidgetData(
    val today: JDate,
    val events: List<EventEntity>,
    val tasks: List<TaskEntity>,
    val style: WidgetStyle,
    val prayer: PrayerTimes.Times,
    private val holidaysEnabled: Boolean,
    private val lunarOffset: Int,
    private val occasionsEnabled: Boolean
) {
    fun holiday(d: JDate): String? =
        if (holidaysEnabled) Holidays.of(d.jy, d.jm, d.jd, lunarOffset) else null

    fun occasion(d: JDate): String? =
        if (occasionsEnabled) Occasions.of(d.jm, d.jd) else null

    /** رخدادهای رویدادها از تاریخ from تا to، مرتب‌شده */
    fun occurrences(from: JDate, to: JDate): List<Pair<EventEntity, JDate>> =
        events.flatMap { e -> Recurrence.occurrences(e, from, to).map { e to it } }
            .sortedWith(
                compareBy(
                    { Recurrence.sortKey(it.second) },
                    { it.first.hour * 60 + it.first.minute },
                    { it.first.id }
                )
            )

    companion object {
        suspend fun load(context: Context): WidgetData {
            val db = AppDatabase.get(context)
            val today = Jalali.today()
            return WidgetData(
                today = today,
                events = db.eventDao().allOnce(),
                tasks = db.taskDao().allOnce(),
                style = WidgetStyleStore.get(context),
                prayer = PrayerTimes.compute(today, Cities.all[PrayerStore.getCityIndex(context)]),
                holidaysEnabled = HolidayStore.get(context),
                lunarOffset = HolidayStore.getLunarOffset(context),
                occasionsEnabled = OccasionStore.get(context)
            )
        }
    }
}

internal object WidgetRenderer {

    private val gregorianMonths = listOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    fun gregorianText(d: JDate): String {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        return "${g[2].toFa()} ${gregorianMonths[g[1] - 1]} ${g[0].toFa()}"
    }

    private fun dayLabel(d: JDate, today: JDate): String {
        if (d == today) return "امروز"
        if (d == Recurrence.addDays(today, 1)) return "فردا"
        return "${Jalali.weekdayName(d.jy, d.jm, d.jd)} ${d.jd.toFa()} ${Jalali.monthNames[d.jm - 1]}"
    }

    // ── ابزارهای مشترک ──

    private fun RemoteViews.applyBackground(style: WidgetStyle) {
        setInt(R.id.widget_bg, "setColorFilter", style.background or 0xFF000000.toInt())
        setInt(R.id.widget_bg, "setImageAlpha", style.alpha)
    }

    private fun openApp(
        context: Context,
        requestCode: Int,
        tab: Int = AppNav.TAB_CALENDAR,
        date: JDate? = null,
        eventId: Long = 0L,
        newEvent: Boolean = false
    ): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        AppNav.intent(context, tab, date, eventId, newEvent),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun heightDp(manager: AppWidgetManager, id: Int, fallback: Int): Int {
        val h = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return if (h > 0) h else fallback
    }

    private fun eventRow(
        context: Context,
        data: WidgetData,
        e: EventEntity,
        d: JDate,
        showDay: Boolean
    ): RemoteViews {
        val s = data.style
        val row = RemoteViews(context.packageName, R.layout.widget_event_row)
        row.setInt(R.id.row_bar, "setColorFilter", e.color or 0xFF000000.toInt())
        row.setTextViewText(R.id.row_title, e.title.ifBlank { "(بدون عنوان)" })
        row.setTextColor(R.id.row_title, s.textPrimary)
        val sub = buildString {
            if (showDay) append(dayLabel(d, data.today)).append(" • ")
            append(formatTime(e.hour, e.minute))
            if (e.location.isNotBlank()) append(" • ").append(e.location)
        }
        row.setTextViewText(R.id.row_sub, sub)
        row.setTextColor(R.id.row_sub, s.textSecondary)
        row.setOnClickPendingIntent(
            R.id.row_root,
            openApp(context, (e.id * 31 + Recurrence.sortKey(d)).toInt(), date = d, eventId = e.id)
        )
        return row
    }

    private fun taskRow(context: Context, data: WidgetData, t: TaskEntity): RemoteViews {
        val s = data.style
        val row = RemoteViews(context.packageName, R.layout.widget_event_row)
        row.setInt(R.id.row_bar, "setColorFilter", 0xFFFBBF24.toInt())
        row.setTextViewText(R.id.row_title, t.subject.ifBlank { t.description.ifBlank { t.caseNumber } })
        row.setTextColor(R.id.row_title, s.textPrimary)
        val info = listOfNotNull(
            if (t.dueJd != 0) "موعد ${Jalali.format(JDate(t.dueJy, t.dueJm, t.dueJd))}" else null,
            if (t.courtBranch.isNotBlank()) "شعبه " + t.courtBranch else null,
            if (t.caseNumber.isNotBlank()) "پرونده " + t.caseNumber else null,
            t.client.ifBlank { null }
        ).joinToString(" • ")
        row.setTextViewText(R.id.row_sub, info)
        row.setViewVisibility(R.id.row_sub, if (info.isEmpty()) View.GONE else View.VISIBLE)
        row.setTextColor(R.id.row_sub, s.textSecondary)
        row.setOnClickPendingIntent(R.id.row_root, openApp(context, 9_000, tab = AppNav.TAB_TASKS))
        return row
    }

    private fun emptyRow(context: Context, data: WidgetData, text: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_empty_row).apply {
            setTextViewText(R.id.empty_text, text)
            setTextColor(R.id.empty_text, data.style.textMuted)
        }

    // ── ویجت امروز ──

    fun today(context: Context, data: WidgetData, manager: AppWidgetManager, id: Int) {
        val s = data.style
        val t = data.today
        val rv = RemoteViews(context.packageName, R.layout.widget_today)
        rv.applyBackground(s)
        rv.setTextViewText(R.id.td_day, t.jd.toFa())
        rv.setTextColor(R.id.td_day, s.accentOnBg)
        rv.setTextViewText(R.id.td_weekday, Jalali.weekdayName(t.jy, t.jm, t.jd))
        rv.setTextColor(R.id.td_weekday, s.textPrimary)
        rv.setTextViewText(R.id.td_month, Jalali.monthTitle(t.jy, t.jm))
        rv.setTextColor(R.id.td_month, s.textSecondary)
        rv.setTextViewText(R.id.td_greg, gregorianText(t))
        rv.setTextColor(R.id.td_greg, s.textMuted)
        val holiday = data.holiday(t)?.takeIf { it != "جمعه" }
        rv.setTextViewText(R.id.td_holiday, holiday ?: "")
        rv.setTextColor(R.id.td_holiday, s.holiday)
        rv.setViewVisibility(R.id.td_holiday, if (holiday != null) View.VISIBLE else View.GONE)
        rv.setTextViewText(R.id.td_prayer, PrayerTimes.summary(data.prayer))
        rv.setTextColor(R.id.td_prayer, s.textSecondary)
        rv.setViewVisibility(R.id.td_prayer, View.VISIBLE)
        rv.setInt(R.id.td_divider, "setImageAlpha", 0)
        rv.setInt(R.id.td_divider, "setBackgroundColor", s.divider)

        val h = heightDp(manager, id, 110)
        val maxRows = ((h - 100) / 36).coerceIn(0, 5)
        rv.removeAllViews(R.id.td_events)
        val visible = if (maxRows > 0) View.VISIBLE else View.GONE
        rv.setViewVisibility(R.id.td_events, visible)
        rv.setViewVisibility(R.id.td_divider, visible)
        if (maxRows > 0) {
            val todays = data.occurrences(t, t)
            if (todays.isEmpty()) {
                rv.addView(R.id.td_events, emptyRow(context, data, context.getString(R.string.widget_no_events)))
            } else {
                todays.take(maxRows).forEach { (e, d) ->
                    rv.addView(R.id.td_events, eventRow(context, data, e, d, showDay = false))
                }
            }
        }
        rv.setOnClickPendingIntent(R.id.widget_root, openApp(context, 9_100, date = t))
        manager.updateAppWidget(id, rv)
    }

    // ── ویجت برنامهٔ پیش رو (رویدادها + کارها) ──

    fun agenda(context: Context, data: WidgetData, manager: AppWidgetManager, id: Int) {
        val s = data.style
        val t = data.today
        val rv = RemoteViews(context.packageName, R.layout.widget_agenda)
        rv.applyBackground(s)
        rv.setTextViewText(R.id.ag_day, t.jd.toFa())
        rv.setTextColor(R.id.ag_day, s.accentOnBg)
        rv.setTextViewText(R.id.ag_title, "${Jalali.weekdayName(t.jy, t.jm, t.jd)}، ${Jalali.monthTitle(t.jy, t.jm)}")
        rv.setTextColor(R.id.ag_title, s.textPrimary)
        val holiday = data.holiday(t)?.takeIf { it != "جمعه" }
        val occasion = data.occasion(t)
        rv.setTextViewText(R.id.ag_sub, holiday ?: occasion ?: gregorianText(t))
        rv.setTextColor(R.id.ag_sub, when {
            holiday != null -> s.holiday
            occasion != null -> s.accentOnBg
            else -> s.textMuted
        })
        rv.setTextViewText(R.id.ag_prayer, PrayerTimes.summary(data.prayer))
        rv.setTextColor(R.id.ag_prayer, s.textSecondary)
        rv.setViewVisibility(R.id.ag_prayer, View.VISIBLE)
        rv.setInt(R.id.ag_add, "setColorFilter", s.textPrimary)
        rv.setInt(R.id.ag_add, "setBackgroundResource", if (s.isLight) R.drawable.widget_pill_dark else R.drawable.widget_pill)
        rv.setTextColor(R.id.ag_events_label, s.accentOnBg)
        rv.setTextColor(R.id.ag_tasks_label, s.accentOnBg)

        val h = heightDp(manager, id, 180)
        val rows = ((h - 120) / 38).coerceIn(2, 12)
        val activeTasks = data.tasks.filter { it.status == TaskStatus.ACTIVE }
        val taskRows = if (activeTasks.isEmpty()) 1 else (rows / 3).coerceAtLeast(1)
        val eventRows = (rows - taskRows).coerceAtLeast(1)

        rv.removeAllViews(R.id.ag_events)
        val upcoming = data.occurrences(t, Recurrence.addDays(t, 30))
        if (upcoming.isEmpty()) {
            rv.addView(R.id.ag_events, emptyRow(context, data, context.getString(R.string.widget_no_upcoming)))
        } else {
            upcoming.take(eventRows).forEach { (e, d) ->
                rv.addView(R.id.ag_events, eventRow(context, data, e, d, showDay = true))
            }
        }

        rv.removeAllViews(R.id.ag_tasks)
        if (activeTasks.isEmpty()) {
            rv.addView(R.id.ag_tasks, emptyRow(context, data, context.getString(R.string.widget_no_tasks)))
        } else {
            activeTasks.take(taskRows).forEach { rv.addView(R.id.ag_tasks, taskRow(context, data, it)) }
        }
        rv.setOnClickPendingIntent(R.id.ag_header, openApp(context, 9_200, date = t))
        rv.setOnClickPendingIntent(R.id.ag_add, openApp(context, 9_201, date = t, newEvent = true))
        rv.setOnClickPendingIntent(R.id.ag_tasks_label, openApp(context, 9_202, tab = AppNav.TAB_TASKS))
        manager.updateAppWidget(id, rv)
    }

    // ── ویجت تقویم ماهانه ──

    private val cellIds = intArrayOf(
        R.id.mw_c0, R.id.mw_c1, R.id.mw_c2, R.id.mw_c3, R.id.mw_c4, R.id.mw_c5, R.id.mw_c6,
        R.id.mw_c7, R.id.mw_c8, R.id.mw_c9, R.id.mw_c10, R.id.mw_c11, R.id.mw_c12, R.id.mw_c13,
        R.id.mw_c14, R.id.mw_c15, R.id.mw_c16, R.id.mw_c17, R.id.mw_c18, R.id.mw_c19, R.id.mw_c20,
        R.id.mw_c21, R.id.mw_c22, R.id.mw_c23, R.id.mw_c24, R.id.mw_c25, R.id.mw_c26, R.id.mw_c27,
        R.id.mw_c28, R.id.mw_c29, R.id.mw_c30, R.id.mw_c31, R.id.mw_c32, R.id.mw_c33, R.id.mw_c34,
        R.id.mw_c35, R.id.mw_c36, R.id.mw_c37, R.id.mw_c38, R.id.mw_c39, R.id.mw_c40, R.id.mw_c41
    )
    private val weekdayIds = intArrayOf(
        R.id.mw_wd0, R.id.mw_wd1, R.id.mw_wd2, R.id.mw_wd3, R.id.mw_wd4, R.id.mw_wd5, R.id.mw_wd6
    )

    fun month(context: Context, data: WidgetData, manager: AppWidgetManager, id: Int, monthOffset: Int) {
        val s = data.style
        val t = data.today
        val m = Recurrence.addMonths(t.withDay(1), monthOffset)
        val len = Jalali.monthLength(m.jy, m.jm)
        val first = Jalali.weekdayIndex(m.jy, m.jm, 1)
        val weeks = (first + len + 6) / 7

        val rv = RemoteViews(context.packageName, R.layout.widget_month)
        rv.applyBackground(s)
        rv.setTextViewText(R.id.mw_title, Jalali.monthTitle(m.jy, m.jm))
        rv.setTextColor(R.id.mw_title, s.textPrimary)
        val g1 = Jalali.toGregorian(m.jy, m.jm, 1)
        val g2 = Jalali.toGregorian(m.jy, m.jm, len)
        rv.setTextViewText(
            R.id.mw_sub,
            "${gregorianMonths[g1[1] - 1]} – ${gregorianMonths[g2[1] - 1]} ${g2[0].toFa()}"
        )
        rv.setTextColor(R.id.mw_sub, s.textMuted)
        rv.setInt(R.id.mw_prev, "setColorFilter", s.textPrimary)
        rv.setInt(R.id.mw_next, "setColorFilter", s.textPrimary)

        Jalali.weekDaysShort.forEachIndexed { i, w ->
            rv.setTextViewText(weekdayIds[i], w)
            rv.setTextColor(weekdayIds[i], if (i == 6) s.holiday else s.textMuted)
        }

        val eventDays = data.occurrences(m, m.withDay(len)).map { it.second.jd }.toSet()
        val todayBg = if (s.isLight) R.drawable.widget_day_today_dark else R.drawable.widget_day_today_light
        val todayText = if (s.isLight) Color.WHITE else 0xFF111827.toInt()

        for (i in 0 until 42) {
            val cell = cellIds[i]
            val day = i - first + 1
            if (day < 1 || day > len) {
                rv.setTextViewText(cell, "")
                rv.setInt(cell, "setBackgroundResource", 0)
                continue
            }
            val d = m.withDay(day)
            val isToday = d == t
            val isHoliday = i % 7 == 6 || data.holiday(d) != null
            val color = when {
                isToday -> todayText
                isHoliday -> s.holiday
                else -> s.textPrimary
            }
            // عدد روز + نقطهٔ رویداد در خط دوم (برای هم‌ترازی همیشه وجود دارد)
            val num = day.toFa()
            val text = SpannableString("$num\n•")
            text.setSpan(ForegroundColorSpan(color), 0, num.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (isToday) text.setSpan(StyleSpan(Typeface.BOLD), 0, num.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            val dotColor = if (day in eventDays) (if (isToday) todayText else s.accentOnBg) else Color.TRANSPARENT
            text.setSpan(ForegroundColorSpan(dotColor), num.length + 1, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(RelativeSizeSpan(0.7f), num.length + 1, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            rv.setTextViewText(cell, text)
            rv.setInt(cell, "setBackgroundResource", if (isToday) todayBg else 0)
            rv.setOnClickPendingIntent(cell, openApp(context, 9_300 + i, date = d))
        }
        rv.setViewVisibility(R.id.mw_row5, if (weeks >= 6) View.VISIBLE else View.GONE)

        rv.setOnClickPendingIntent(R.id.mw_prev, MonthWidgetProvider.actionIntent(context, MonthWidgetProvider.ACTION_PREV))
        rv.setOnClickPendingIntent(R.id.mw_next, MonthWidgetProvider.actionIntent(context, MonthWidgetProvider.ACTION_NEXT))
        // لمس عنوان: اگر ماه دیگری باز است به ماه جاری برمی‌گردد، وگرنه برنامه باز می‌شود
        rv.setOnClickPendingIntent(
            R.id.mw_title_box,
            if (monthOffset != 0) MonthWidgetProvider.actionIntent(context, MonthWidgetProvider.ACTION_RESET)
            else openApp(context, 9_400, date = t)
        )
        manager.updateAppWidget(id, rv)
    }

    // ── ویجت ساعت ──

    fun clock(context: Context, data: WidgetData, manager: AppWidgetManager, id: Int) {
        val s = data.style
        val t = data.today
        val rv = RemoteViews(
            context.packageName,
            if (s.isLight) R.layout.widget_clock_light else R.layout.widget_clock_dark
        )
        rv.applyBackground(s)
        rv.setTextViewText(R.id.clock_weekday, Jalali.weekdayName(t.jy, t.jm, t.jd))
        rv.setTextColor(R.id.clock_weekday, s.textPrimary)
        rv.setTextViewText(R.id.clock_date, "${t.jd.toFa()} ${Jalali.monthTitle(t.jy, t.jm)}")
        rv.setTextColor(R.id.clock_date, s.textSecondary)
        val holiday = data.holiday(t)?.takeIf { it != "جمعه" }
        rv.setTextViewText(R.id.clock_holiday, holiday ?: "")
        rv.setTextColor(R.id.clock_holiday, s.holiday)
        rv.setViewVisibility(R.id.clock_holiday, if (holiday != null) View.VISIBLE else View.GONE)
        rv.setTextViewText(R.id.clock_prayer, PrayerTimes.summary(data.prayer))
        rv.setTextColor(R.id.clock_prayer, s.textSecondary)
        rv.setViewVisibility(R.id.clock_prayer, View.VISIBLE)
        rv.setOnClickPendingIntent(R.id.widget_root, openApp(context, 9_500, date = t))
        manager.updateAppWidget(id, rv)
    }

    // ── ویجت تاریخ فشرده ──

    fun compact(context: Context, data: WidgetData, manager: AppWidgetManager, id: Int) {
        val s = data.style
        val t = data.today
        val rv = RemoteViews(context.packageName, R.layout.widget_compact)
        rv.applyBackground(s)
        rv.setTextViewText(R.id.cp_day, t.jd.toFa())
        rv.setTextColor(R.id.cp_day, s.accentOnBg)
        rv.setTextViewText(R.id.cp_weekday, Jalali.weekdayName(t.jy, t.jm, t.jd))
        rv.setTextColor(R.id.cp_weekday, s.textPrimary)
        val holiday = data.holiday(t)?.takeIf { it != "جمعه" }
        rv.setTextViewText(R.id.cp_month, holiday ?: "${Jalali.monthTitle(t.jy, t.jm)} • ${gregorianText(t)}")
        rv.setTextColor(R.id.cp_month, if (holiday != null) s.holiday else s.textSecondary)
        rv.setOnClickPendingIntent(R.id.widget_root, openApp(context, 9_600, date = t))
        manager.updateAppWidget(id, rv)
    }

    /** همهٔ ویجت‌های یک نوع را با داده‌های داده‌شده رسم می‌کند */
    fun renderKind(context: Context, kind: Class<*>, data: WidgetData) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, kind))
        if (ids.isEmpty()) return
        ids.forEach { id ->
            try {
                when (kind) {
                    TodayWidgetProvider::class.java -> today(context, data, manager, id)
                    HomeWidgetProvider::class.java -> agenda(context, data, manager, id)
                    MonthWidgetProvider::class.java -> month(context, data, manager, id, MonthWidgetProvider.offset(context))
                    ClockWidgetProvider::class.java -> clock(context, data, manager, id)
                    CompactWidgetProvider::class.java -> compact(context, data, manager, id)
                }
            } catch (e: Exception) {
                android.util.Log.e("Widgets", "render failed for ${kind.simpleName}", e)
            }
        }
    }

}
