package com.example.cuoiki2.chatbot.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.cuoiki2.chatbot.config.GeminiConfig
import com.example.cuoiki2.chatbot.model.ChatMessage
import com.example.cuoiki2.chatbot.model.ChatRole
import com.example.cuoiki2.chatbot.repository.ChatStreamEvent
import com.example.cuoiki2.chatbot.repository.GeminiChatRepository
import com.example.cuoiki2.chatbot.util.ChatHistoryStorage
import com.example.cuoiki2.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ChatbotViewModel(
    application: Application,
    productRepository: ProductRepository
) : AndroidViewModel(application) {

    private val storage = ChatHistoryStorage(application)
    private val repository = GeminiChatRepository(application, productRepository)

    private val _messages = MutableLiveData<List<ChatMessage>>()
    val messages: LiveData<List<ChatMessage>> = _messages

    private val _isGenerating = MutableLiveData(false)
    val isGenerating: LiveData<Boolean> = _isGenerating

    private val _statusText = MutableLiveData("Trực tuyến · Sẵn sàng tư vấn")
    val statusText: LiveData<String> = _statusText

    private val _noticeMessage = MutableLiveData<String?>(null)
    val noticeMessage: LiveData<String?> = _noticeMessage

    private val _showQuickSuggestions = MutableLiveData(true)
    val showQuickSuggestions: LiveData<Boolean> = _showQuickSuggestions

    private var currentStreamJob: Job? = null
    private var lastSentElapsedMs: Long = 0L
    private var lastSentPrompt: String = ""
    private var activeAccountKey: String? = null

    init {
        // Xóa dữ liệu lịch sử cũ (nếu có từ phiên bản trước) để mỗi lần mở cửa sổ là cuộc trò chuyện mới.
        // Trong cùng phiên mở, ViewModel vẫn giữ nguyên tin nhắn khi xoay màn hình.
        storage.clear()
        _messages.value = listOf(createWelcomeMessage())
        _showQuickSuggestions.value = true
    }

    /**
     * Đảm bảo nếu tài khoản đăng nhập thay đổi (đăng xuất / đăng nhập tài khoản khác),
     * cửa sổ chatbot lập tức làm mới sang cuộc trò chuyện mới.
     */
    fun syncAccount(accountKey: String) {
        val previous = activeAccountKey
        activeAccountKey = accountKey
        if (previous != null && previous != accountKey) {
            startNewConversation()
        }
    }

    fun sendMessage(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return

        if (text.length > GeminiConfig.MAX_USER_MESSAGE_LENGTH) {
            _noticeMessage.value =
                "Tin nhắn quá dài (tối đa ${GeminiConfig.MAX_USER_MESSAGE_LENGTH} ký tự). Vui lòng rút gọn giúp mình nhé."
            return
        }

        if (_isGenerating.value == true) {
            _noticeMessage.value = "COFFEE AI đang trả lời câu hỏi trước, vui lòng đợi một chút."
            return
        }

        val now = SystemClock.elapsedRealtime()
        val elapsedSinceLast = now - lastSentElapsedMs
        if (lastSentElapsedMs > 0L && elapsedSinceLast < GeminiConfig.MIN_SEND_INTERVAL_MS) {
            _noticeMessage.value = "Bạn gửi hơi nhanh, vui lòng đợi vài giây rồi gửi tiếp nhé."
            return
        }

        if (text.equals(lastSentPrompt, ignoreCase = true) && elapsedSinceLast < 8_000L) {
            _noticeMessage.value = "Bạn vừa gửi câu hỏi này rồi. Hãy thử hỏi nội dung khác hoặc đợi một chút."
            return
        }

        val priorHistory = _messages.value.orEmpty()
        val userMsg = ChatMessage(role = ChatRole.USER, text = text)
        val aiPlaceholder = ChatMessage(
            role = ChatRole.AI,
            text = "COFFEE AI đang suy nghĩ...",
            isStreaming = true
        )

        val updatedList = priorHistory + userMsg + aiPlaceholder
        _messages.value = updatedList
        _showQuickSuggestions.value = false
        _isGenerating.value = true
        _statusText.value = "COFFEE AI đang trả lời..."
        lastSentElapsedMs = now
        lastSentPrompt = text

        currentStreamJob = viewModelScope.launch {
            repository.sendMessageStream(
                userMessage = text,
                priorMessages = priorHistory
            ).collect { event ->
                when (event) {
                    is ChatStreamEvent.Chunk -> {
                        replaceAiMessage(
                            targetId = aiPlaceholder.id,
                            newText = event.accumulatedText,
                            isStreaming = true,
                            isError = false
                        )
                    }
                    is ChatStreamEvent.Completed -> {
                        replaceAiMessage(
                            targetId = aiPlaceholder.id,
                            newText = event.fullText,
                            isStreaming = false,
                            isError = false
                        )
                        _isGenerating.value = false
                        _statusText.value = "Trực tuyến · Sẵn sàng tư vấn"
                    }
                    is ChatStreamEvent.Error -> {
                        replaceAiMessage(
                            targetId = aiPlaceholder.id,
                            newText = event.userMessage,
                            isStreaming = false,
                            isError = true
                        )
                        _isGenerating.value = false
                        _statusText.value = "Trực tuyến · Sẵn sàng tư vấn"
                        // Cho phép gửi lại câu hỏi sau khi khắc phục lỗi (ví dụ bật lại mạng)
                        lastSentPrompt = ""
                    }
                }
            }
        }
    }

    fun startNewConversation() {
        currentStreamJob?.cancel()
        currentStreamJob = null
        repository.resetSession()
        storage.clear()
        lastSentPrompt = ""
        _isGenerating.value = false
        _statusText.value = "Trực tuyến · Sẵn sàng tư vấn"
        _messages.value = listOf(createWelcomeMessage())
        _showQuickSuggestions.value = true
    }

    fun clearNotice() {
        _noticeMessage.value = null
    }

    private fun replaceAiMessage(
        targetId: String,
        newText: String,
        isStreaming: Boolean,
        isError: Boolean
    ) {
        val current = _messages.value.orEmpty().toMutableList()
        val index = current.indexOfLast { it.id == targetId }
        if (index >= 0) {
            current[index] = current[index].copy(
                text = newText,
                isStreaming = isStreaming,
                isError = isError
            )
            _messages.value = current
        }
    }

    private fun createWelcomeMessage(): ChatMessage = ChatMessage(
        role = ChatRole.AI,
        text = GeminiConfig.WELCOME_MESSAGE
    )
}

class ChatbotViewModelFactory(
    private val application: Application,
    private val productRepository: ProductRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return ChatbotViewModel(application, productRepository) as T
    }
}
