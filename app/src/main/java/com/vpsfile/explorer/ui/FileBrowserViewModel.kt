package com.vpsfile.explorer.ui

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpsfile.explorer.SshClient
import com.vpsfile.explorer.model.RemoteFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class FileBrowserUiState(
    val currentPath: String = "",
    val files: List<RemoteFile> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class FileBrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(FileBrowserUiState())
    val uiState: StateFlow<FileBrowserUiState> = _uiState

    private val pathStack = mutableListOf<String>()
    private var _sshClient: SshClient? = null

    fun setSshClient(client: SshClient?) {
        _sshClient?.disconnect()
        _sshClient = client
    }

    fun loadDirectory(path: String) {
        val client = _sshClient ?: return

        pathStack.add(path)
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        viewModelScope.launch {
            try {
                val files = withContext(Dispatchers.IO) {
                    client.listFiles(path)
                }
                _uiState.value = _uiState.value.copy(
                    currentPath = path,
                    files = files,
                    isLoading = false,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Unknown error"
                )
            }
        }
    }

    fun goBack() {
        if (pathStack.size > 1) {
            pathStack.removeLast()
            val prevPath = pathStack.last()
            pathStack.removeLast()
            loadDirectory(prevPath)
        }
    }

    fun refresh() {
        if (pathStack.isNotEmpty()) {
            loadDirectory(pathStack.last())
        }
    }

    fun downloadFile(file: RemoteFile, callback: (Boolean) -> Unit) {
        val client = _sshClient ?: run {
            callback(false)
            return
        }

        viewModelScope.launch {
            try {
                val inputStream = withContext(Dispatchers.IO) {
                    client.downloadFile(file.path)
                }
                if (inputStream != null) {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS
                    )
                    val localFile = File(downloadsDir, file.name)
                    withContext(Dispatchers.IO) {
                        FileOutputStream(localFile).use { output ->
                            inputStream.copyTo(output)
                        }
                        inputStream.close()
                    }
                    callback(true)
                } else {
                    callback(false)
                }
            } catch (e: Exception) {
                callback(false)
            }
        }
    }

    fun renameFile(file: RemoteFile, newName: String) {
        val client = _sshClient ?: return
        val parentPath = file.path.substringBeforeLast("/")
        val newPath = "$parentPath/$newName"

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    client.renameFile(file.path, newPath)
                }
                refresh()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Rename failed: ${e.message}")
            }
        }
    }

    fun deleteFile(file: RemoteFile) {
        val client = _sshClient ?: return

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (file.isDirectory) {
                        client.deleteDirectory(file.path)
                    } else {
                        client.deleteFile(file.path)
                    }
                }
                refresh()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Delete failed: ${e.message}")
            }
        }
    }

    fun createDirectory(name: String) {
        val client = _sshClient ?: return
        val path = if (pathStack.last() == "/") "/$name" else "${pathStack.last()}/$name"

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    client.createDirectory(path)
                }
                refresh()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to create directory: ${e.message}")
            }
        }
    }

    fun disconnect() {
        _sshClient?.disconnect()
        _sshClient = null
    }

    override fun onCleared() {
        super.onCleared()
        _sshClient?.disconnect()
    }
}
