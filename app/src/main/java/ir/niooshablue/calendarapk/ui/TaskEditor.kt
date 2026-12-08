package ir.niooshablue.calendarapk.ui

import androidx.compose.foundation.layout.widthIn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali

@Composable
fun TaskEditorDialog(
    initial: TaskEntity,
    isNew: Boolean,
    onSave: (TaskEntity) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDuplicateTo: (TaskEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var courtBranch by remember { mutableStateOf(initial.courtBranch) }
    var caseNumber by remember { mutableStateOf(initial.caseNumber) }
    var client by remember { mutableStateOf(initial.client) }
    var subject by remember { mutableStateOf(initial.subject) }
    var description by remember { mutableStateOf(initial.description) }
    var due by remember {
        mutableStateOf(if (initial.dueJd == 0) null else JDate(initial.dueJy, initial.dueJm, initial.dueJd))
    }
    var showDuePicker by remember { mutableStateOf(false) }

    fun current(): TaskEntity = initial.copy(
        courtBranch = courtBranch.trim(),
        caseNumber = caseNumber.trim(),
        client = client.trim(),
        subject = subject.trim(),
        description = description.trim(),
        dueJy = due?.jy ?: 0,
        dueJm = due?.jm ?: 0,
        dueJd = due?.jd ?: 0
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
                        if (isNew) "کار جدید" else "ویرایش کار",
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
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("موضوع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = courtBranch,
                        onValueChange = { courtBranch = it },
                        label = { Text("شعبه دادگاه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = caseNumber,
                        onValueChange = { caseNumber = it },
                        label = { Text("شماره پرونده") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = client,
                        onValueChange = { client = it },
                        label = { Text("موکل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیح") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = due?.let { Jalali.format(it) } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("تاریخ انجام (شمسی — اختیاری)") },
                        placeholder = { Text("انتخاب تاریخ…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            Row {
                                if (due != null) {
                                    IconButton(onClick = { due = null }) {
                                        Icon(Icons.Filled.Close, contentDescription = "حذف تاریخ انجام")
                                    }
                                }
                                IconButton(onClick = { showDuePicker = true }) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = "انتخاب تاریخ انجام")
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDuplicateTo(
                                current().copy(
                                    id = 0L,
                                    subject = (if (subject.isBlank()) "کار" else subject.trim()) + " (کپی)"
                                )
                            )
                        },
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
                        modifier = Modifier.weight(1f)
                    ) { Text("ذخیره") }
                }
            }
        }
    }

    if (showDuePicker) {
        JalaliPickerDialog(
            initial = due ?: Jalali.today(),
            onDismiss = { showDuePicker = false },
            onPick = {
                due = it
                showDuePicker = false
            }
        )
    }
}
