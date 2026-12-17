package com.example.aizipagent

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ApiClient {

    private val BASE_URL: String = BuildConfig.BASE_URL.trimEnd('/')
    private val API_KEY: String = BuildConfig.API_KEY

    // Pakai router gratis OpenRouter agar otomatis pilih model free yang tersedia
    private const val MODEL = "openrouter/free"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun sendChat(
        messages: List<ChatMessage>,
        toolResult: String? = null
    ): Pair<String?, List<ToolCall>> {
        if (API_KEY.isBlank()) {
            return "API_KEY belum diset. Isi di local.properties atau GitHub Secrets." to emptyList()
        }

        val root = JSONObject()
        root.put("model", MODEL)

        val msgArray = JSONArray()
        messages.forEach { m ->
            val obj = JSONObject()
            obj.put("role", m.role)
            val content = if (m.filePath != null) {
                "[File dilampirkan: ${m.fileName} di ${m.filePath}]\n${m.content}"
            } else m.content
            obj.put("content", content)
            msgArray.put(obj)
        }

        if (toolResult != null) {
            val obj = JSONObject()
            obj.put("role", "user")
            obj.put("content", "Hasil tool: $toolResult")
            msgArray.put(obj)
        }

        root.put("messages", msgArray)
        root.put("temperature", 0.7)

        val toolsArray = JSONArray()
        toolsArray.put(toolDef("extract_zip", "Ekstrak file ZIP ke folder", "zip_path", "out_dir"))
        toolsArray.put(toolDef("create_zip", "Kompres folder jadi ZIP", "folder_path", "zip_path"))
        toolsArray.put(toolDef("list_zip", "Lihat isi file ZIP", "zip_path", null))
        root.put("tools", toolsArray)

        val body = root.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$BASE_URL/chat/completions")
            .addHeader("Authorization", "Bearer $API_KEY")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (!resp.isSuccessful) return "HTTP ${resp.code}: $text" to emptyList()

                val json = JSONObject(text)
                val choice = json.getJSONArray("choices").getJSONObject(0)
                val message = choice.getJSONObject("message")

                val content = if (message.has("content") && !message.isNull("content"))
                    message.getString("content") else null

                val toolCalls = mutableListOf<ToolCall>()
                if (message.has("tool_calls")) {
                    val arr = message.getJSONArray("tool_calls")
                    for (i in 0 until arr.length()) {
                        val tc = arr.getJSONObject(i)
                        val fn = tc.getJSONObject("function")
                        toolCalls.add(
                            ToolCall(
                                id = tc.getString("id"),
                                name = fn.getString("name"),
                                arguments = fn.getString("arguments")
                            )
                        )
                    }
                }
                content to toolCalls
            }
        } catch (e: Exception) {
            "Error: ${e.message}" to emptyList()
        }
    }

    private fun toolDef(name: String, desc: String, param1: String, param2: String?): JSONObject {
        val props = JSONObject()
        props.put(param1, JSONObject().put("type", "string").put("description", param1))
        if (param2 != null) {
            props.put(param2, JSONObject().put("type", "string").put("description", param2))
        }

        val required = JSONArray()
        required.put(param1)
        if (param2 != null) required.put(param2)

        val params = JSONObject()
        params.put("type", "object")
        params.put("properties", props)
        params.put("required", required)

        return JSONObject().apply {
            put("type", "function")
            put("function", JSONObject().apply {
                put("name", name)
                put("description", desc)
                put("parameters", params)
            })
        }
    }
}
