package io.github.mobdev.ui.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.SessionStorage
import io.github.mobdev.data.model.Message
import io.github.mobdev.network.NetworkClient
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
    val errorMessage: String? = null,
)

class MessagesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ChatRepository(NetworkClient.api, SessionStorage(application))

    private val _uiState = MutableStateFlow(MessagesUiState())
    val uiState: StateFlow<MessagesUiState> = _uiState.asStateFlow()

    fun loadInitial(channel: String) {
        if (_uiState.value.loadedChannel == channel && _uiState.value.messages.isNotEmpty()) {
            return
        }
        viewModelScope.launch {
            _uiState.update {
                MessagesUiState(isLoading = true, loadedChannel = channel)
            }
            val result = repository.getMessages(
                channel = channel,
                lastKnownId = INITIAL_LAST_KNOWN_ID,
                reverse = true,
            )
            _uiState.update { state ->
                if (result.isSuccess) {
                    val messages = result.getOrDefault(emptyList())
                        .sortedBy { it.id.toLongOrNull() ?: 0L }
                    state.copy(
                        messages = messages,
                        isLoading = false,
                        hasMore = messages.size >= ChatRepository.PAGE_SIZE,
                    )
                } else {
                    state.copy(
                        isLoading = false,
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
                    val merged = (older + current.messages).distinctBy { it.id }
                        .sortedBy { it.id.toLongOrNull() ?: 0L }
                    current.copy(
                        messages = merged,
                        isLoadingMore = false,
                        hasMore = older.size >= ChatRepository.PAGE_SIZE,
                    )
                } else {
                    current.copy(isLoadingMore = false)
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
                reload(channel)
            }
        }
    }

    private fun reload(channel: String) {
        viewModelScope.launch {
            val result = repository.getMessages(
                channel = channel,
                lastKnownId = INITIAL_LAST_KNOWN_ID,
                reverse = true,
            )
            if (result.isSuccess) {
                val messages = result.getOrDefault(emptyList())
                    .sortedBy { it.id.toLongOrNull() ?: 0L }
                _uiState.update {
                    it.copy(
                        messages = messages,
                        hasMore = messages.size >= ChatRepository.PAGE_SIZE,
                    )
                }
            }
        }
    }

    companion object {
        private const val INITIAL_LAST_KNOWN_ID = "999999999999999"
    }
}
