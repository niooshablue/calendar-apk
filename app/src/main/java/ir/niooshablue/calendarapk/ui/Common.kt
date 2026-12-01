package ir.niooshablue.calendarapk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa
import java.util.Locale

@Composable
fun JalaliPickerDialog(
    initial: JDate,
    onDismiss: () -> Unit,
    onPick: (JDate) -> Unit
) {
    var month by remember { mutableStateOf(JDate(initial.jy, initial.jm, 1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        title = { Text("انتخاب تاریخ") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.prevMonth() }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                    }
                    Text(
                        Jalali.monthTitle(month.jy, month.jm),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = { month = month.nextMonth() }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                    }
                }
                Spacer(Modifier.padding(2.dp))
                Row(Modifier.fillMaxWidth()) {
                    Jalali.weekDaysShort.forEach { d ->
                        Text(
                            d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val len = Jalali.monthLength(month.jy, month.jm)
                val first = Jalali.weekdayIndex(month.jy, month.jm, 1)
                val cells: List<Int?> = List(first) { null } + (1..len).toList()
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (d == initial.jd) MaterialTheme.colorScheme.primaryContainer
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .clickable(enabled = d != null) {
                                        if (d != null) {
                                            onPick(month.withDay(d))
                                            onDismiss()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (d != null) Text(d.toFa(), fontSize = 13.sp)
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onPick: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب ساعت") },
        text = { TimePicker(state) },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour, state.minute); onDismiss() }) { Text("تأیید") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

fun formatTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute).toFa()

fun millisToJalaliText(millis: Long): String {
    val instant = java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault())
    val j = Jalali.toJalali(instant.year, instant.monthValue, instant.dayOfMonth)
    return "${Jalali.monthNames[j[1] - 1]} ${j[2].toFa()} - ${twoDigits(instant.hour)}:${twoDigits(instant.minute)}"
}

private fun twoDigits(n: Int): String = String.format(Locale.US, "%02d", n).toFa()

@Composable
fun RecurringDeleteDialog(
    onDeleteAll: () -> Unit,
    onDeleteOne: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حذف رویداد تکرارشونده") },
        text = { Text("همه تکرارهای این رویداد حذف شوند یا فقط همین مورد؟") },
        confirmButton = {
            TextButton(onClick = { onDeleteAll(); onDismiss() }) {
                Text("همه موارد", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onDeleteOne(); onDismiss() }) {
                    Text("فقط همین مورد")
                }
                TextButton(onClick = onDismiss) {
                    Text("انصراف")
                }
            }
        }
    )
}
