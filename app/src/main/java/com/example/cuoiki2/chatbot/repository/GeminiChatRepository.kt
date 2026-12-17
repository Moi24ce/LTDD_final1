package com.example.cuoiki2.chatbot.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Log
import com.example.cuoiki2.chatbot.config.GeminiConfig
import com.example.cuoiki2.chatbot.model.ChatMessage
import com.example.cuoiki2.chatbot.model.ChatRole
import com.example.cuoiki2.chatbot.util.ChatPromptBuilder
import com.example.cuoiki2.model.Product
import com.example.cuoiki2.repository.ProductRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class ChatStreamEvent {
    data class Chunk(val textDelta: String, val accumulatedText: String) : ChatStreamEvent()
    data class Completed(val fullText: String) : ChatStreamEvent()
    data class Error(val userMessage: String) : ChatStreamEvent()
}

/**
 * Repository chuyên trách giao tiếp với Firebase AI Logic (Gemini Developer API Free Tier)
 * và lấy dữ liệu sản phẩm thật từ Firestore qua ProductRepository hiện có.
 */
class GeminiChatRepository(
    private val context: Context,
    private val productRepository: ProductRepository
) {
    private var activeChat: Chat? = null
    private var lastCatalogFingerprint: String? = null

    fun resetSession() {
        activeChat = null
        lastCatalogFingerprint = null
    }

    /**
     * Gửi tin nhắn đến Gemini với phản hồi dạng streaming, đồng thời bảo đảm:
     * 1. Kiểm tra kết nối Internet trước khi gọi API.
     * 2. Lấy dữ liệu sản phẩm mới nhất từ Firestore; tự động cập nhật ngữ cảnh khi thực đơn thay đổi.
     * 3. Giới hạn lịch sử hội thoại và số token đầu ra để tối ưu Free Tier.
     * 4. Không tự động retry vô hạn, không fallback sang model trả phí.
     */
    fun sendMessageStream(
        userMessage: String,
        priorMessages: List<ChatMessage>
    ): Flow<ChatStreamEvent> = flow {
        if (!isNetworkAvailable()) {
            emit(
                ChatStreamEvent.Error(
                    "Không có kết nối Internet. Vui lòng kiểm tra Wi-Fi hoặc dữ liệu di động rồi thử lại."
                )
            )
            return@flow
        }

        val tStart = SystemClock.elapsedRealtime()
        Log.d(TAG, "Step 1: Start sendMessageStream (len=${userMessage.length}, prior=${priorMessages.size})")

        // Bước 1: Lấy dữ liệu thực đơn thật từ Firestore qua ProductRepository hiện có
        val products: List<Product> = try {
            productRepository.getLatestProductsForAi()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load Firestore products for AI: ${e.message}", e)
            emit(
                ChatStreamEvent.Error(
                    "Không thể truy cập dữ liệu thực đơn từ Firestore. Vui lòng kiểm tra kết nối mạng và thử lại."
                )
            )
            return@flow
        }
        Log.d(TAG, "Step 2: Loaded ${products.size} products in ${SystemClock.elapsedRealtime() - tStart}ms")

        val catalogFingerprint = ChatPromptBuilder.buildCatalogFingerprint(products)

        // Bước 2: Khởi tạo hoặc cập nhật Chat session khi thực đơn thay đổi hoặc lịch sử vượt giới hạn
        val chat = try {
            ensureChatSession(
                products = products,
                catalogFingerprint = catalogFingerprint,
                priorMessages = priorMessages
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Gemini model/chat: ${e.message}", e)
            emit(ChatStreamEvent.Error(mapExceptionToVietnamese(e)))
            return@flow
        }

        // Bước 3: Gửi yêu cầu streaming với timeout rõ ràng
        val tStreamStart = SystemClock.elapsedRealtime()
        var chunkCount = 0
        Log.d(TAG, "Step 3: Invoking chat.sendMessageStream(model=${GeminiConfig.MODEL_NAME}, history=${chat.history.size})")
        val buffer = StringBuilder()
        try {
            withTimeout(GeminiConfig.REQUEST_TIMEOUT_MS) {
                chat.sendMessageStream(userMessage).collect { response ->
                    val delta = response.text
                    if (!delta.isNullOrEmpty()) {
                        chunkCount++
                        if (chunkCount == 1) {
                            Log.d(TAG, "Step 3b: First chunk received in ${SystemClock.elapsedRealtime() - tStreamStart}ms")
                        }
                        buffer.append(delta)
                        emit(ChatStreamEvent.Chunk(delta, buffer.toString()))
                    }
                }
            }

            val finalText = buffer.toString().trim()
            Log.d(TAG, "Step 4: Stream finished in ${SystemClock.elapsedRealtime() - tStreamStart}ms (chunks=$chunkCount, chars=${finalText.length})")
            if (finalText.isEmpty()) {
                emit(
                    ChatStreamEvent.Error(
                        "COFFEE AI chưa nhận được nội dung phản hồi phù hợp. Bạn vui lòng thử hỏi lại theo cách khác nhé."
                    )
                )
            } else {
                emit(ChatStreamEvent.Completed(finalText))
            }
        } catch (e: Exception) {
            val elapsed = SystemClock.elapsedRealtime() - tStreamStart
            Log.e(TAG, "Gemini streaming failed after ${elapsed}ms: ${e.javaClass.simpleName}: ${e.message}", e)
            // Reset session khi gặp lỗi bất thường để lượt hỏi sau không bị kẹt trạng thái hỏng
            activeChat = null
            emit(ChatStreamEvent.Error(mapExceptionToVietnamese(e)))
        }
    }.flowOn(Dispatchers.IO)

    private fun ensureChatSession(
        products: List<Product>,
        catalogFingerprint: String,
        priorMessages: List<ChatMessage>
    ): Chat {
        val existing = activeChat
        val catalogChanged = lastCatalogFingerprint != catalogFingerprint
        val historyTooLong = (existing?.history?.size ?: 0) > GeminiConfig.MAX_HISTORY_MESSAGES

        if (existing != null && !catalogChanged && !historyTooLong) {
            return existing
        }

        val model = createGenerativeModel(products)
        val boundedHistory = buildSdkHistory(priorMessages)
        val newChat = model.startChat(history = boundedHistory)
        activeChat = newChat
        lastCatalogFingerprint = catalogFingerprint
        return newChat
    }

    private fun createGenerativeModel(products: List<Product>): GenerativeModel {
        val systemPrompt = ChatPromptBuilder.buildSystemInstruction(products)
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = GeminiConfig.MODEL_NAME,
            generationConfig = generationConfig {
                temperature = GeminiConfig.TEMPERATURE
                maxOutputTokens = GeminiConfig.MAX_OUTPUT_TOKENS
            },
            systemInstruction = content {
                text(systemPrompt)
            }
        )
    }

    /**
     * Chuyển lịch sử tin nhắn cục bộ sang định dạng Content của Firebase AI Logic,
     * giới hạn số lượt gần nhất và bảo đảm cặp lượt hợp lệ (bắt đầu từ user, xen kẽ user/model).
     */
    private fun buildSdkHistory(messages: List<ChatMessage>): List<Content> {
        val cleanMessages = messages
            .filter { !it.isStreaming && !it.isError && it.text.isNotBlank() }
            .filterNot { it.role == ChatRole.AI && it.text == GeminiConfig.WELCOME_MESSAGE }
            .takeLast(GeminiConfig.MAX_HISTORY_MESSAGES)

        val result = mutableListOf<Content>()
        var expectedRole = ChatRole.USER
        for (msg in cleanMessages) {
            if (msg.role != expectedRole) continue
            val sdkRole = if (msg.role == ChatRole.USER) "user" else "model"
            result.add(content(role = sdkRole) { text(msg.text) })
            expectedRole = if (expectedRole == ChatRole.USER) ChatRole.AI else ChatRole.USER
        }
        // Không kết thúc lịch sử bằng lượt user đơn lẻ trước khi gửi tin nhắn mới
        if (result.isNotEmpty() && result.last().role == "user") {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun mapExceptionToVietnamese(e: Throwable): String {
        if (e is TimeoutCancellationException || e is SocketTimeoutException) {
            return "COFFEE AI phản hồi quá thời gian chờ. Vui lòng thử lại sau giây lát."
        }
        if (e is UnknownHostException || e is ConnectException) {
            return "Không thể kết nối máy chủ Firebase/Gemini. Vui lòng kiểm tra kết nối Internet."
        }

        val raw = buildString {
            append(e.message.orEmpty())
            var cause = e.cause
            var depth = 0
            while (cause != null && depth < 3) {
                append(" ")
                append(cause.message.orEmpty())
                cause = cause.cause
                depth++
            }
        }.lowercase()

        return when {
            raw.contains("app check") || raw.contains("appcheck") || raw.contains("attestation") ->
                "Chưa xác thực được Firebase App Check. Nếu bạn đang chạy bản Debug, hãy lấy Debug Token trong Logcat (DebugAppCheckProvider) và đăng ký tại Firebase Console → App Check."

            raw.contains("overloaded") || raw.contains("503") || raw.contains("unavailable") ->
                "Máy chủ Google Gemini hiện đang quá tải tạm thời (503). Bạn vui lòng đợi vài giây rồi thử gửi lại nhé."

            raw.contains("429") || raw.contains("resource_exhausted") || raw.contains("quota") ->
                "COFFEE AI tạm thời đạt giới hạn miễn phí (quota) của Google Gemini. Vui lòng đợi một lát rồi thử lại."

            raw.contains("rate limit") || raw.contains("too many requests") ->
                "Bạn đang gửi yêu cầu quá nhanh vượt tốc độ cho phép. Vui lòng đợi vài giây rồi thử lại."

            raw.contains("not found") || raw.contains("404") || raw.contains("model") && (raw.contains("unavailable") || raw.contains("not supported") || raw.contains("region") || raw.contains("location")) ->
                "Mô hình miễn phí ${GeminiConfig.MODEL_NAME} hiện chưa khả dụng cho tài khoản hoặc khu vực này. Vui lòng kiểm tra lại cấu hình Firebase AI Logic trong Firebase Console."

            raw.contains("api has not been used") || raw.contains("service_disabled") || raw.contains("not enabled") || raw.contains("permission_denied") || raw.contains("403") ->
                "Firebase AI Logic (Gemini Developer API) chưa được bật hoặc App Check chưa được đăng ký Debug Token cho ứng dụng này trên Firebase Console."

            raw.contains("unauthenticated") || raw.contains("401") || raw.contains("api key") ->
                "Không thể xác thực kết nối Gemini qua Firebase. Vui lòng kiểm tra lại cấu hình Firebase AI Logic và App Check."

            raw.contains("unable to resolve host") || raw.contains("network") || e is IOException ->
                "Kết nối mạng bị gián đoạn khi đang trò chuyện với COFFEE AI. Vui lòng kiểm tra Internet và thử lại."

            else ->
                "COFFEE AI tạm thời gặp sự cố khi xử lý câu hỏi. Vui lòng thử lại sau ít phút."
        }
    }

    companion object {
        private const val TAG = "GeminiChatRepository"
    }
}
