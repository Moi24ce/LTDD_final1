package com.example.cuoiki2.chatbot.util

import android.content.Context
import com.example.cuoiki2.chatbot.config.GeminiConfig
import com.example.cuoiki2.chatbot.model.ChatMessage
import com.example.cuoiki2.chatbot.model.ChatRole
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lưu lịch sử trò chuyện cục bộ bằng SharedPreferences (JSON) để không mất tin nhắn
 * khi đóng/mở Activity hoặc xoay màn hình, đồng thời không tốn lượt ghi Firestore.
 */
class ChatHistoryStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadMessages(): List<ChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<ChatMessage>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val roleName = obj.optString("role", ChatRole.AI.name)
                val role = runCatching { ChatRole.valueOf(roleName) }.getOrDefault(ChatRole.AI)
                val text = obj.optString("text", "")
                if (text.isBlank()) continue
                result.add(
                    ChatMessage(
                        id = obj.optString("id").ifBlank { "msg_$i" },
                        role = role,
                        text = text,
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        isStreaming = false,
                        isError = obj.optBoolean("isError", false)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveMessages(messages: List<ChatMessage>) {
        val bounded = messages
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(GeminiConfig.MAX_STORED_MESSAGES)
        val array = JSONArray()
        bounded.forEach { msg ->
            array.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("role", msg.role.name)
                    put("text", msg.text)
                    put("timestamp", msg.timestamp)
                    put("isError", msg.isError)
                }
            )
        }
        prefs.edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_MESSAGES).apply()
    }

    companion object {
        private const val PREFS_NAME = "coffee_ai_chat_history"
        private const val KEY_MESSAGES = "messages_json"
    }
}
