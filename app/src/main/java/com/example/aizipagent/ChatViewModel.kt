package com.example.aizipagent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

class ChatViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    fun send(userText: String) {
        val updated = _messages.value + ChatMessage("user", userText)
        _messages.value = updated
        _loading.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val (reply, toolCalls) = ApiClient.sendChat(updated)

            if (toolCalls.isNotEmpty()) {
                var results = ""
                for (tc in toolCalls) {
                    val args = JSONObject(tc.arguments)
                    val res = when (tc.name) {
                        "extract_zip" -> ZipTools.extractZip(
                            args.getString("zip_path"),
                            args.getString("out_dir")
                        )
                        "create_zip" -> ZipTools.createZip(
                            args.getString("folder_path"),
                            args.getString("zip_path")
                        )
                        "list_zip" -> ZipTools.listZip(args.getString("zip_path"))
                        else -> "Tool tidak dikenal: ${tc.name}"
                    }
                    results += "[${tc.name}] $res\n"
                }
                val (finalReply, _) = ApiClient.sendChat(_messages.value, results)
                _messages.value = _messages.value + ChatMessage("assistant", finalReply ?: results)
            } else {
                _messages.value = _messages.value + ChatMessage("assistant", reply ?: "(kosong)")
            }
            _loading.value = false
        }
    }
}
