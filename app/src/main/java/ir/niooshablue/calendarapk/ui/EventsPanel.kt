package ir.niooshablue.calendarapk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa

private sealed class RowItem {
    abstract val key: String
    abstract val sortKey: Long

    data class Month(
        override val key: String,
        override val sortKey: Long,
        val text: String
    ) : RowItem()

    data class Day(
        override val key: String,
        override val sortKey: Long,
        val d: JDate,
        val text: String,
        val holiday: String?,
        val count: Int
    ) : RowItem()

    data class Event(
        override val key: String,
        override val sortKey: Long,
        val e: EventEntity,
        val d: JDate
    ) : RowItem()
}

private fun matchesQuery(e: EventEntity, q: String): Boolean =
    q.isBlank() || listOf(
        e.title, e.description, e.location, e.caseNumber,
        e.client, e.caseSubject, e.courtBranch, e.rulingDate
    ).any { it.contains(q, ignoreCase = true) }

private fun buildRows(
    events: List<EventEntity>,
    query: String,
    holidaysEnabled: Boolean,
    lunarOffset: Int,
    today: JDate
): List<RowItem> {
    val filtered = events.filter { matchesQuery(it, query) }
    val from = today
    val to = Recurrence.addDays(today, 1095)
    val todayKey = Recurrence.sortKey(today)
    val occs = filtered
        .flatMap { e ->
            val start = JDate(e.jy, e.jm, e.jd)
            if (e.repeatType == RepeatType.NONE && Recurrence.sortKey(start) < todayKey) {
                // رویدادهای بدون تکرار با تاریخ گذشته هم باید در لیست دیده شوند
                if (Recurrence.isExcluded(e, start)) emptyList() else listOf(e to start)
            } else {
                Recurrence.occurrences(e, from, to).map { e to it }
            }
        }
        .sortedWith(
            compareBy(
                { Recurrence.sortKey(it.second) },
                { it.first.hour },
                { it.first.minute },
                { it.first.id }
            )
        )
    val dayCounts = occs.groupBy { Recurrence.dateKey(it.second) }
        .mapValues { it.value.size }
    val rows = mutableListOf<RowItem>()
    var lastMonth = ""
    var lastDay = ""
    for ((e, d) in occs) {
        val monthKey = "${d.jy}-${d.jm}"
        if (monthKey != lastMonth) {
            rows += RowItem.Month(
                "m$monthKey",
                Recurrence.sortKey(d.withDay(1)),
                Jalali.monthTitle(d.jy, d.jm)
            )
            lastMonth = monthKey
            lastDay = ""
        }
        val dayKey = "${d.jy}-${d.jm}-${d.jd}"
        if (dayKey != lastDay) {
            val holiday = if (holidaysEnabled) Holidays.of(d.jy, d.jm, d.jd, lunarOffset) else null
            rows += RowItem.Day(
                "d$dayKey",
                Recurrence.sortKey(d),
                d,
                "${Jalali.weekdayName(d.jy, d.jm, d.jd)} ${d.jd.toFa()} ${Jalali.monthNames[d.jm - 1]}",
                holiday,
                dayCounts[dayKey] ?: 0
            )
            lastDay = dayKey
        }
        rows += RowItem.Event("e${e.id}-$dayKey", Recurrence.sortKey(d), e, d)
    }
    return rows
}

@Composable
fun EventsPanel(
    modifier: Modifier = Modifier,
    events: List<EventEntity>,
    scrollRequest: Pair<JDate, Int>?,
    holidaysEnabled: Boolean,
    lunarOffset: Int,
    onEdit: (EventEntity, JDate) -> Unit,
    onCopy: (EventEntity) -> Unit,
    onDelete: (EventEntity, JDate) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val today = remember { Jalali.today() }
    val rows = remember(events, query, holidaysEnabled, lunarOffset, today) {
        buildRows(events, query, holidaysEnabled, lunarOffset, today)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(scrollRequest) {
        val req = scrollRequest ?: return@LaunchedEffect
        val targetKey = Recurrence.sortKey(req.first)
        val idx = rows.indexOfFirst { it.sortKey >= targetKey }
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outline)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "رویدادها",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${events.size.toFa()} رویداد",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("جستجو در رویدادها…", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )
        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    "رویدادی برای نمایش نیست",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)
            ) {
                items(rows, key = { it.key }, contentType = { it::class.simpleName }) { item ->
                    when (item) {
                        is RowItem.Month -> MonthHeader(item)
                        is RowItem.Day -> DayHeader(item)
                        is RowItem.Event -> EventRow(item, onEdit, onCopy, onDelete)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(item: RowItem.Month) {
    Surface(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 4.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            item.text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun DayHeader(item: RowItem.Day) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            item.text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (item.holiday != null) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface
        )
        if (item.holiday != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                item.holiday,
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            "${item.count.toFa()} رویداد",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LazyItemScope.EventRow(
    item: RowItem.Event,
    onEdit: (EventEntity, JDate) -> Unit,
    onCopy: (EventEntity) -> Unit,
    onDelete: (EventEntity, JDate) -> Unit
) {
    val e = item.e
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .animateItem(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(e.color))
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onEdit(e, item.d) }
            ) {
                Text(
                    e.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        formatTime(e.hour, e.minute),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (e.location.isNotBlank()) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            e.location,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    when (e.eventType) {
                        EventType.COURT -> Text(
                            "دادگاه",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                        EventType.APPEAL -> Text(
                            "تجدیدنظر",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            IconButton(onClick = { onCopy(e) }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "تکثیر",
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onDelete(e, item.d) }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "حذف",
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
