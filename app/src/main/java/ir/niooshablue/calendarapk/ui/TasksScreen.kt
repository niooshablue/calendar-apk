package ir.niooshablue.calendarapk.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import ir.niooshablue.calendarapk.AppViewModel
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.data.TaskStatus
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.Jalali
import ir.niooshablue.calendarapk.jalali.toFa

private data class TaskEditorState(
    val task: TaskEntity,
    val isNew: Boolean
)

private val filterNames = listOf("در جریان", "انجام‌شده", "بایگانی")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(vm: AppViewModel, pad: PaddingValues) {
    val tasks by vm.tasks.collectAsState()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var editorState by remember { mutableStateOf<TaskEditorState?>(null) }
    var deleteCandidate by remember { mutableStateOf<TaskEntity?>(null) }
    val listState = rememberLazyListState()
    var dragId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val visible = tasks.filter { it.status == filter }
    val counts = remember(tasks) {
        mapOf(
            TaskStatus.ACTIVE to tasks.count { it.status == TaskStatus.ACTIVE },
            TaskStatus.DONE to tasks.count { it.status == TaskStatus.DONE },
            TaskStatus.ARCHIVED to tasks.count { it.status == TaskStatus.ARCHIVED }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "کارها",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${(counts[TaskStatus.ACTIVE] ?: 0).toFa()} کار فعال",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterNames.forEachIndexed { i, name ->
                    FilterChip(
                        selected = filter == i,
                        onClick = { filter = i },
                        label = { Text(name) }
                    )
                }
            }
            if (visible.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        "کاری در این بخش نیست",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.id }) { t ->
                        val isDragging = dragId == t.id
                        val dragModifier = if (filter == 0) {
                            Modifier.pointerInput(t.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragId = t.id
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val id = dragId
                                            ?: return@detectDragGesturesAfterLongPress
                                        val current =
                                            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
                                                ?: return@detectDragGesturesAfterLongPress
                                        val center =
                                            current.offset + current.size / 2 + dragOffset
                                        val target =
                                            listState.layoutInfo.visibleItemsInfo.firstOrNull {
                                                it.key != id && center >= it.offset && center < it.offset + it.size
                                            }
                                        if (target != null) {
                                            vm.swapTasks(id, target.key as Long)
                                            dragOffset -= target.offset - current.offset
                                        }
                                    },
                                    onDragEnd = {
                                        dragId = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        dragId = null
                                        dragOffset = 0f
                                    }
                                )
                            }
                        } else Modifier

                        TaskCard(
                            t = t,
                            draggable = filter == 0,
                            modifier = Modifier
                                .animateItem()
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffset else 0f
                                }
                                .then(dragModifier),
                            onToggleDone = { vm.saveTask(t.copy(status = TaskStatus.DONE)) },
                            onArchive = { vm.saveTask(t.copy(status = TaskStatus.ARCHIVED)) },
                            onRestore = { vm.saveTask(t.copy(status = TaskStatus.ACTIVE)) },
                            onEdit = { editorState = TaskEditorState(t, false) },
                            onCopy = {
                                editorState = TaskEditorState(
                                    t.copy(id = 0L, subject = t.subject + " (کپی)"),
                                    true
                                )
                            },
                            onDelete = { deleteCandidate = t }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editorState = TaskEditorState(TaskEntity(), true) },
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

        val shownEditor = remember { mutableStateOf<TaskEditorState?>(null) }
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
                TaskEditorDialog(
                    initial = st.task,
                    isNew = st.isNew,
                    onSave = {
                        vm.saveTask(it)
                        editorState = null
                    },
                    onDelete = if (st.task.id != 0L) {
                        {
                            deleteCandidate = st.task
                            editorState = null
                        }
                    } else null,
                    onDuplicateTo = { copy -> editorState = TaskEditorState(copy, true) },
                    onDismiss = { editorState = null }
                )
            }
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    t: TaskEntity,
    draggable: Boolean,
    modifier: Modifier = Modifier,
    onToggleDone: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val container = animateColorAsState(
        targetValue = when (t.status) {
            TaskStatus.ACTIVE -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        label = "taskBg"
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container.value),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    t.subject.ifBlank { "بدون موضوع" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (t.status == TaskStatus.DONE) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                val (pillLabel, pillColor, pillText) = when (t.status) {
                    TaskStatus.DONE -> Triple(
                        "انجام‌شده",
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TaskStatus.ARCHIVED -> Triple(
                        "بایگانی",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> Triple(
                        "در جریان",
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = pillColor) {
                    Text(
                        pillLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillText
                    )
                }
            }
            val hasInfo = t.courtBranch.isNotBlank() || t.caseNumber.isNotBlank() || t.client.isNotBlank()
            if (hasInfo) {
                Spacer(Modifier.size(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (t.courtBranch.isNotBlank()) {
                        InfoChip(Icons.Filled.AccountBalance, "شعبه", t.courtBranch)
                    }
                    if (t.caseNumber.isNotBlank()) {
                        InfoChip(Icons.Filled.Description, "پرونده", t.caseNumber)
                    }
                    if (t.client.isNotBlank()) {
                        InfoChip(Icons.Filled.Person, "موکل", t.client)
                    }
                    if (t.dueJd != 0) {
                        DueChip(t)
                    }
                }
            }
            if (t.description.isNotBlank()) {
                Spacer(Modifier.size(8.dp))
                Text(
                    t.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.size(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (t.status) {
                    TaskStatus.ACTIVE -> {
                        ActionText(Icons.Filled.CheckCircle, "انجام شد", onToggleDone)
                    }
                    TaskStatus.DONE -> {
                        ActionText(Icons.Filled.Inventory2, "بایگانی", onArchive)
                        Spacer(Modifier.width(4.dp))
                        ActionText(Icons.Filled.Undo, "برگرداندن", onRestore)
                    }
                    else -> {
                        ActionText(Icons.Filled.Unarchive, "بازگردانی", onRestore)
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "ویرایش",
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = "تکثیر",
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "حذف",
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (draggable && t.status == TaskStatus.ACTIVE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.DragHandle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "برای تغییر ترتیب نگه دارید و بکشید",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionText(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp)
    }
}

@Composable
private fun DueChip(t: TaskEntity) {
    val d = JDate(t.dueJy, t.dueJm, t.dueJd)
    val overdue = t.status == TaskStatus.ACTIVE &&
        Recurrence.sortKey(d) < Recurrence.sortKey(Jalali.today())
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (overdue) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Event,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "موعد: " + Jalali.format(d),
                fontSize = 11.sp,
                fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal,
                color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoChip(icon: ImageVector, label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "$label: $value",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
