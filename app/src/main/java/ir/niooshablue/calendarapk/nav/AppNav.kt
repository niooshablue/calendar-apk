package ir.niooshablue.calendarapk.nav

import android.content.Context
import android.content.Intent
import android.net.Uri
import ir.niooshablue.calendarapk.MainActivity
import ir.niooshablue.calendarapk.jalali.JDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * درخواست‌های ناوبری که از بیرون برنامه می‌آیند (نوتیفیکیشن و ویجت‌ها):
 * باز کردن یک تب، رفتن به یک تاریخ، نمایش یک رویداد مشخص یا ساختن رویداد جدید.
 */
object AppNav {
    const val TAB_CALENDAR = 0
    const val TAB_TASKS = 1

    private const val EXTRA_TAB = "nav_tab"
    private const val EXTRA_JY = "nav_jy"
    private const val EXTRA_JM = "nav_jm"
    private const val EXTRA_JD = "nav_jd"
    private const val EXTRA_EVENT = "nav_event"
    private const val EXTRA_NEW = "nav_new_event"

    data class Request(
        val tab: Int,
        val date: JDate?,
        val eventId: Long,
        val newEvent: Boolean,
        val nonce: Long = System.nanoTime()
    )

    private val _requests = MutableStateFlow<Request?>(null)
    val requests: StateFlow<Request?> = _requests

    fun intent(
        context: Context,
        tab: Int = TAB_CALENDAR,
        date: JDate? = null,
        eventId: Long = 0L,
        newEvent: Boolean = false
    ): Intent = Intent(context, MainActivity::class.java).apply {
        // data یکتا تا PendingIntent های مختلف با هم ادغام نشوند
        data = Uri.parse(
            "calendarapk://open/$tab/$eventId/${date?.jy ?: 0}-${date?.jm ?: 0}-${date?.jd ?: 0}/$newEvent"
        )
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_TAB, tab)
        putExtra(EXTRA_EVENT, eventId)
        putExtra(EXTRA_NEW, newEvent)
        if (date != null) {
            putExtra(EXTRA_JY, date.jy)
            putExtra(EXTRA_JM, date.jm)
            putExtra(EXTRA_JD, date.jd)
        }
    }

    /** اگر Intent حاوی درخواست ناوبری باشد آن را ثبت می‌کند */
    fun handle(intent: Intent?) {
        if (intent == null || !intent.hasExtra(EXTRA_TAB)) return
        val jy = intent.getIntExtra(EXTRA_JY, 0)
        val date = if (jy != 0) {
            JDate(jy, intent.getIntExtra(EXTRA_JM, 1), intent.getIntExtra(EXTRA_JD, 1))
        } else null
        _requests.value = Request(
            tab = intent.getIntExtra(EXTRA_TAB, TAB_CALENDAR),
            date = date,
            eventId = intent.getLongExtra(EXTRA_EVENT, 0L),
            newEvent = intent.getBooleanExtra(EXTRA_NEW, false)
        )
        // تا با چرخش صفحه دوباره اجرا نشود
        intent.removeExtra(EXTRA_TAB)
    }

    fun consume(req: Request) {
        if (_requests.value?.nonce == req.nonce) _requests.value = null
    }
}
