package io.github.mobdev.ui

sealed class AppScreen {
    data object Login : AppScreen()
    data object Chats : AppScreen()
    data class Messages(val channel: String) : AppScreen()
    data class Image(val channel: String, val link: String) : AppScreen()
}

data class AppUiState(
    val screen: AppScreen = AppScreen.Login,
    val isLoggedIn: Boolean = false,
    val selectedChannel: String? = null,
)
