package ir.niooshablue.calendarapk.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.EventType
import ir.niooshablue.calendarapk.data.ReminderType
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditorDialog(
    initial: EventEntity,
    isNew: Boolean,
    vm: AppViewModel,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var location by remember { mutableStateOf(initial.location) }
    var date by remember { mutableStateOf(JDate(initial.jy, initial.jm, initial.jd)) }
    var hour by remember { mutableStateOf(initial.hour) }
    var minute by remember { mutableStateOf(initial.minute) }
    var color by remember { mutableStateOf(initial.color) }
    var type by remember { mutableStateOf(initial.eventType) }
    var caseNumber by remember { mutableStateOf(initial.caseNumber) }
    var courtBranch by remember { mutableStateOf(initial.courtBranch) }
    var client by remember { mutableStateOf(initial.client) }
    var caseSubject by remember { mutableStateOf(initial.caseSubject) }
    var rulingDate by remember { mutableStateOf(initial.rulingDate) }
    var rem1Type by remember { mutableStateOf(initial.rem1Type) }
    var rem1Millis by remember { mutableStateOf(initial.rem1Millis) }
    var rem2Type by remember { mutableStateOf(initial.rem2Type) }
    var rem2Millis by remember { mutableStateOf(initial.rem2Millis) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRulingPicker by remember { mutableStateOf(false) }
    var showRemTypeDialog by remember { mutableStateOf(false) }
    var showRemDatePicker by remember { mutableStateOf(false) }
    var showRemTimePicker by remember { mutableStateOf(false) }
    var remSlot by remember { mutableStateOf(1) }
    var remTempDate by remember { mutableStateOf<Long?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface5(
            modifier = Modifier.fillMaxSize(),
            onDismiss = onDismiss
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isNew) "رویداد جدید" else "ویرایش رویداد",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "بستن")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان رویداد *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Event, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(date.text())
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(formatTime(hour, minute))
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("مکان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Text("رنگ رویداد", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    eventColorPalette.forEach { c ->
                        val selected = c == color
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { color = c }
                        )
                    }
                }

                Text("نوع رویداد", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = type == EventType.NORMAL,
                        onClick = { type = EventType.NORMAL },
                        label = { Text("عادی") }
                    )
                    FilterChip(
                        selected = type == EventType.COURT,
                        onClick = { type = EventType.COURT },
                        label = { Text("جلسه دادگاه") }
                    )
                    FilterChip(
                        selected = type == EventType.APPEAL,
                        onClick = { type = EventType.APPEAL },
                        label = { Text("تجدیدنظرخواهی") }
                    )
                }

                if (type == EventType.COURT) {
                    OutlinedTextField(
                        value = courtBranch,
                        onValueChange = { courtBranch = it },
                        label = { Text("شعبه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = caseNumber,
                        onValueChange = { caseNumber = it },
                        label = { Text("شماره پرونده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = client,
                        onValueChange = { client = it },
                        label = { Text("موکل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = caseSubject,
                        onValueChange = { caseSubject = it },
                        label = { Text("موضوع پرونده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                if (type == EventType.APPEAL) {
                    OutlinedTextField(
                        value = caseNumber,
                        onValueChange = { caseNumber = it },
                        label = { Text("شماره پرونده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = client,
                        onValueChange = { client = it },
                        label = { Text("موکل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = caseSubject,
                        onValueChange = { caseSubject = it },
                        label = { Text("موضوع پرونده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedButton(
                        onClick = { showRulingPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (rulingDate.isBlank()) "انتخاب تاریخ ابلاغ رای"
                            else "تاریخ ابلاغ رای: ${rulingDate.toFa()}"
                        )
                    }
                }

                Text("یادآوری‌ها", style = MaterialTheme.typography.labelLarge)
                Text(
                    "یادآوری زمان برگزاری رویداد همیشه فعال است. حداکثر ۲ یادآوری اضافه می‌توانید تعیین کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(1 to (rem1Type to rem1Millis), 2 to (rem2Type to rem2Millis))
                    .forEach { (slot, pair) ->
                        val (t, m) = pair
                        if (t != ReminderType.NONE) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    reminderLabel(t, m),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                IconButton(onClick = {
                                    if (slot == 1) {
                                        rem1Type = ReminderType.NONE; rem1Millis = 0L
                                    } else {
                                        rem2Type = ReminderType.NONE; rem2Millis = 0L
                                    }
                                }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف یادآوری",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                if (rem1Type == ReminderType.NONE || rem2Type == ReminderType.NONE) {
                    OutlinedButton(
                        onClick = {
                            remSlot = if (rem1Type == ReminderType.NONE) 1 else 2
                            showRemTypeDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن یادآوری")
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val g = Jalali.toGregorian(date.jy, date.jm, date.jd)
                        val evTime = LocalDateTime.of(g[0], g[1], g[2], hour, minute)
                            .atZone(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                        val r1 = when (rem1Type) {
                            ReminderType.HOUR_BEFORE -> evTime - 3_600_000L
                            ReminderType.DAY_BEFORE -> evTime - 86_400_000L
                            ReminderType.CUSTOM -> rem1Millis
                            else -> 0L
                        }
                        val r2 = when (rem2Type) {
                            ReminderType.HOUR_BEFORE -> evTime - 3_600_000L
                            ReminderType.DAY_BEFORE -> evTime - 86_400_000L
                            ReminderType.CUSTOM -> rem2Millis
                            else -> 0L
                        }
                        vm.saveEvent(
                            initial.copy(
                                title = title.trim(),
                                description = description.trim(),
                                location = location.trim(),
                                jy = date.jy,
                                jm = date.jm,
                                jd = date.jd,
                                hour = hour,
                                minute = minute,
                                color = color,
                                eventType = type,
                                caseNumber = caseNumber.trim(),
                                courtBranch = courtBranch.trim(),
                                client = client.trim(),
                                caseSubject = caseSubject.trim(),
                                rulingDate = rulingDate,
                                rem1Type = rem1Type,
                                rem1Millis = r1,
                                rem2Type = rem2Type,
                                rem2Millis = r2
                            )
                        )
                        onDismiss()
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("ذخیره") }
                if (!isNew) {
                    OutlinedButton(
                        onClick = {
                            vm.duplicateEvent(initial)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("تکثیر") }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliPickerDialog(
            initial = date,
            onDismiss = { showDatePicker = false },
            onPick = { date = it }
        )
    }
    if (showTimePicker) {
        AppTimePickerDialog(
            initialHour = hour,
            initialMinute = minute,
            onDismiss = { showTimePicker = false },
            onPick = { h, m -> hour = h; minute = m }
        )
    }
    if (showRulingPicker) {
        JalaliPickerDialog(
            initial = Jalali.parse(rulingDate) ?: Jalali.today(),
            onDismiss = { showRulingPicker = false },
            onPick = { rulingDate = "${it.jy}/${"%02d".format(it.jm)}/${"%02d".format(it.jd)}" }
        )
    }
    if (showRemTypeDialog) {
        AlertDialog(
            onDismissRequest = { showRemTypeDialog = false },
            title = { Text("زمان یادآوری") },
            text = {
                Column {
                    TextButton(onClick = {
                        if (remSlot == 1) rem1Type = ReminderType.HOUR_BEFORE
                        else rem2Type = ReminderType.HOUR_BEFORE
                        showRemTypeDialog = false
                    }) { Text("یک ساعت قبل از رویداد") }
                    TextButton(onClick = {
                        if (remSlot == 1) rem1Type = ReminderType.DAY_BEFORE
                        else rem2Type = ReminderType.DAY_BEFORE
                        showRemTypeDialog = false
                    }) { Text("یک روز قبل از رویداد") }
                    TextButton(onClick = {
                        showRemTypeDialog = false
                        showRemDatePicker = true
                    }) { Text("تعیین تاریخ و ساعت سفارشی") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRemTypeDialog = false }) { Text("انصراف") }
            }
        )
    }
    if (showRemDatePicker) {
        JalaliPickerDialog(
            initial = Jalali.today(),
            onDismiss = { showRemDatePicker = false },
            onPick = { picked ->
                val g = Jalali.toGregorian(picked.jy, picked.jm, picked.jd)
                remTempDate = LocalDateTime.of(g[0], g[1], g[2], 9, 0)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                showRemDatePicker = false
                showRemTimePicker = true
            }
        )
    }
    if (showRemTimePicker) {
        AppTimePickerDialog(
            initialHour = 9,
            initialMinute = 0,
            onDismiss = {
                showRemTimePicker = false
                remTempDate = null
            },
            onPick = { h, m ->
                val base = remTempDate ?: 0L
                val cal = java.util.Calendar.getInstance()
                cal.timeInMillis = base
                cal.set(java.util.Calendar.HOUR_OF_DAY, h)
                cal.set(java.util.Calendar.MINUTE, m)
                cal.set(java.util.Calendar.SECOND, 0)
                val millis = cal.timeInMillis
                if (remSlot == 1) {
                    rem1Type = ReminderType.CUSTOM; rem1Millis = millis
                } else {
                    rem2Type = ReminderType.CUSTOM; rem2Millis = millis
                }
                showRemTimePicker = false
                remTempDate = null
            }
        )
    }
    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "حذف رویداد",
            message = "این رویداد حذف شود؟",
            confirmLabel = "حذف",
            onConfirm = {
                vm.deleteEvent(initial)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

private fun reminderLabel(type: Int, millis: Long): String = when (type) {
    ReminderType.HOUR_BEFORE -> "یک ساعت قبل از رویداد"
    ReminderType.DAY_BEFORE -> "یک روز قبل از رویداد"
    ReminderType.CUSTOM -> "سفارشی: ${millisToJalaliText(millis)}"
    else -> ""
}

@Composable
private fun Surface5(modifier: Modifier, onDismiss: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.Surface(
        modifier = modifier
            .padding(12.dp)
            .imePadding()
            .navigationBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxSize(), content = content)
    }
}
