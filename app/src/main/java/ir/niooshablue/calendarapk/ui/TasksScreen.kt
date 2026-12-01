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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.data.TaskStatus
import ir.niooshablue.calendarapk.jalali.toFa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(vm: AppViewModel, pad: PaddingValues) {
    val tasks by vm.tasks.collectAsState()
    var filter by rememberSaveable { mutableIntStateOf(TaskStatus.ACTIVE) }
    var editorTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TaskEntity?>(null) }

    val filtered = tasks.filter { it.status == filter }
    val activeCount = tasks.count { it.status == TaskStatus.ACTIVE }
    val doneCount = tasks.count { it.status == TaskStatus.DONE }
    val archivedCount = tasks.count { it.status == TaskStatus.ARCHIVED }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Text(
                "انجام کارها",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == TaskStatus.ACTIVE,
                    onClick = { filter = TaskStatus.ACTIVE },
                    label = { Text("فعال (${activeCount.toFa()})") }
                )
                FilterChip(
                    selected = filter == TaskStatus.DONE,
                    onClick = { filter = TaskStatus.DONE },
                    label = { Text("انجام‌شده (${doneCount.toFa()})") }
                )
                FilterChip(
                    selected = filter == TaskStatus.ARCHIVED,
                    onClick = { filter = TaskStatus.ARCHIVED },
                    label = { Text("بایگانی (${archivedCount.toFa()})") }
                )
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (filter) {
                            TaskStatus.ACTIVE -> "کاری در لیست کارهای فعال نیست"
                            TaskStatus.DONE -> "هنوز کاری انجام نشده است"
                            else -> "بایگانی خالی است"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { t ->
                        TaskCard(
                            t = t,
                            onToggle = { vm.saveTask(t.copy(status = TaskStatus.DONE)) },
                            onArchive = { vm.saveTask(t.copy(status = TaskStatus.ARCHIVED)) },
                            onRestore = { vm.saveTask(t.copy(status = TaskStatus.ACTIVE)) },
                            onEdit = { editorTask = t },
                            onDuplicate = { vm.duplicateTask(t) },
                            onDelete = { deleteCandidate = t }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editorTask = TaskEntity() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("کار جدید")
        }
    }

    editorTask?.let { initial ->
        TaskEditorDialog(
            initial = initial,
            isNew = initial.id == 0L,
            vm = vm,
            onDismiss = { editorTask = null }
        )
    }

    deleteCandidate?.let { t ->
        ConfirmDialog(
            title = "حذف کار",
            message = "کار «${t.subject.ifBlank { "بدون موضوع" }}» حذف شود؟",
            confirmLabel = "حذف",
            onConfirm = { vm.deleteTask(t) },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskCard(
    t: TaskEntity,
    onToggle: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .animateItem(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (t.status == TaskStatus.ARCHIVED)
                MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (t.status) {
                TaskStatus.ACTIVE -> Checkbox(checked = false, onCheckedChange = { onToggle() })
                TaskStatus.DONE -> IconButton(onClick = onRestore) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "بازگردانی به فعال",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                else -> Icon(
                    Icons.Filled.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    t.subject.ifBlank { "بدون موضوع" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (t.status == TaskStatus.DONE) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val info = listOf(
                    if (t.courtBranch.isNotBlank()) "شعبه ${t.courtBranch}" else null,
                    if (t.caseNumber.isNotBlank()) "پرونده ${t.caseNumber}" else null,
                    if (t.client.isNotBlank()) "موکل: ${t.client}" else null
                ).filterNotNull().joinToString(" • ")
                if (info.isNotBlank()) {
                    Text(
                        info,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (t.description.isNotBlank()) {
                    Text(
                        t.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (t.status == TaskStatus.DONE) {
                IconButton(onClick = onArchive) {
                    Icon(
                        Icons.Filled.Archive,
                        contentDescription = "بایگانی",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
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
