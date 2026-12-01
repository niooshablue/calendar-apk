package ir.niooshablue.calendarapk.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.niooshablue.calendarapk.data.TaskEntity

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

    fun current(): TaskEntity = initial.copy(
        courtBranch = courtBranch.trim(),
        caseNumber = caseNumber.trim(),
        client = client.trim(),
        subject = subject.trim(),
        description = description.trim()
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
}
