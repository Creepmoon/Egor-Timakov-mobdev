package io.github.mobdev.ui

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

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStorage = SessionStorage(application)
    private val repository = ChatRepository(NetworkClient.api, sessionStorage)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        observeUnauthorized()
        bootstrap()
    }

    private fun observeUnauthorized() {
        viewModelScope.launch {
            NetworkClient.unauthorizedHandler.events.collect {
                _uiState.update {
                    it.copy(
                        isLoggedIn = false,
                        screen = AppScreen.Login,
                        selectedChannel = null,
                    )
                }
            }
        }
    }

    private fun bootstrap() {
        if (!repository.hasSavedCredentials()) {
            return
        }
        viewModelScope.launch {
            val result = repository.loginWithSavedCredentials()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        screen = AppScreen.Chats,
                        selectedChannel = null,
                    )
                }
            }
        }
    }

    fun onLoginSuccess() {
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                screen = AppScreen.Chats,
                selectedChannel = null,
            )
        }
    }

    fun openChannel(channel: String) {
        _uiState.update {
            it.copy(
                screen = AppScreen.Messages(channel),
                selectedChannel = channel,
            )
        }
    }

    fun openImage(channel: String, link: String) {
        _uiState.update {
            it.copy(
                screen = AppScreen.Image(channel, link),
                selectedChannel = channel,
            )
        }
    }

    fun closeImage() {
        val channel = _uiState.value.selectedChannel ?: return
        _uiState.update {
            it.copy(screen = AppScreen.Messages(channel))
        }
    }

    fun closeChannel() {
        _uiState.update {
            it.copy(
                screen = AppScreen.Chats,
                selectedChannel = null,
            )
        }
    }

    fun goToChats() {
        _uiState.update {
            it.copy(
                screen = AppScreen.Chats,
                selectedChannel = null,
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    screen = AppScreen.Login,
                    selectedChannel = null,
                )
            }
        }
    }
}
