package com.example.aizipagent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

class ChatViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    fun send(userText: String, attachedFile: File? = null) {
        _loading.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Salin file lampiran di thread IO (bukan main thread)
                val userMsg = if (attachedFile != null) {
                    try {
                        val saved = ZipTools.saveUploadedFile(attachedFile.absolutePath, attachedFile.name)
                        ChatMessage("user", userText, filePath = saved, fileName = attachedFile.name)
                    } catch (e: Exception) {
                        ChatMessage("user", userText + "\n(Gagal menyimpan lampiran: ${e.message})")
                    }
                } else {
                    ChatMessage("user", userText)
                }

                val updated = _messages.value + userMsg
                _messages.value = updated

                val (reply, toolCalls) = ApiClient.sendChat(updated)

                if (toolCalls.isNotEmpty()) {
                    val results = StringBuilder()
                    for (tc in toolCalls) {
                        results.append("[${tc.name}] ${runTool(tc)}\n")
                    }
                    val resultText = results.toString()
                    val (finalReply, _) = ApiClient.sendChat(_messages.value, resultText)

                    // Cek apakah hasil tool menyebut path ZIP yang dibuat
                    val zipPath = extractZipPath(resultText)
                    val resultMsg = if (zipPath != null && File(zipPath).exists()) {
                        ChatMessage(
                            role = "assistant",
                            content = (finalReply ?: resultText) + "\n\n📦 ZIP siap: $zipPath",
                            filePath = zipPath,
                            fileName = File(zipPath).name,
                            isZipResult = true
                        )
                    } else {
                        ChatMessage("assistant", finalReply ?: resultText)
                    }
                    _messages.value = _messages.value + resultMsg
                } else {
                    _messages.value = _messages.value + ChatMessage("assistant", reply ?: "(kosong)")
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage("assistant", "Error: ${e.message}")
            } finally {
                _loading.value = false
            }
        }
    }

    private fun runTool(tc: ToolCall): String {
        val args = try {
            JSONObject(tc.arguments)
        } catch (e: Exception) {
            return "Argumen tool tidak valid: ${e.message}"
        }
        return try {
            when (tc.name) {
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
        } catch (e: Exception) {
            "Argumen tool kurang atau salah: ${e.message}"
        }
    }

    private fun extractZipPath(toolResults: String): String? {
        val regex = Regex("""Berhasil buat ZIP di (.+\.zip)""")
        return regex.find(toolResults)?.groupValues?.getOrNull(1)
    }
}
