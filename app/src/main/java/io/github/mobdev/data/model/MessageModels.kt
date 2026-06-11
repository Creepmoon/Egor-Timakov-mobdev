package io.github.mobdev.data.model

data class LoginRequest(
    val name: String,
    val pwd: String,
)

data class Message(
    val id: String,
    val from: String,
    val to: String?,
    val data: MessageData,
    val time: String?,
)

data class MessageData(
    val Text: TextContent?,
    val Image: ImageContent?,
)

data class TextContent(
    val text: String,
)

data class ImageContent(
    val link: String,
)

data class SendMessageRequest(
    val from: String,
    val to: String,
    val data: MessageData,
)
