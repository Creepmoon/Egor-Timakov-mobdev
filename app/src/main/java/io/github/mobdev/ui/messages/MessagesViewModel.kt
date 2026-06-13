package io.github.mobdev.ui.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.MobdevApp
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.model.Message
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessagesUiState(
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val loadedChannel: String? = null,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
)

class MessagesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChatRepository = MobdevApp.from(application).repository
    private val networkMonitor = MobdevApp.from(application).networkMonitor

    private val _uiState = MutableStateFlow(MessagesUiState())
    val uiState: StateFlow<MessagesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
                if (online) {
                    repository.flushPendingMessages()
                    _uiState.value.loadedChannel?.let { channel ->
                        refresh(channel)
                    }
                }
            }
        }
    }

    fun loadInitial(channel: String) {
        if (_uiState.value.loadedChannel == channel && _uiState.value.messages.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            val cached = repository.getCachedMessages(channel)
            if (cached.isNotEmpty()) {
                _uiState.update {
                    MessagesUiState(
                        messages = cached,
                        loadedChannel = channel,
                        isOffline = !repository.isOnline(),
                        hasMore = cached.size >= ChatRepository.PAGE_SIZE,
                    )
                }
            } else {
                _uiState.update {
                    MessagesUiState(isLoading = true, loadedChannel = channel)
                }
            }
            val result = repository.getMessages(
                channel = channel,
                lastKnownId = ChatRepository.INITIAL_LAST_KNOWN_ID,
                reverse = true,
            )
            _uiState.update { state ->
                if (result.isSuccess) {
                    val messages = result.getOrDefault(cached)
                        .distinctBy { it.id }
                        .sortedBy { it.time?.toLongOrNull() ?: it.id.toLongOrNull() ?: 0L }
                    state.copy(
                        messages = messages,
                        isLoading = false,
                        isOffline = !repository.isOnline(),
                        hasMore = messages.size >= ChatRepository.PAGE_SIZE,
                        errorMessage = null,
                    )
                } else if (cached.isNotEmpty()) {
                    state.copy(
                        messages = cached,
                        isLoading = false,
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

    fun loadOlder(channel: String) {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore || state.messages.isEmpty()) {
            return
        }
        val oldestId = state.messages.minByOrNull { it.id.toLongOrNull() ?: Long.MAX_VALUE }?.id
            ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = repository.getMessages(
                channel = channel,
                lastKnownId = oldestId,
                reverse = true,
            )
            _uiState.update { current ->
                if (result.isSuccess) {
                    val older = result.getOrDefault(emptyList())
                    val merged = (older + current.messages)
                        .distinctBy { it.id }
                        .sortedBy { it.time?.toLongOrNull() ?: it.id.toLongOrNull() ?: 0L }
                    current.copy(
                        messages = merged,
                        isLoadingMore = false,
                        hasMore = older.size >= ChatRepository.PAGE_SIZE,
                        isOffline = !repository.isOnline(),
                    )
                } else {
                    current.copy(isLoadingMore = false, isOffline = !repository.isOnline())
                }
            }
        }
    }

    fun sendMessage(channel: String, text: String) {
        if (text.isBlank()) {
            return
        }
        viewModelScope.launch {
            val result = repository.sendTextMessage(channel, text.trim())
            if (result.isSuccess) {
                if (repository.isOnline()) {
                    refresh(channel)
                } else {
                    val updated = repository.getCachedMessages(channel)
                    _uiState.update {
                        it.copy(messages = updated, isOffline = true)
                    }
                }
            }
        }
    }

    private fun refresh(channel: String) {
        viewModelScope.launch {
            val result = repository.getMessages(
                channel = channel,
                lastKnownId = ChatRepository.INITIAL_LAST_KNOWN_ID,
                reverse = true,
            )
            if (result.isSuccess) {
                val messages = result.getOrDefault(emptyList())
                    .distinctBy { it.id }
                    .sortedBy { it.time?.toLongOrNull() ?: it.id.toLongOrNull() ?: 0L }
                _uiState.update {
                    it.copy(
                        messages = messages,
                        hasMore = messages.size >= ChatRepository.PAGE_SIZE,
                        isOffline = !repository.isOnline(),
                    )
                }
            }
        }
    }
}
