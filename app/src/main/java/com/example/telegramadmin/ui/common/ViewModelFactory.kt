package com.example.telegramadmin.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.telegramadmin.data.repository.TelegramRepository

class ViewModelFactory(private val repository: TelegramRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return modelClass.getConstructor(TelegramRepository::class.java)
            .newInstance(repository)
    }
}
