package ir.niooshablue.calendarapk.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val eventColorPalette = intArrayOf(
    0xFFEF4444.toInt(), 0xFFEC4899.toInt(), 0xFF8B5CF6.toInt(), 0xFF6366F1.toInt(),
    0xFF3B82F6.toInt(), 0xFF14B8A6.toInt(), 0xFF22C55E.toInt(), 0xFFF59E0B.toInt()
)

fun newEventTemplate(d: JDate): EventEntity = EventEntity(
    id = 0L,
    jy = d.jy,
    jm = d.jm,
    jd = d.jd,
    hour = 9,
    minute = 0,
    color = eventColorPalette[3]
)

private data class EditorState(
    val event: EventEntity,
    val isNew: Boolean,
    val occurrence: JDate?
)

@Composable
fun CalendarScreen(
    vm: AppViewModel,
    pad: androidx.compose.foundation.layout.PaddingValues,
    holidaysEnabled: Boolean,
    lunarOffset: Int = 0
) {
    val events by vm.events.collectAsState()
    val today = remember { Jalali.today() }
    var selected by remember { mutableStateOf(today) }
    var month by remember { mutableStateOf(today.withDay(1)) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var editorState by remember { mutableStateOf<EditorState?>(null) }
    var deleteTarget by remember { mutableStateOf<Pair<EventEntity, JDate?>?>(null) }
    var scrollRequest by remember { mutableStateOf<Pair<JDate, Int>?>(null) }
    val scope = rememberCoroutineScope()
    var view by remember { mutableFloatStateOf(1f) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }

    fun animateView(target: Float) {
        animJob?.cancel()
        animJob = scope.launch {
            val t = target.coerceIn(0f, 2f)
            val anim = Animatable(view)
            val sync = launch { snapshotFlow { anim.value }.collect { view = it.coerceIn(0f, 2f) } }
            anim.animateTo(
                t,
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            sync.cancel()
            view = t
        }
    }

    fun weekIndexFor(m: JDate): Int {
        if (selected.jy != m.jy || selected.jm != m.jm) return 0
        val len = Jalali.monthLength(m.jy, m.jm)
        val first = Jalali.weekdayIndex(m.jy, m.jm, 1)
        return (first + selected.jd - 1) / 7
    }

    fun changeMonth(delta: Int) {
        val m = if (delta > 0) month.nextMonth() else month.prevMonth()
        month = m.withDay(1)
        selected = JDate(m.jy, m.jm, minOf(selected.jd, Jalali.monthLength(m.jy, m.jm)))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(pad)) {
        val rowH = maxHeight / 14f
        val headerH = 52.dp
        val weekdayH = 24.dp
        val weeksCount = with(month) {
            val len = Jalali.monthLength(jy, jm)
            val first = Jalali.weekdayIndex(jy, jm, 1)
            (first + len + 6) / 7
        }
        val dragRange = with(density) { (rowH * 0.85f).toPx() }
        val weekF = view.coerceIn(0f, 1f)
        val fullF = (view - 1f).coerceIn(0f, 1f)
        val maxGridH = maxHeight - headerH - weekdayH
        val monthGridH = rowH * (1f + (weeksCount - 1) * weekF)
        val gridH = monthGridH + (maxGridH - monthGridH) * fullF
        val cellH = rowH + (maxGridH - rowH * weeksCount) / weeksCount * fullF
        val corner = 26.dp * (1f - fullF)
        val calShape = RoundedCornerShape(bottomStart = corner, bottomEnd = corner)
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerH + weekdayH + gridH)
                    .shadow(8.dp * (1f - fullF) + 2.dp, calShape)
                    .background(MaterialTheme.colorScheme.surface, calShape)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            animJob?.cancel()
                            view = (view + delta / dragRange).coerceIn(0f, 2f)
                        },
                        onDragStopped = { velocity ->
                            val target = when {
                                velocity > 550f -> if (view < 0.5f) 1f else 2f
                                velocity < -550f -> if (view > 1.5f) 1f else 0f
                                else -> view.roundToInt().toFloat().coerceIn(0f, 2f)
                            }
                            animateView(target)
                        }
                    )
                    .focusRequester(focusRequester)
                    .focusable()
                    .onKeyEvent { e ->
                        if (e.type == KeyEventType.KeyUp) {
                            when (e.key) {
                                Key.DirectionLeft -> { changeMonth(1); true }
                                Key.DirectionRight -> { changeMonth(-1); true }
                                else -> false
                            }
                        } else false
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerH)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { changeMonth(1) }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "ماه بعد")
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showMonthPicker = true },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            Jalali.monthTitle(month.jy, month.jm),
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
                    IconButton(onClick = { changeMonth(-1) }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "ماه قبل")
                    }
                    IconButton(onClick = {
                        selected = today
                        month = today.withDay(1)
                    }) {
                        Icon(Icons.Filled.Today, contentDescription = "امروز")
                    }
                    IconButton(onClick = { animateView(if (view > 1.5f) 1f else 2f) }) {
                        Icon(
                            if (view > 1.5f) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = "تغییر نمای تقویم"
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(weekdayH)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridH)
                        .clipToBounds()
                        .pointerInput(Unit) {
                            var acc = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    acc += dragAmount
                                },
                                onDragEnd = {
                                    val threshold = size.width / 4f
                                    if (acc > threshold) changeMonth(1)
                                    else if (acc < -threshold) changeMonth(-1)
                                    acc = 0f
                                }
                            )
                        }
                ) {
                    AnimatedContent(
                        targetState = month,
                        label = "month",
                        transitionSpec = {
                            val forward =
                                Recurrence.sortKey(targetState) > Recurrence.sortKey(initialState)
                            val move = tween<IntOffset>(230, easing = FastOutSlowInEasing)
                            val fadeInSpec = tween<Float>(190, easing = FastOutSlowInEasing)
                            val fadeOutSpec = tween<Float>(130, easing = FastOutSlowInEasing)
                            if (forward) {
                                (slideInHorizontally(move) { it } + fadeIn(fadeInSpec)) togetherWith
                                    (slideOutHorizontally(move) { -it } + fadeOut(fadeOutSpec))
                            } else {
                                (slideInHorizontally(move) { -it } + fadeIn(fadeInSpec)) togetherWith
                                    (slideOutHorizontally(move) { it } + fadeOut(fadeOutSpec))
                            }
                        }
                    ) { m ->
                        MonthGrid(
                            month = m,
                            events = events,
                            selected = selected,
                            today = today,
                            holidaysEnabled = holidaysEnabled,
                            lunarOffset = lunarOffset,
                            expanded = weekF,
                            full = fullF,
                            weekIndex = weekIndexFor(m),
                            rowH = cellH,
                            onSelect = { d ->
                                selected = d
                                scrollRequest = d to ((scrollRequest?.second ?: 0) + 1)
                            }
                        )
                    }
                }
            }

            EventsPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .alpha(1f - fullF),
                events = events,
                scrollRequest = scrollRequest,
                holidaysEnabled = holidaysEnabled,
                lunarOffset = lunarOffset,
                onEdit = { e, d -> editorState = EditorState(e, false, d) },
                onCopy = { e ->
                    editorState = EditorState(
                        e.copy(id = 0L, title = e.title + " (کپی)"),
                        true,
                        null
                    )
                },
                onDelete = { e, d -> deleteTarget = e to d }
            )
        }

        ExtendedFloatingActionButton(
            onClick = { editorState = EditorState(newEventTemplate(selected), true, null) },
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

        val shownEditor = remember { mutableStateOf<EditorState?>(null) }
        if (editorState != null) shownEditor.value = editorState
        AnimatedVisibility(
            visible = editorState != null,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeOut()
        ) {
            shownEditor.value?.let { st ->
                EventEditorDialog(
                    initial = st.event,
                    isNew = st.isNew,
                    occurrence = st.occurrence,
                    onSave = {
                        vm.saveEvent(it)
                        editorState = null
                    },
                    onDelete = if (st.event.id != 0L) {
                        {
                            deleteTarget = st.event to st.occurrence
                            editorState = null
                        }
                    } else null,
                    onDuplicateTo = { copy -> editorState = EditorState(copy, true, null) },
                    onDismiss = { editorState = null }
                )
            }
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            initial = month,
            onDismiss = { showMonthPicker = false },
            onPick = { d ->
                showMonthPicker = false
                month = d
                selected = JDate(d.jy, d.jm, minOf(selected.jd, Jalali.monthLength(d.jy, d.jm)))
            }
        )
    }

    deleteTarget?.let { (e, occ) ->
        if (e.repeatType != RepeatType.NONE) {
            RecurringDeleteDialog(
                onDeleteAll = { vm.deleteEvent(e) },
                onDeleteOne = { vm.deleteSingleOccurrence(e, occ ?: JDate(e.jy, e.jm, e.jd)) },
                onDismiss = { deleteTarget = null }
            )
        } else {
            ConfirmDialog(
                title = "حذف رویداد",
                message = "رویداد «${e.title}» حذف شود؟",
                confirmLabel = "حذف",
                onConfirm = { vm.deleteEvent(e) },
                onDismiss = { deleteTarget = null }
            )
        }
    }
}

