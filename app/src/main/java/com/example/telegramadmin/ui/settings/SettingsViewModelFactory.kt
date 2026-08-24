package com.example.telegramadmin.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.telegramadmin.data.repository.TelegramRepository
import com.example.telegramadmin.engine.ConfigurationManager

class SettingsViewModelFactory(
    private val repository: TelegramRepository,
    private val configurationManager: ConfigurationManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(repository, configurationManager) as T
    }
}
