package com.example.telegramadmin.ui.history

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.example.telegramadmin.data.local.entity.ActivityLogEntity
import com.example.telegramadmin.data.repository.TelegramRepository

class HistoryViewModel(private val repository: TelegramRepository) : ViewModel() {
    val activity: LiveData<List<ActivityLogEntity>> = repository.activityLog.asLiveData()
}
