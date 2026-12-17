package com.example.aizipagent

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val BASE_URL = "http://localhost:3001/v1"
    private const val API_KEY = "freellmapi-56232dbbae821750445abbcb92541fc3b9f93a58a0a3b224"
    private const val MODEL = "auto"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun sendChat(messages: List<ChatMessage>, toolResult: String? = null): Pair<String?, List<ToolCall>> {
        val root = JSONObject()
        root.put("model", MODEL)

        val msgArray = JSONArray()
        messages.forEach { m ->
            val obj = JSONObject()
            obj.put("role", m.role)
            obj.put("content", m.content)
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

        // definisi tools sederhana (function calling)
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
        if (param2 != null) props.put(param2, JSONObject().put("type", "string").put("description", param2))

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
