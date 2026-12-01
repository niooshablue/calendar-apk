package ir.niooshablue.calendarapk

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.scheduling.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val eventDao = db.eventDao()
    private val taskDao = db.taskDao()

    val events: StateFlow<List<EventEntity>> = eventDao.all()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tasks: StateFlow<List<TaskEntity>> = taskDao.all()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun saveEvent(e: EventEntity) = viewModelScope.launch {
        val id = eventDao.upsert(e)
        val saved = if (e.id == 0L) e.copy(id = id) else e
        ReminderScheduler.schedule(getApplication(), saved)
    }

    fun deleteEvent(e: EventEntity) = viewModelScope.launch {
        eventDao.delete(e)
        ReminderScheduler.cancel(getApplication(), e)
    }

    fun duplicateEvent(e: EventEntity) = saveEvent(e.copy(id = 0L, title = e.title + " (کپی)"))

    fun saveTask(t: TaskEntity) = viewModelScope.launch {
        taskDao.upsert(t)
    }

    fun deleteTask(t: TaskEntity) = viewModelScope.launch {
        taskDao.delete(t)
    }

    fun duplicateTask(t: TaskEntity) = saveTask(t.copy(id = 0L, subject = t.subject + " (کپی)"))
}
