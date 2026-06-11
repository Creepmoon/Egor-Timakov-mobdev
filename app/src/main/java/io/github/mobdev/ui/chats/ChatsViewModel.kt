package io.github.mobdev.ui.chats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mobdev.data.ChatRepository
import io.github.mobdev.data.SessionStorage
import io.github.mobdev.network.NetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val channels: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isLoaded: Boolean = false,
    val errorMessage: String? = null,
)

class ChatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ChatRepository(NetworkClient.api, SessionStorage(application))

    private val _uiState = MutableStateFlow(ChatsUiState())
    val uiState: StateFlow<ChatsUiState> = _uiState.asStateFlow()

    fun loadChannels(force: Boolean = false) {
        if (_uiState.value.isLoaded && !force) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getChannels()
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        channels = result.getOrDefault(emptyList()),
                        isLoading = false,
                        isLoaded = true,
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
}
