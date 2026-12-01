package ir.niooshablue.calendarapk.util

import android.util.Xml
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toLatinDigits
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ExcelHelper {

    const val MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    val HEADERS = listOf(
        "عنوان", "توضیح", "مکان", "تاریخ", "ساعت", "رنگ", "نوع",
        "شماره پرونده", "شعبه", "موکل", "موضوع پرونده", "تاریخ ابلاغ رای",
        "تکرار", "پایان تکرار"
    )

    private fun two(n: Int): String = String.format(Locale.US, "%02d", n)

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun colLetter(i: Int): String {
        var n = i
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + n % 26))
            n = n / 26 - 1
        }
        return sb.toString()
    }

    private fun colIndex(letters: String): Int =
        letters.fold(0) { acc, c -> acc * 26 + (c - 'A' + 1) } - 1

    private fun typeText(e: EventEntity): String = when (e.eventType) {
        EventType.COURT -> "جلسه دادگاه"
        EventType.APPEAL -> "تجدیدنظرخواهی"
        else -> "عادی"
    }

    private fun rowOf(e: EventEntity): List<String> = listOf(
        e.title,
        e.description,
        e.location,
        "${e.jy}/${two(e.jm)}/${two(e.jd)}",
        "${two(e.hour)}:${two(e.minute)}",
        String.format(Locale.US, "#%06X", e.color and 0xFFFFFF),
        typeText(e),
        e.caseNumber,
        e.courtBranch,
        e.client,
        e.caseSubject,
        e.rulingDate,
        RepeatType.label(e.repeatType),
        if (e.repeatEndJy == 0) "" else "${e.repeatEndJy}/${two(e.repeatEndJm)}/${two(e.repeatEndJd)}"
    )

    fun export(events: List<EventEntity>, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
                "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
                "</Types>")
            entry("_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
                "</Relationships>")
            entry("xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
                "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
                "<sheets><sheet name=\"Events\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>")
            entry("xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
                "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" +
                "</Relationships>")
            entry("xl/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
                "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
                "<fills count=\"1\"><fill><patternFill patternType=\"none\"/></fill></fills>" +
                "<borders count=\"1\"><border/></borders>" +
                "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
                "<cellXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/></cellXfs>" +
                "</styleSheet>")

            val sb = StringBuilder()
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
            sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
            fun row(cells: List<String>) {
                sb.append("<row>")
                cells.forEachIndexed { i, c ->
                    sb.append("<c r=\"")
                    sb.append(colLetter(i))
                    sb.append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    sb.append(esc(c))
                    sb.append("</t></is></c>")
                }
                sb.append("</row>")
            }
            row(HEADERS)
            events.forEach { row(rowOf(it)) }
            sb.append("</sheetData></worksheet>")
            entry("xl/worksheets/sheet1.xml", sb.toString())
        }
    }

    fun import(input: InputStream): List<Map<String, String>> {
        var shared: List<String> = emptyList()
        var sheet: List<Map<String, String>> = emptyList()
        ZipInputStream(input).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "xl/sharedStrings.xml") {
                    shared = parseShared(Xml.newPullParser().apply { setInput(zip, null) })
                } else if (name.startsWith("xl/worksheets/") && name.endsWith(".xml") && sheet.isEmpty()) {
                    sheet = parseSheet(Xml.newPullParser().apply { setInput(zip, null) }, shared)
                }
                entry = zip.nextEntry
            }
        }
        val headerRow = sheet.firstOrNull() ?: return emptyList()
        val letterToHeader = headerRow.mapValues { it.value.trim() }
        return sheet.drop(1)
            .map { row ->
                val m = HashMap<String, String>()
                row.forEach { (letter, v) -> letterToHeader[letter]?.let { h -> m[h] = v } }
                m
            }
            .filter { !(it["عنوان"] ?: "").isBlank() }
    }

    private fun parseShared(parser: XmlPullParser): List<String> {
        val out = mutableListOf<String>()
        var sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> sb = StringBuilder()
                    "t" -> sb.append(parser.nextText())
                }
                XmlPullParser.END_TAG -> if (parser.name == "si") out += sb.toString()
            }
            event = parser.next()
        }
        return out
    }

    private fun parseSheet(parser: XmlPullParser, shared: List<String>): List<Map<String, String>> {
        val rows = mutableListOf<MutableMap<String, String>>()
        var cellCol = ""
        var cellType = ""
        var inCell = false
        var value = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> rows += LinkedHashMap()
                    "c" -> {
                        inCell = true
                        value = StringBuilder()
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        cellCol = parser.getAttributeValue(null, "r")?.takeWhile { it.isLetter() } ?: ""
                    }
                    "v", "t" -> if (inCell) value.append(parser.nextText())
                }
                XmlPullParser.END_TAG -> if (parser.name == "c" && inCell) {
                    inCell = false
                    val raw = value.toString()
                    val resolved = if (cellType == "s") {
                        shared.getOrNull(raw.toIntOrNull() ?: -1) ?: ""
                    } else raw
                    if (resolved.isNotBlank() && rows.isNotEmpty()) {
                        rows[rows.size - 1][cellCol] = resolved
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseDate(text: String): JDate? {
        val clean = text.toLatinDigits().trim().replace('-', '/').replace('.', '/')
        return Jalali.parse(clean)
    }

    private fun parseTime(text: String): Pair<Int, Int> {
        val clean = text.toLatinDigits().trim()
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val m = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h to m
    }

    fun toEvent(row: Map<String, String>): EventEntity? {
        val title = (row["عنوان"] ?: "").trim()
        if (title.isEmpty()) return null
        val date = parseDate(row["تاریخ"] ?: "") ?: return null
        val (h, m) = parseTime(row["ساعت"] ?: "")
        val typeText = row["نوع"] ?: ""
        val eventType = when {
            typeText.contains("دادگاه") -> EventType.COURT
            typeText.contains("تجدیدنظر") -> EventType.APPEAL
            else -> EventType.NORMAL
        }
        val repeatText = row["تکرار"] ?: ""
        val repeatType = when {
            repeatText.contains("هفته") -> RepeatType.WEEKLY
            repeatText.contains("ماه") -> RepeatType.MONTHLY
            repeatText.contains("روز") -> RepeatType.DAILY
            else -> RepeatType.NONE
        }
        val end = if (repeatType == RepeatType.NONE) null else parseDate(row["پایان تکرار"] ?: "")
        val color = runCatching {
            0xFF000000.toInt() or Integer.parseInt((row["رنگ"] ?: "").toLatinDigits().trim().removePrefix("#"), 16)
        }.getOrDefault(0xFF6366F1.toInt())
        return EventEntity(
            title = title,
            description = (row["توضیح"] ?: "").trim(),
            location = (row["مکان"] ?: "").trim(),
            jy = date.jy,
            jm = date.jm,
            jd = date.jd,
            hour = h,
            minute = m,
            color = color,
            eventType = eventType,
            caseNumber = (row["شماره پرونده"] ?: "").trim(),
            courtBranch = (row["شعبه"] ?: "").trim(),
            client = (row["موکل"] ?: "").trim(),
            caseSubject = (row["موضوع پرونده"] ?: "").trim(),
            rulingDate = (row["تاریخ ابلاغ رای"] ?: "").trim(),
            repeatType = repeatType,
            repeatEndJy = end?.jy ?: 0,
            repeatEndJm = end?.jm ?: 0,
            repeatEndJd = end?.jd ?: 0
        )
    }
}
