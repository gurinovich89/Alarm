package com.coolchoice.wakeup.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.coolchoice.wakeup.data.AlarmDatabase
import com.coolchoice.wakeup.data.AlarmEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AlarmDatabase.getInstance(application).alarmDao()

    // List of alarms as StateFlow for Compose
    val alarms: StateFlow<List<AlarmEntity>> = dao.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Selected/edited alarm state (for edit screen)
    private val _selectedAlarm = MutableStateFlow<AlarmEntity?>(null)
    val selectedAlarm: StateFlow<AlarmEntity?> = _selectedAlarm.asStateFlow()

    fun loadAlarm(alarmId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = dao.getById(alarmId)
            withContext(Dispatchers.Main) { _selectedAlarm.value = item }
        }
    }

    fun clearSelected() {
        _selectedAlarm.value = null
    }

    fun toggleEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(alarm.copy(enabled = enabled))
        }
    }

    fun saveAlarm(
        alarmId: Long?,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            if (alarmId == null) {
                dao.insert(AlarmEntity(hour = hour, minute = minute, enabled = enabled))
            } else {
                val existing = dao.getById(alarmId)
                if (existing != null) {
                    dao.update(existing.copy(hour = hour, minute = minute, enabled = enabled))
                }
            }
            withContext(Dispatchers.Main) { onComplete() }
        }
    }
}

