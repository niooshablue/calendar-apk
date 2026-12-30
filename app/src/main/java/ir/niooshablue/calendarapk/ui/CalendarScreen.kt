package ir.niooshablue.calendarapk.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.jalali.Holidays
import ir.niooshablue.calendarapk.jalali.Occasions
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import ir.niooshablue.calendarapk.nav.AppNav
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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

// ── صفحه‌بندی ماه‌ها: هر صفحهٔ Pager یک ماه از ۱۳۰۰ تا ۱۵۰۰ است ──
private const val FIRST_YEAR = 1300
private const val LAST_YEAR = 1500
private const val MONTH_PAGE_COUNT = (LAST_YEAR - FIRST_YEAR + 1) * 12

private fun monthToPage(d: JDate): Int =
    ((d.jy - FIRST_YEAR) * 12 + d.jm - 1).coerceIn(0, MONTH_PAGE_COUNT - 1)

private fun pageToMonth(page: Int): JDate =
    JDate(FIRST_YEAR + page / 12, page % 12 + 1, 1)

private val gregorianMonthNames = listOf(
    "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
    "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
)

/** زیرعنوان میلادی ماه، مثل «نوامبر – دسامبر ۲۰۲۶» */
private fun gregorianSubtitle(m: JDate): String {
    val len = Jalali.monthLength(m.jy, m.jm)
    val a = Jalali.toGregorian(m.jy, m.jm, 1)
    val b = Jalali.toGregorian(m.jy, m.jm, len)
    val first = gregorianMonthNames[a[1] - 1]
    val last = gregorianMonthNames[b[1] - 1]
    return if (a[0] == b[0]) "$first – $last ${b[0].toFa()}"
    else "$first ${a[0].toFa()} – $last ${b[0].toFa()}"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    vm: AppViewModel,
    pad: PaddingValues,
    holidaysEnabled: Boolean,
    lunarOffset: Int = 0,
    occasionsEnabled: Boolean = true,
    navRequest: AppNav.Request? = null,
    onNavHandled: (AppNav.Request) -> Unit = {}
) {
    val events by vm.events.collectAsState()
    val today = remember { Jalali.today() }
    var selected by remember { mutableStateOf(today) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var editorState by remember { mutableStateOf<EditorState?>(null) }
    var deleteTarget by remember { mutableStateOf<Pair<EventEntity, JDate?>?>(null) }
    var scrollRequest by remember { mutableStateOf<Pair<JDate, Int>?>(null) }
    val scope = rememberCoroutineScope()
    var view by remember { mutableFloatStateOf(1f) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current

    // HorizontalPager جهت RTL را خودش رعایت می‌کند: ماه بعد در سمت چپ است،
    // پس کشیدن انگشت به راست → ماه بعد، کشیدن به چپ → ماه قبل.
    // صفحه همراه انگشت حرکت می‌کند و با رها کردن به‌نرمی جا می‌افتد.
    val pagerState = rememberPagerState(initialPage = monthToPage(today)) { MONTH_PAGE_COUNT }
    val month = pageToMonth(pagerState.currentPage)
    val isCurrentMonth = month.jy == today.jy && month.jm == today.jm

    // وقتی ماه عوض شد (بعد از توقف کامل)، روز انتخاب‌شده را به همان ماه منتقل کن
    LaunchedEffect(pagerState) {
        var first = true
        snapshotFlow { pagerState.settledPage }.collect { p ->
            val m = pageToMonth(p)
            if (selected.jy != m.jy || selected.jm != m.jm) {
                selected = JDate(m.jy, m.jm, minOf(selected.jd, Jalali.monthLength(m.jy, m.jm)))
            }
            if (!first) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            first = false
        }
    }

    // باز شدن از نوتیفیکیشن یا ویجت: رفتن به تاریخ و نمایش همان رویداد
    LaunchedEffect(navRequest) {
        val req = navRequest ?: return@LaunchedEffect
        req.date?.let { d ->
            selected = d
            scrollRequest = d to ((scrollRequest?.second ?: 0) + 1)
            launch { pagerState.animateScrollToPage(monthToPage(d)) }
        }
        if (req.eventId != 0L) {
            // ممکن است فهرست رویدادها هنوز از دیتابیس نرسیده باشد
            val event = withTimeoutOrNull(4_000L) {
                snapshotFlow { events }.first { list -> list.any { it.id == req.eventId } }
            }?.firstOrNull { it.id == req.eventId }
            if (event != null) {
                val occ = req.date ?: JDate(event.jy, event.jm, event.jd)
                if (req.date == null) {
                    selected = occ
                    scrollRequest = occ to ((scrollRequest?.second ?: 0) + 1)
                    launch { pagerState.animateScrollToPage(monthToPage(occ)) }
                }
                editorState = EditorState(event, false, occ)
            }
        } else if (req.newEvent) {
            editorState = EditorState(newEventTemplate(req.date ?: today), true, null)
        }
        onNavHandled(req)
    }

    fun goToMonth(m: JDate) {
        scope.launch { pagerState.animateScrollToPage(monthToPage(m)) }
    }

    fun changeMonth(delta: Int) {
        scope.launch {
            val target = (pagerState.targetPage + delta).coerceIn(0, MONTH_PAGE_COUNT - 1)
            pagerState.animateScrollToPage(target)
        }
    }

    fun goToday() {
        selected = today
        scrollRequest = today to ((scrollRequest?.second ?: 0) + 1)
        goToMonth(today)
    }

    fun animateView(target: Float) {
        animJob?.cancel()
        animJob = scope.launch {
            val t = target.coerceIn(0f, 2f)
            val anim = Animatable(view)
            val sync = launch { snapshotFlow { anim.value }.collect { view = it.coerceIn(0f, 2f) } }
            anim.animateTo(
                t,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            )
            sync.cancel()
            view = t
        }
    }

    fun toggleView() {
        // چرخه نما: هفتگی → ماهانه → تمام‌صفحه → هفتگی
        val next = (view.roundToInt() + 1) % 3
        if (next == 0) {
            // در نمای هفته، هفته جاری نمایش داده شود
            selected = today
            goToMonth(today)
        }
        animateView(next.toFloat())
    }

    fun weekIndexFor(m: JDate): Int {
        if (selected.jy != m.jy || selected.jm != m.jm) return 0
        val first = Jalali.weekdayIndex(m.jy, m.jm, 1)
        return (first + selected.jd - 1) / 7
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad)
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
        // حالت افقی: تقویم و فهرست رویدادها کنار هم
        val wide = maxWidth > maxHeight && maxWidth >= 480.dp
        val headerH = if (wide) 56.dp else 68.dp
        val weekdayH = if (wide) 26.dp else 30.dp
        val weeksCount = with(month) {
            val len = Jalali.monthLength(jy, jm)
            val first = Jalali.weekdayIndex(jy, jm, 1)
            (first + len + 6) / 7
        }
        // تغییر ۵ به ۶ هفته بدون پرش ارتفاع
        val weeks by animateFloatAsState(weeksCount.toFloat(), tween(260), label = "weeks")
        val maxGridH = maxHeight - headerH - weekdayH - 8.dp
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        val header: @Composable (showToggle: Boolean) -> Unit = { showToggle ->
            CalendarHeader(
                month = month,
                height = headerH,
                view = view,
                showToday = !isCurrentMonth || selected != today,
                showViewToggle = showToggle,
                onPickMonth = { showMonthPicker = true },
                onPrev = { changeMonth(-1) },
                onNext = { changeMonth(1) },
                onToday = { goToday() },
                onToggleView = { toggleView() }
            )
            WeekdayHeader(weekdayH)
        }

        val pager: @Composable (Modifier, Dp, Float, Float) -> Unit = { mod, cellH, weekF, fullF ->
            HorizontalPager(
                state = pagerState,
                key = { it },
                verticalAlignment = Alignment.Top,
                modifier = mod.clipToBounds()
            ) { page ->
                val m = pageToMonth(page)
                MonthGrid(
                    month = m,
                    events = events,
                    selected = selected,
                    today = today,
                    holidaysEnabled = holidaysEnabled,
                    lunarOffset = lunarOffset,
                    occasionsEnabled = occasionsEnabled,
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

        val eventsPanel: @Composable (Modifier) -> Unit = { mod ->
            EventsPanel(
                modifier = mod,
                events = events,
                scrollRequest = scrollRequest,
                holidaysEnabled = holidaysEnabled,
                lunarOffset = lunarOffset,
                occasionsEnabled = occasionsEnabled,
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

        if (wide) {
            // نمای ماهانه کل ارتفاع را پر می‌کند؛ رویدادها در ستون کناری
            val cellH = (maxGridH - 8.dp) / weeks
            val shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .shadow(4.dp, shape, clip = false)
                        .background(MaterialTheme.colorScheme.surface, shape)
                ) {
                    header(false)
                    pager(Modifier.fillMaxWidth().weight(1f), cellH, 1f, 0f)
                }
                eventsPanel(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            val rowH = (maxHeight / 13.5f).coerceIn(44.dp, 60.dp)
            val weekF = view.coerceIn(0f, 1f)
            val fullF = (view - 1f).coerceIn(0f, 1f)
            val monthGridH = rowH * (1f + (weeks - 1f) * weekF) + 8.dp
            val gridH = monthGridH + (maxGridH - monthGridH) * fullF
            val cellH = rowH + ((maxGridH - 8.dp) / weeks - rowH) * fullF
            val corner = 28.dp * (1f - fullF)
            val calShape = RoundedCornerShape(bottomStart = corner, bottomEnd = corner)

            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerH + weekdayH + gridH)
                        .shadow(6.dp * (1f - fullF), calShape, clip = false)
                        .background(MaterialTheme.colorScheme.surface, calShape)
                ) {
                    header(true)
                    pager(Modifier.fillMaxWidth().height(gridH), cellH, weekF, fullF)
                }
                eventsPanel(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .alpha(1f - fullF)
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editorState = EditorState(newEventTemplate(selected), true, null) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("رویداد جدید", fontWeight = FontWeight.SemiBold)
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
                selected = JDate(d.jy, d.jm, minOf(selected.jd, Jalali.monthLength(d.jy, d.jm)))
                goToMonth(d)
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
private fun WeekdayHeader(height: Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Jalali.weekDaysShort.forEachIndexed { i, d ->
            Text(
                d,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (i == 6) MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalendarHeader(
    month: JDate,
    height: Dp,
    view: Float,
    showToday: Boolean,
    showViewToggle: Boolean = true,
    onPickMonth: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onToggleView: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // عنوان ماه (سمت راست در RTL) — لمس برای انتخاب ماه و سال
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPickMonth)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Jalali.monthNames[month.jm - 1],
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    month.jy.toFa(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    Icons.Filled.ArrowDropDown,
                    contentDescription = "انتخاب ماه و سال",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                gregorianSubtitle(month),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        AnimatedVisibility(
            visible = showToday,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f)
        ) {
            Surface(
                onClick = onToday,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("امروز", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // دکمه‌های ماه قبل/بعد در یک کپسول؛ در RTL ماه قبل سمت راست و ماه بعد سمت چپ است
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                }
                IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                }
            }
        }

        if (showViewToggle) IconButton(onClick = onToggleView) {
            // آیکون نمایانگر نمای بعدی است
            val icon = when (view.roundToInt()) {
                0 -> Icons.Filled.CalendarViewMonth
                1 -> Icons.Filled.Fullscreen
                else -> Icons.Filled.CalendarViewWeek
            }
            Icon(icon, contentDescription = "تغییر نمای تقویم", tint = MaterialTheme.colorScheme.primary)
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
    occasionsEnabled: Boolean,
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
    val occasionMap = remember(month, occasionsEnabled) {
        if (!occasionsEnabled) emptyMap()
        else (1..len).mapNotNull { d ->
            Occasions.of(month.jm, d)?.let { d to it }
        }.toMap()
    }
    val gregorianDays = remember(month) {
        (1..len).map { d -> Jalali.toGregorian(month.jy, month.jm, d)[2] }
    }

    // ارتفاع آزاد: همهٔ ردیف‌ها کامل اندازه‌گیری می‌شوند و در نمای هفته
    // فقط هفتهٔ انتخاب‌شده (با جابه‌جایی) دیده می‌شود.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(align = Alignment.Top, unbounded = true)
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
                week.forEachIndexed { col, day ->
                    if (day == 0) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(
                            day = day,
                            month = month,
                            gregorianDay = gregorianDays[day - 1],
                            isFriday = col == 6,
                            dayEvents = byDay[day] ?: emptyList(),
                            selected = selected,
                            today = today,
                            holiday = holidayMap[day],
                            occasion = occasionMap[day],
                            full = full,
                            circle = (rowH - 10.dp).coerceIn(24.dp, 34.dp),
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
    gregorianDay: Int,
    isFriday: Boolean,
    dayEvents: List<Pair<EventEntity, JDate>>,
    selected: JDate,
    today: JDate,
    holiday: String?,
    occasion: String?,
    full: Float,
    circle: Dp = 34.dp,
    onSelect: (JDate) -> Unit
) {
    val isToday = today.jy == month.jy && today.jm == month.jm && today.jd == day
    val isSelected = selected.jy == month.jy && selected.jm == month.jm && selected.jd == day
    val isHoliday = holiday != null || isFriday
    val scheme = MaterialTheme.colorScheme
    val showDetails = full > 0.35f
    val cellShape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 1.5.dp, vertical = 1.5.dp)
            .clip(cellShape)
            .background(
                when {
                    showDetails && isSelected -> scheme.primaryContainer.copy(alpha = 0.55f)
                    showDetails && isHoliday -> scheme.error.copy(alpha = 0.06f)
                    showDetails -> scheme.surfaceVariant.copy(alpha = 0.45f * full)
                    else -> Color.Transparent
                }
            )
            .then(
                if (showDetails && isToday) Modifier.border(1.5.dp, scheme.primary, cellShape)
                else Modifier
            )
            .clickable { onSelect(month.withDay(day)) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (showDetails) Arrangement.Top else Arrangement.Center
    ) {
        if (showDetails) Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(circle + 4.dp * full)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> scheme.primary
                        isToday -> scheme.primary.copy(alpha = 0.14f)
                        else -> Color.Transparent
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                day.toFa(),
                fontSize = (if (circle < 30.dp) 13f else 15f + 2f * full).sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> scheme.onPrimary
                    isToday -> scheme.primary
                    isHoliday -> scheme.error
                    else -> scheme.onSurface
                }
            )
        }

        if (showDetails) {
            Text(
                gregorianDay.toString(),
                fontSize = 9.sp,
                lineHeight = 10.sp,
                color = scheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(2.dp))
            dayEvents.take(3).forEach { (e, _) ->
                Text(
                    e.title,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(e.color))
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                )
            }
            if (dayEvents.size > 3) {
                Text(
                    "+${(dayEvents.size - 3).toFa()}",
                    fontSize = 10.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            if (holiday != null && holiday != "جمعه") {
                Text(
                    holiday,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    color = scheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                )
            } else if (occasion != null) {
                Text(
                    occasion,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    color = scheme.tertiary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                )
            }
        } else {
            // نقطه‌های رنگی رویدادها زیر عدد روز
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.height(6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dayEvents.take(3).forEach { (e, _) ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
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
