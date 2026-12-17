package com.example.aizipagent

data class ChatMessage(
    val role: String,
    val content: String,
    val filePath: String? = null,   // path file yang dilampirkan
    val fileName: String? = null,   // nama file untuk display
    val isZipResult: Boolean = false // true kalau ini hasil ZIP dari AI
)

data class ToolCall(
    val id: String,
    val name: String,
    val arguments: String
)
