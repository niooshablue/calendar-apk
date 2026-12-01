package ir.niooshablue.calendarapk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa

private sealed class RowItem {
    data class MonthHeader(val text: String) : RowItem()
    data class DayHeader(val text: String) : RowItem()
    data class Event(val e: EventEntity) : RowItem()
}

private fun matchesQuery(e: EventEntity, q: String): Boolean =
    q.isBlank() || listOf(
        e.title, e.description, e.location, e.caseNumber,
        e.client, e.caseSubject, e.courtBranch, e.rulingDate
    ).any { it.contains(q, ignoreCase = true) }

private fun buildRows(events: List<EventEntity>, query: String): List<RowItem> {
    val filtered = events.filter { matchesQuery(it, query) }
        .sortedWith(compareBy({ it.jy }, { it.jm }, { it.jd }, { it.hour }, { it.minute }))
    val rows = mutableListOf<RowItem>()
    var lastMonth = ""
    var lastDay = ""
    for (e in filtered) {
        val monthKey = "${e.jy}-${e.jm}"
        if (monthKey != lastMonth) {
            rows += RowItem.MonthHeader(Jalali.monthTitle(e.jy, e.jm))
            lastMonth = monthKey
            lastDay = ""
        }
        val dayKey = "${e.jy}-${e.jm}-${e.jd}"
        if (dayKey != lastDay) {
            val wd = Jalali.weekdayName(e.jy, e.jm, e.jd)
            rows += RowItem.DayHeader("$wd ${e.jd.toFa()} ${Jalali.monthNames[e.jm - 1]}")
            lastDay = dayKey
        }
        rows += RowItem.Event(e)
    }
    return rows
}

@Composable
fun EventsPanel(
    modifier: Modifier = Modifier,
    events: List<EventEntity>,
    onEdit: (EventEntity) -> Unit,
    onDuplicate: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val rows = remember(events, query) { buildRows(events, query) }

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
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${events.size.toFa()} رویداد",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("جستجو در رویدادها...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        if (rows.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Filled.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (query.isBlank()) "هنوز رویدادی ثبت نشده است"
                    else "رویدادی برای جستجوی شما یافت نشد",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp)
            ) {
                items(rows) { row ->
                    when (row) {
                        is RowItem.MonthHeader -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                row.text,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                        }
                        is RowItem.DayHeader -> Text(
                            row.text,
                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        is RowItem.Event -> EventCard(
                            e = row.e,
                            onClick = { onEdit(row.e) },
                            onDuplicate = { onDuplicate(row.e) },
                            onDelete = { onDelete(row.e) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LazyItemScope.EventCard(
    e: EventEntity,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .animateItem(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(e.color))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        e.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (e.eventType != EventType.NORMAL) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (e.eventType == EventType.COURT) "دادگاه" else "تجدیدنظرخواهی",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    buildString {
                        append("ساعت ${formatTime(e.hour, e.minute)}")
                        if (e.location.isNotBlank()) append(" • ${e.location}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val info = when (e.eventType) {
                    EventType.COURT -> listOf(
                        if (e.courtBranch.isNotBlank()) "شعبه ${e.courtBranch}" else null,
                        if (e.caseNumber.isNotBlank()) "پرونده ${e.caseNumber}" else null,
                        if (e.client.isNotBlank()) "موکل: ${e.client}" else null
                    ).filterNotNull().joinToString(" • ")
                    EventType.APPEAL -> listOf(
                        if (e.caseNumber.isNotBlank()) "پرونده ${e.caseNumber}" else null,
                        if (e.client.isNotBlank()) "موکل: ${e.client}" else null,
                        if (e.rulingDate.isNotBlank()) "ابلاغ: ${e.rulingDate.toFa()}" else null
                    ).filterNotNull().joinToString(" • ")
                    else -> ""
                }
                if (info.isNotBlank()) {
                    Text(
                        info,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDuplicate) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "تکثیر",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "حذف",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
