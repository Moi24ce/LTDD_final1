package com.example.cuoiki2.chatbot.config

/**
 * Cấu hình tập trung cho COFFEE AI sử dụng Firebase AI Logic (Gemini Developer API Free Tier).
 * Không sử dụng Vertex AI trả phí, không dùng Grounding / Image Generation / TTS trả phí,
 * và không tự động fallback sang model trả phí.
 */
object GeminiConfig {
    /**
     * Model thuộc Gemini Developer API Free Tier trên Firebase AI Logic (gói Spark, không cần Billing).
     * Đã chuyển từ gemini-3.8-flash sang gemini-3.5-flash-lite để phản hồi nhanh và tránh lỗi quá tải 503.
     */
    const val MODEL_NAME = "gemini-3.5-flash-lite"

    // Giới hạn đầu vào / đầu ra để kiểm soát quota miễn phí
    const val MAX_USER_MESSAGE_LENGTH = 500
    const val MAX_OUTPUT_TOKENS = 1024
    const val TEMPERATURE = 0.5f

    // Giới hạn ngữ cảnh hội thoại và dữ liệu sản phẩm gửi kèm
    const val MAX_HISTORY_MESSAGES = 10
    const val MAX_STORED_MESSAGES = 40
    const val MAX_PRODUCTS_IN_CONTEXT = 60

    // Giới hạn tốc độ gửi cục bộ chống spam & timeout hợp lý
    const val MIN_SEND_INTERVAL_MS = 2_500L
    const val REQUEST_TIMEOUT_MS = 60_000L

    const val WELCOME_MESSAGE =
        "Xin chào! Tôi là COFFEE AI. Tôi có thể giúp bạn lựa chọn thức uống phù hợp hôm nay."

    val QUICK_SUGGESTIONS = listOf(
        "Gợi ý đồ uống dưới 30.000đ",
        "Tôi thích cà phê ít ngọt",
        "Gợi ý đồ uống trái cây",
        "Đồ uống nào đang bán chạy?"
    )
}
