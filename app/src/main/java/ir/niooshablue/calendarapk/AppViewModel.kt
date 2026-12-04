package ir.niooshablue.calendarapk

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.niooshablue.calendarapk.data.AppDatabase
import ir.niooshablue.calendarapk.data.EventEntity
import ir.niooshablue.calendarapk.data.RepeatType
import ir.niooshablue.calendarapk.data.TaskEntity
import ir.niooshablue.calendarapk.jalali.JDate
import ir.niooshablue.calendarapk.jalali.toFa
import ir.niooshablue.calendarapk.data.Recurrence
import ir.niooshablue.calendarapk.scheduling.ReminderScheduler
import ir.niooshablue.calendarapk.util.ExcelHelper
import ir.niooshablue.calendarapk.widget.HomeWidgetProvider
import ir.niooshablue.calendarapk.widget.TodayWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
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

    val message = MutableStateFlow<String?>(null)

    fun clearMessage() {
        message.value = null
    }

    fun saveEvent(e: EventEntity) = viewModelScope.launch {
        val id = eventDao.upsert(e)
        val saved = if (e.id == 0L) e.copy(id = id) else e
        ReminderScheduler.schedule(getApplication(), saved)
        TodayWidgetProvider.refresh(getApplication())
        HomeWidgetProvider.refresh(getApplication())
    }

    fun deleteEvent(e: EventEntity) = viewModelScope.launch {
        eventDao.delete(e)
        ReminderScheduler.cancel(getApplication(), e)
        TodayWidgetProvider.refresh(getApplication())
        HomeWidgetProvider.refresh(getApplication())
    }

    fun deleteSingleOccurrence(e: EventEntity, date: JDate) = viewModelScope.launch {
        if (e.repeatType == RepeatType.NONE) {
            eventDao.delete(e)
            ReminderScheduler.cancel(getApplication(), e)
        } else {
            val key = Recurrence.dateKey(date)
            val excluded = if (e.excludedDates.isBlank()) key else e.excludedDates + "," + key
            val updated = e.copy(excludedDates = excluded)
            eventDao.upsert(updated)
            ReminderScheduler.schedule(getApplication(), updated)
        }
        TodayWidgetProvider.refresh(getApplication())
        HomeWidgetProvider.refresh(getApplication())
    }

    fun saveTask(t: TaskEntity) = viewModelScope.launch {
        val toSave = if (t.id == 0L) t.copy(sortOrder = (taskDao.maxOrder() ?: 0L) + 1) else t
        taskDao.upsert(toSave)
        HomeWidgetProvider.refresh(getApplication())
    }

    fun deleteTask(t: TaskEntity) = viewModelScope.launch {
        taskDao.delete(t)
        HomeWidgetProvider.refresh(getApplication())
    }

    fun swapTasks(idA: Long, idB: Long) = viewModelScope.launch {
        val list = taskDao.allOnce()
        val a = list.firstOrNull { it.id == idA } ?: return@launch
        val b = list.firstOrNull { it.id == idB } ?: return@launch
        taskDao.upsert(a.copy(sortOrder = b.sortOrder))
        taskDao.upsert(b.copy(sortOrder = a.sortOrder))
    }

    fun exportEvents(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        try {
            val events = eventDao.allOnce()
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
                ExcelHelper.export(events, os)
            }
            message.value = "خروجی اکسل ساخته شد (${events.size.toFa()} رویداد)"
        } catch (e: Exception) {
            message.value = "خطا در خروجی گرفتن: ${e.message}"
        }
    }

    fun importEvents(uri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        try {
            val rows = getApplication<Application>().contentResolver.openInputStream(uri)
                ?.use { ExcelHelper.import(it) } ?: emptyList()
            var count = 0
            rows.forEach { row ->
                val ev = ExcelHelper.toEvent(row) ?: return@forEach
                eventDao.upsert(ev)
                count++
            }
            if (count > 0) {
                val all = eventDao.allOnce()
                ReminderScheduler.rescheduleAll(getApplication(), all)
            }
            TodayWidgetProvider.refresh(getApplication())
        HomeWidgetProvider.refresh(getApplication())
            message.value = if (count > 0) "${count.toFa()} رویداد وارد شد" else "رویداد معتبری در فایل پیدا نشد"
        } catch (e: Exception) {
            message.value = "خطا در ورود فایل: ${e.message}"
        }
    }
}
