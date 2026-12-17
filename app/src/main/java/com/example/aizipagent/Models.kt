package com.example.aizipagent

data class ChatMessage(
    val role: String,
    val content: String
)

data class ToolCall(
    val id: String,
    val name: String,
    val arguments: String
)
