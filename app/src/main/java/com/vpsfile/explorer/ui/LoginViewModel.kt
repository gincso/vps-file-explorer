package com.vpsfile.explorer.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpsfile.explorer.SshClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val client: SshClient) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState

    private var _sshClient: SshClient? = null
    val sshClient: SshClient? get() = _sshClient

    fun connect(host: String, port: Int, username: String, password: String) {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            try {
                val client = withContext(Dispatchers.IO) {
                    val c = SshClient(host, port, username, password)
                    c.connect()
                    c
                }
                _sshClient = client
                _uiState.value = LoginUiState.Success(client)
            } catch (e: Exception) {
                val msg = when {
                    e.message?.contains("Auth fail") == true -> "Authentication failed"
                    e.message?.contains("timeout") == true -> "Connection timed out"
                    e.message?.contains("UnknownHost") == true -> "Unknown host"
                    else -> "Connection failed: ${e.message}"
                }
                _uiState.value = LoginUiState.Error(msg)
            }
        }
    }

    fun disconnect() {
        _sshClient?.disconnect()
        _sshClient = null
        _uiState.value = LoginUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        _sshClient?.disconnect()
    }
}