@Composable
fun MonthGrid(
    month: JDate,
    events: List<EventEntity>,
    selected: JDate,
    today: JDate,
    holidaysEnabled: Boolean,
    lunarOffset: Int,
    expanded: Float,
    full: Float,
    weekIndex: Int,
    rowH: Dp,
    onSelect: (JDate) -> Unit
) {
    val len = Jalali.monthLength(month.jy, month.jm)
    val first = Jalali.weekdayIndex(month.jy, month.jm, 1)
    val cells: List<Int> = List(first) { 0 } + (1..len).toList()
    val weeks = cells.chunked(7)

    val byDay = remember(month, events) {
        val ms = month.withDay(1)
        val me = month.withDay(len)
        events.flatMap { e -> Recurrence.occurrences(e, ms, me).map { e to it } }
            .groupBy { it.second.jd }
    }
    val holidayMap = remember(month, holidaysEnabled, lunarOffset) {
        if (!holidaysEnabled) emptyMap()
        else (1..len).mapNotNull { d ->
            Holidays.of(month.jy, month.jm, d, lunarOffset)?.let { d to it }
        }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
            .offset(y = rowH * -(weekIndex * (1f - expanded)))
    ) {
        weeks.forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowH),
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
                            holiday = holidayMap[day],
                            expanded = expanded,
                            full = full,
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
fun RowScope.DayCell(
    day: Int,
    month: JDate,
    dayEvents: List<Pair<EventEntity, JDate>>,
    selected: JDate,
    today: JDate,
    holiday: String?,
    expanded: Float,
    full: Float,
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
                when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    holiday != null -> MaterialTheme.colorScheme.error.copy(alpha = 0.07f)
                    else -> Color.Transparent
                }
            )
            .clickable { onSelect(month.withDay(day)) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(30.dp + 10.dp * full)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (isToday && !isSelected) Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                day.toFa(),
                fontSize = (13f + 4f * full).sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                    holiday != null -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        if (expanded > 0.55f) {
            dayEvents.take(if (full > 0.5f) 3 else 2).forEach { (e, _) ->
                Text(
                    e.title,
                    fontSize = (9f + 4f * full).sp,
                    lineHeight = (12f + 5f * full).sp,
                    maxLines = if (full > 0.5f) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(horizontal = 1.dp, vertical = 1.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(e.color))
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                )
            }
            if (holiday != null) {
                Text(
                    holiday,
                    fontSize = (8f + 3f * full).sp,
                    lineHeight = (10f + 4f * full).sp,
                    maxLines = if (full > 0.5f) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp)
                )
            }
        } else {
            Spacer(Modifier.height(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                dayEvents.take(3).forEach { (e, _) ->
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(e.color))
                    )
                }
            }
        }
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
            androidx.compose.material3.TextButton(onClick = { onPick(JDate(year, month, 1)); onDismiss() }) { Text("انتخاب") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
