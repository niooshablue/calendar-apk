package ir.niooshablue.calendarapk.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import kotlinx.coroutines.launch

private const val BASE_YEAR = 1350
private const val LAST_YEAR = 1500
val eventColorPalette = intArrayOf(
    0xFFEF4444.toInt(), 0xFFEC4899.toInt(), 0xFF8B5CF6.toInt(), 0xFF6366F1.toInt(),
    0xFF3B82F6.toInt(), 0xFF14B8A6.toInt(), 0xFF22C55E.toInt(), 0xFFF59E0B.toInt()
)
private const val MIN_FRACTION = 0.42f

fun newEventTemplate(d: JDate): EventEntity = EventEntity(
    id = 0L,
    jy = d.jy,
    jm = d.jm,
    jd = d.jd,
    hour = 9,
    minute = 0,
    color = eventColorPalette[3]
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(vm: AppViewModel, pad: PaddingValues) {
    val events by vm.events.collectAsState()
    val today = remember { Jalali.today() }
    var selected by remember { mutableStateOf(today) }
    var editorEvent by remember { mutableStateOf<EventEntity?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<EventEntity?>(null) }

    fun pageIndex(d: JDate) = (d.jy - BASE_YEAR) * 12 + d.jm - 1
    fun pageDate(idx: Int): JDate {
        val jy = BASE_YEAR + idx / 12
        val jm = idx % 12 + 1
        return JDate(jy, jm, 1)
    }

    val pagerState = rememberPagerState(initialPage = pageIndex(today)) {
        (LAST_YEAR - BASE_YEAR) * 12
    }
    val scope = rememberCoroutineScope()
    val expand = remember { Animatable(MIN_FRACTION) }
    val density = LocalDensity.current

    val currentMonth = pageDate(pagerState.currentPage)

    LaunchedEffect(pagerState.currentPage) {
        val cm = pageDate(pagerState.currentPage)
        val maxDay = Jalali.monthLength(cm.jy, cm.jm)
        if (selected.jy != cm.jy || selected.jm != cm.jm) {
            selected = JDate(cm.jy, cm.jm, minOf(selected.jd, maxDay))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad)
    ) {
        val fullH = maxHeight
        val calHeight = fullH * expand.value

        Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(calHeight)
                .background(
                    MaterialTheme.colorScheme.surface,
                    RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = dragAmount / size.height.toFloat() * expand.value
                            val target = (expand.value + delta).coerceIn(MIN_FRACTION, 1f)
                            scope.launch { expand.snapTo(target) }
                        },
                        onDragEnd = {
                            scope.launch {
                                val target =
                                    if (expand.value > (MIN_FRACTION + 1f) / 2f) 1f else MIN_FRACTION
                                expand.animateTo(
                                    target,
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    scope.launch {
                        if (pagerState.currentPage > 0) {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                }) { Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "ماه قبل") }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showMonthPicker = true },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        Jalali.monthTitle(currentMonth.jy, currentMonth.jm),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "برای تغییر ماه یا سال لمس کنید",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = {
                    scope.launch {
                        if (pagerState.currentPage < (LAST_YEAR - BASE_YEAR) * 12 - 1) {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                }) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد") }

                IconButton(onClick = {
                    scope.launch {
                        val target = if (expand.value > (MIN_FRACTION + 1f) / 2f) MIN_FRACTION else 1f
                        expand.animateTo(
                            target,
                            spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }) {
                    Icon(
                        if (expand.value > (MIN_FRACTION + 1f) / 2f) Icons.Filled.ExpandLess
                        else Icons.Filled.ExpandMore,
                        contentDescription = "بزرگ‌نمایی تقویم"
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Jalali.weekDaysShort.forEachIndexed { i, d ->
                    Text(
                        d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (i == 6) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                MonthGrid(
                    month = pageDate(page),
                    events = events,
                    selected = selected,
                    today = today,
                    onSelect = { selected = it }
                )
            }
        }

        EventsPanel(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
            events = events,
            onEdit = { editorEvent = it },
            onDuplicate = { vm.duplicateEvent(it) },
            onDelete = { deleteCandidate = it }
        )
        }

        ExtendedFloatingActionButton(
            onClick = { editorEvent = newEventTemplate(selected) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("رویداد جدید")
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initial = currentMonth,
            onDismiss = { showMonthPicker = false },
            onPick = { d ->
                showMonthPicker = false
                selected = JDate(d.jy, d.jm, minOf(selected.jd, Jalali.monthLength(d.jy, d.jm)))
                scope.launch { pagerState.animateScrollToPage(pageIndex(d)) }
            }
        )
    }

    editorEvent?.let { initial ->
        EventEditorDialog(
            initial = initial,
            isNew = initial.id == 0L,
            vm = vm,
            onDismiss = { editorEvent = null }
        )
    }

    deleteCandidate?.let { e ->
        ConfirmDialog(
            title = "حذف رویداد",
            message = "رویداد «${e.title}» حذف شود؟",
            confirmLabel = "حذف",
            onConfirm = { vm.deleteEvent(e) },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MonthGrid(
    month: JDate,
    events: List<EventEntity>,
    selected: JDate,
    today: JDate,
    onSelect: (JDate) -> Unit
) {
    val byDay = remember(month.jy, month.jm, events) {
        events.filter { it.jy == month.jy && it.jm == month.jm }.groupBy { it.jd }
    }
    val len = Jalali.monthLength(month.jy, month.jm)
    val first = Jalali.weekdayIndex(month.jy, month.jm, 1)
    val cells: List<Int> = List(first) { 0 } + (1..len).toList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                week.forEach { day ->
                    if (day == 0) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(
                            day = day,
                            month = month,
                            dayEvents = byDay[day] ?: emptyList(),
                            selected = selected,
                            today = today,
                            onSelect = onSelect
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun androidx.compose.foundation.layout.RowScope.DayCell(
    day: Int,
    month: JDate,
    dayEvents: List<EventEntity>,
    selected: JDate,
    today: JDate,
    onSelect: (JDate) -> Unit
) {
    val isToday = today.jy == month.jy && today.jm == month.jm && today.jd == day
    val isSelected = selected.jy == month.jy && selected.jm == month.jm && selected.jd == day
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .clickable { onSelect(month.withDay(day)) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                day.toFa(),
                fontSize = 14.sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Spacer(Modifier.height(3.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            dayEvents.take(3).forEach { e ->
                Box(
                    modifier = Modifier
                        .size(width = 20.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(e.color))
                )
            }
        }
        Spacer(Modifier.height(3.dp))
    }
}

@Composable
fun MonthYearPickerDialog(
    initial: JDate,
    onDismiss: () -> Unit,
    onPick: (JDate) -> Unit
) {
    var year by remember { mutableStateOf(initial.jy) }
    var month by remember { mutableStateOf(initial.jm) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب ماه و سال") },
        text = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { if (year > 1300) year-- }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                    Text(
                        year.toFa(),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { if (year < 1500) year++ }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = null)
                    }
                }
                Spacer(Modifier.height(8.dp))
                for (r in 0 until 4) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 3) {
                            val m = r * 3 + c + 1
                            val isSel = m == month
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { month = m }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    Jalali.monthNames[m - 1],
                                    fontSize = 12.sp,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(JDate(year, month, 1)); onDismiss() }) { Text("انتخاب") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
