package ir.niooshablue.calendarapk.data

import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import java.time.LocalDate

object Recurrence {

    fun dateKey(d: JDate): String = "${d.jy}-${d.jm}-${d.jd}"

    fun sortKey(d: JDate): Long = d.jy * 10000L + d.jm * 100L + d.jd

    fun endDate(e: EventEntity): JDate? =
        if (e.repeatEndJy == 0) null else JDate(e.repeatEndJy, e.repeatEndJm, e.repeatEndJd)

    fun isExcluded(e: EventEntity, d: JDate): Boolean =
        e.excludedDates.split(',').any { it.trim() == dateKey(d) }

    private fun epoch(d: JDate): Long {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        return LocalDate.of(g[0], g[1], g[2]).toEpochDay()
    }

    private fun fromEpoch(epochDay: Long): JDate {
        val ld = LocalDate.ofEpochDay(epochDay)
        val j = Jalali.toJalali(ld.year, ld.monthValue, ld.dayOfMonth)
        return JDate(j[0], j[1], j[2])
    }

    private fun next(d: JDate, type: Int): JDate = when (type) {
        RepeatType.DAILY -> addDays(d, 1)
        RepeatType.WEEKLY -> addDays(d, 7)
        RepeatType.MONTHLY -> addMonths(d, 1)
        else -> d
    }

    private fun prev(d: JDate, type: Int): JDate = when (type) {
        RepeatType.DAILY -> addDays(d, -1)
        RepeatType.WEEKLY -> addDays(d, -7)
        RepeatType.MONTHLY -> addMonths(d, -1)
        else -> d
    }

    fun addDays(d: JDate, days: Int): JDate {
        val g = Jalali.toGregorian(d.jy, d.jm, d.jd)
        val ld = LocalDate.of(g[0], g[1], g[2]).plusDays(days.toLong())
        val j = Jalali.toJalali(ld.year, ld.monthValue, ld.dayOfMonth)
        return JDate(j[0], j[1], j[2])
    }

    fun addMonths(d: JDate, months: Int): JDate {
        val total = d.jy * 12 + (d.jm - 1) + months
        val jy = Math.floorDiv(total, 12)
        val jm = Math.floorMod(total, 12) + 1
        val jd = minOf(d.jd, Jalali.monthLength(jy, jm))
        return JDate(jy, jm, jd)
    }

    fun occurrences(e: EventEntity, from: JDate, to: JDate, max: Int = 500): List<JDate> {
        val start = JDate(e.jy, e.jm, e.jd)
        if (e.repeatType == RepeatType.NONE) {
            return if (sortKey(start) in sortKey(from)..sortKey(to) && !isExcluded(e, start)) {
                listOf(start)
            } else {
                emptyList()
            }
        }
        val bound = endDate(e)?.let { if (sortKey(it) < sortKey(to)) it else to } ?: to
        if (sortKey(start) > sortKey(bound)) return emptyList()

        var cur = start
        val startKey = sortKey(start)
        val fromKey = sortKey(from)
        if (sortKey(cur) < fromKey) {
            // پرش سریع بر اساس اختلاف روزهای واقعی (نه اختلاف sortKey که عددی ترکیبی است)
            val diffDays = (epoch(from) - epoch(start)).toInt()
            cur = when (e.repeatType) {
                RepeatType.DAILY -> addDays(start, diffDays)
                RepeatType.WEEKLY -> addDays(start, (diffDays / 7) * 7)
                else -> addMonths(start, (diffDays / 30.4375).toInt())
            }
            while (sortKey(cur) > fromKey && sortKey(cur) > startKey) cur = prev(cur, e.repeatType)
        }
        val result = ArrayList<JDate>()
        while (sortKey(cur) <= sortKey(bound) && result.size < max) {
            if (sortKey(cur) >= fromKey && !isExcluded(e, cur)) result += cur
            cur = next(cur, e.repeatType)
        }
        return result
    }
}
