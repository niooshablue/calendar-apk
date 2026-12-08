package ir.niooshablue.calendarapk.ui

import androidx.compose.material.icons.filled.CalendarMonth

import androidx.compose.foundation.layout.widthIn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.data.ReminderType
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.scheduling.ReminderScheduler

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EventEditorDialog(
    initial: EventEntity,
    isNew: Boolean,
    occurrence: JDate? = null,
    onSave: (EventEntity) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDuplicateTo: (EventEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var location by remember { mutableStateOf(initial.location) }
    var eventType by remember { mutableStateOf(initial.eventType) }
    var caseNumber by remember { mutableStateOf(initial.caseNumber) }
    var courtBranch by remember { mutableStateOf(initial.courtBranch) }
    var client by remember { mutableStateOf(initial.client) }
    var caseSubject by remember { mutableStateOf(initial.caseSubject) }
    var rulingDate by remember { mutableStateOf(initial.rulingDate) }
    var courseName by remember { mutableStateOf(initial.courseName) }
    var date by remember { mutableStateOf(JDate(initial.jy, initial.jm, initial.jd)) }
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }
    var color by remember { mutableIntStateOf(initial.color) }
    var rem1Type by remember { mutableIntStateOf(initial.rem1Type) }
    var rem1Millis by remember { mutableLongStateOf(initial.rem1Millis) }
    var rem2Type by remember { mutableIntStateOf(initial.rem2Type) }
    var rem2Millis by remember { mutableLongStateOf(initial.rem2Millis) }
    var repeatType by remember { mutableIntStateOf(initial.repeatType) }
    var repeatEnd by remember {
        mutableStateOf(if (initial.repeatEndJy == 0) null else JDate(initial.repeatEndJy, initial.repeatEndJm, initial.repeatEndJd))
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var customFor by remember { mutableIntStateOf(0) }
    var showCustomDate by remember { mutableStateOf(false) }
    var showCustomTime by remember { mutableStateOf(false) }
    var customDate by remember { mutableStateOf(Jalali.today()) }

    // برای امتحان، اگر عنوان خالی بماند از نام درس ساخته می‌شود
    fun effectiveTitle(): String = title.trim().ifBlank {
        if (eventType == EventType.EXAM && courseName.isNotBlank()) "امتحان " + courseName.trim() else ""
    }

    fun current(): EventEntity = initial.copy(
        title = effectiveTitle(),
        description = description.trim(),
        location = location.trim(),
        eventType = eventType,
        caseNumber = caseNumber.trim(),
        courtBranch = courtBranch.trim(),
        client = client.trim(),
        caseSubject = caseSubject.trim(),
        rulingDate = rulingDate.trim(),
        courseName = if (eventType == EventType.EXAM) courseName.trim() else initial.courseName,
        jy = date.jy,
        jm = date.jm,
        jd = date.jd,
        hour = hour,
        minute = minute,
        color = color,
        rem1Type = rem1Type,
        rem1Millis = if (rem1Type == ReminderType.CUSTOM) rem1Millis else 0L,
        rem2Type = rem2Type,
        rem2Millis = if (rem2Type == ReminderType.CUSTOM) rem2Millis else 0L,
        repeatType = repeatType,
        repeatEndJy = repeatEnd?.jy ?: 0,
        repeatEndJm = repeatEnd?.jm ?: 0,
        repeatEndJd = repeatEnd?.jd ?: 0
    )

    Box {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن")
                    }
                    Text(
                        if (isNew) "رویداد جدید" else "ویرایش رویداد",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        // در حالت افقی و تبلت، فرم بیش از حد پهن نشود
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("نوع رویداد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = eventType == EventType.NORMAL,
                            onClick = { eventType = EventType.NORMAL },
                            label = { Text("عادی") }
                        )
                        FilterChip(
                            selected = eventType == EventType.COURT,
                            onClick = { eventType = EventType.COURT },
                            label = { Text("جلسه دادگاه") }
                        )
                        FilterChip(
                            selected = eventType == EventType.APPEAL,
                            onClick = { eventType = EventType.APPEAL },
                            label = { Text("تجدیدنظرخواهی") }
                        )
                        FilterChip(
                            selected = eventType == EventType.EXAM,
                            onClick = { eventType = EventType.EXAM },
                            label = { Text("امتحان") }
                        )
                    }
                    if (eventType == EventType.EXAM) {
                        OutlinedTextField(
                            value = courseName,
                            onValueChange = { courseName = it },
                            label = { Text("نام درس") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = Jalali.format(date),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("تاریخ امتحان") },
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = "انتخاب تاریخ امتحان")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (eventType == EventType.COURT || eventType == EventType.APPEAL) {
                        OutlinedTextField(
                            value = caseNumber,
                            onValueChange = { caseNumber = it },
                            label = { Text("شماره پرونده") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (eventType == EventType.COURT) {
                        OutlinedTextField(
                            value = courtBranch,
                            onValueChange = { courtBranch = it },
                            label = { Text("شعبه") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (eventType == EventType.COURT || eventType == EventType.APPEAL) {
                        OutlinedTextField(
                            value = client,
                            onValueChange = { client = it },
                            label = { Text("موکل") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = caseSubject,
                            onValueChange = { caseSubject = it },
                            label = { Text("موضوع پرونده") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (eventType == EventType.APPEAL) {
                        OutlinedTextField(
                            value = rulingDate,
                            onValueChange = { rulingDate = it },
                            label = { Text("تاریخ ابلاغ رای") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیح") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("مکان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تاریخ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Jalali.longFormat(date), style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(onClick = { showDatePicker = true }) { Text("تغییر تاریخ") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ساعت", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTime(hour, minute), style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(onClick = { showTimePicker = true }) { Text("تغییر ساعت") }
                    }

                    Text("رنگ رویداد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        eventColorPalette.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        width = if (color == c) 3.dp else 0.dp,
                                        color = if (color == c) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { color = c }
                            )
                        }
                    }

                    Text("تکرار", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = repeatType == RepeatType.NONE,
                            onClick = { repeatType = RepeatType.NONE },
                            label = { Text("بدون تکرار") }
                        )
                        FilterChip(
                            selected = repeatType == RepeatType.DAILY,
                            onClick = { repeatType = RepeatType.DAILY },
                            label = { Text("هر روز") }
                        )
                        FilterChip(
                            selected = repeatType == RepeatType.WEEKLY,
                            onClick = { repeatType = RepeatType.WEEKLY },
                            label = { Text("هر هفته") }
                        )
                        FilterChip(
                            selected = repeatType == RepeatType.MONTHLY,
                            onClick = { repeatType = RepeatType.MONTHLY },
                            label = { Text("هر ماه") }
                        )
                    }
                    if (repeatType != RepeatType.NONE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("تاریخ پایان تکرار", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    repeatEnd?.text() ?: "بدون پایان (تا ابد)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            OutlinedButton(onClick = { showEndDatePicker = true }) { Text("انتخاب") }
                        }
                    }

                    Text("یادآوری‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "در زمان رویداد همیشه نوتیفیکیشن ارسال می‌شود؛ حداکثر ۲ یادآوری اضافه:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ReminderSlot(
                        label = "یادآوری اول",
                        type = rem1Type,
                        millis = rem1Millis,
                        onType = { rem1Type = it },
                        onPickCustom = {
                            customFor = 1
                            showCustomDate = true
                        }
                    )
                    ReminderSlot(
                        label = "یادآوری دوم",
                        type = rem2Type,
                        millis = rem2Millis,
                        onType = { rem2Type = it },
                        onPickCustom = {
                            customFor = 2
                            showCustomDate = true
                        }
                    )

                    if (occurrence != null && repeatType != RepeatType.NONE) {
                        Text(
                            "این رویداد تکرارشونده است؛ تغییرات روی همه تکرارها اعمال می‌شود.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDuplicateTo(current().copy(id = 0L, title = (if (title.isBlank()) "رویداد" else title.trim()) + " (کپی)")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("تکثیر") }
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = { onDelete() },
                            modifier = Modifier.weight(1f)
                        ) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    }
                    Button(
                        onClick = { onSave(current()) },
                        enabled = effectiveTitle().isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("ذخیره") }
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliPickerDialog(
            initial = date,
            onDismiss = { showDatePicker = false },
            onPick = {
                date = it
                showDatePicker = false
            }
        )
    }
    if (showTimePicker) {
        AppTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onPick = { h, m ->
                hour = h
                minute = m
                showTimePicker = false
            }
        )
    }
    if (showEndDatePicker) {
        JalaliPickerDialog(
            initial = repeatEnd ?: date,
            onDismiss = { showEndDatePicker = false },
            onPick = {
                repeatEnd = it
                showEndDatePicker = false
            }
        )
    }
    if (showCustomDate) {
        JalaliPickerDialog(
            initial = customDate,
            onDismiss = { showCustomDate = false },
            onPick = {
                customDate = it
                showCustomDate = false
                showCustomTime = true
            }
        )
    }
    if (showCustomTime) {
        AppTimePickerDialog(
            initialHour = 9,
            initialMinute = 0,
            onDismiss = {
                showCustomTime = false
                customFor = 0
            },
            onPick = { h, m ->
                val millis = ReminderScheduler.millisOf(customDate, h, m)
                if (customFor == 1) {
                    rem1Type = ReminderType.CUSTOM
                    rem1Millis = millis
                } else if (customFor == 2) {
                    rem2Type = ReminderType.CUSTOM
                    rem2Millis = millis
                }
                showCustomTime = false
                customFor = 0
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderSlot(
    label: String,
    type: Int,
    millis: Long,
    onType: (Int) -> Unit,
    onPickCustom: () -> Unit
) {
    Column {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = type == ReminderType.NONE,
                onClick = { onType(ReminderType.NONE) },
                label = { Text("بدون") }
            )
            FilterChip(
                selected = type == ReminderType.HOUR_BEFORE,
                onClick = { onType(ReminderType.HOUR_BEFORE) },
                label = { Text("یک ساعت قبل") }
            )
            FilterChip(
                selected = type == ReminderType.DAY_BEFORE,
                onClick = { onType(ReminderType.DAY_BEFORE) },
                label = { Text("یک روز قبل") }
            )
            FilterChip(
                selected = type == ReminderType.CUSTOM,
                onClick = { onPickCustom() },
                label = { Text("سفارشی") }
            )
        }
        if (type == ReminderType.CUSTOM && millis > 0L) {
            Text(
                millisToJalaliText(millis),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
