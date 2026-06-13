package io.github.mobdev.ui.chats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.MobdevApp
import io.github.mobdev.data.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val channels: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isLoaded: Boolean = false,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
)

class ChatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChatRepository = MobdevApp.from(application).repository
    private val networkMonitor = MobdevApp.from(application).networkMonitor

    private val _uiState = MutableStateFlow(ChatsUiState())
    val uiState: StateFlow<ChatsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
                if (online) {
                    loadChannels(force = true)
                }
            }
        }
    }

    fun loadChannels(force: Boolean = false) {
        if (_uiState.value.isLoaded && !force && _uiState.value.channels.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            val cached = repository.getCachedChannels()
            if (cached.isNotEmpty()) {
                _uiState.update {
                    it.copy(channels = cached, isOffline = !repository.isOnline())
                }
            }
            _uiState.update { it.copy(isLoading = cached.isEmpty(), errorMessage = null) }
            val result = repository.getChannels()
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        channels = result.getOrDefault(cached),
                        isLoading = false,
                        isLoaded = true,
                        isOffline = !repository.isOnline(),
                        errorMessage = null,
                    )
                } else if (cached.isNotEmpty()) {
                    state.copy(
                        channels = cached,
                        isLoading = false,
                        isLoaded = true,
                        isOffline = true,
                        errorMessage = null,
                    )
                } else {
                    state.copy(
                        isLoading = false,
                        isOffline = !repository.isOnline(),
                        errorMessage = getApplication<Application>()
                            .getString(io.github.mobdev.R.string.loading_error),
                    )
                }
            }
        }
    }
}
