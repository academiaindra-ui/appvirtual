package com.example.telegramadmin.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.telegramadmin.data.remote.model.BotUser
import com.example.telegramadmin.data.repository.ConnectResult
import com.example.telegramadmin.data.repository.TelegramRepository
import kotlinx.coroutines.launch

sealed class ConnectionUiState {
    object Disconnected : ConnectionUiState()
    object Connecting : ConnectionUiState()
    data class Connected(val bot: BotUser) : ConnectionUiState()
    data class Error(val message: String) : ConnectionUiState()
}

class DashboardViewModel(private val repository: TelegramRepository) : ViewModel() {

    private val _connectionState = MutableLiveData<ConnectionUiState>(ConnectionUiState.Disconnected)
    val connectionState: LiveData<ConnectionUiState> = _connectionState

    val autoReplyEnabled: Boolean get() = repository.isAutoReplyEnabled()

    fun connect(token: String) {
        if (token.isBlank()) {
            _connectionState.value = ConnectionUiState.Error("El token no puede estar vacío")
            return
        }
        _connectionState.value = ConnectionUiState.Connecting
        viewModelScope.launch {
            when (val result = repository.connect(token)) {
                is ConnectResult.Success -> _connectionState.value = ConnectionUiState.Connected(result.bot)
                is ConnectResult.Failure -> _connectionState.value = ConnectionUiState.Error(result.reason)
            }
        }
    }

    fun disconnect() {
        repository.disconnect()
        _connectionState.value = ConnectionUiState.Disconnected
    }

    fun setAutoReply(enabled: Boolean) {
        repository.setAutoReplyEnabled(enabled)
    }

    fun hasStoredToken(): Boolean = repository.hasStoredToken()
}
