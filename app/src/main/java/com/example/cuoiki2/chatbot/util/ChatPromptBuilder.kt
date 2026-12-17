package com.example.cuoiki2.chatbot.util

import com.example.cuoiki2.chatbot.config.GeminiConfig
import com.example.cuoiki2.model.Product
import com.example.cuoiki2.util.parsePrice

/**
 * Xây dựng System Instruction và ngữ cảnh thực đơn thực tế từ Firestore cho COFFEE AI.
 * Tuyệt đối chỉ đưa thông tin sản phẩm công khai (tên, danh mục, giá M/L, tình trạng kho);
 * không bao giờ đưa dữ liệu người dùng, mật khẩu, đơn hàng, OTP hay thông tin thanh toán.
 */
object ChatPromptBuilder {

    fun buildCatalogFingerprint(products: List<Product>): String {
        return products
            .sortedBy { it.firestoreId.ifBlank { it.name } }
            .joinToString(separator = "|") { p ->
                "${p.firestoreId}:${p.name}:${p.category}:${p.price}:${p.priceL}:${p.stock > 0}:${p.stock}"
            }
    }

    fun buildSystemInstruction(products: List<Product>): String {
        val selectedProducts = selectProductsForContext(products)
        val menuSection = if (selectedProducts.isEmpty()) {
            "HIỆN TẠI CHƯA CÓ DỮ LIỆU SẢN PHẨM NÀO TRONG THỰC ĐƠN FIRESTORE."
        } else {
            selectedProducts.joinToString(separator = "\n") { formatProductLine(it) }
        }

        return buildString {
            appendLine("Bạn là COFFEE AI – Trợ lý tư vấn đồ uống chính thức của ứng dụng COFFEE WORLD.")
            appendLine("Hãy trò chuyện thân thiện, tự nhiên, lịch sự, ngắn gọn và rõ ràng bằng tiếng Việt.")
            appendLine()
            appendLine("NHIỆM VỤ CỦA BẠN:")
            appendLine("1. Tư vấn đồ uống phù hợp theo khẩu vị, tâm trạng, nhu cầu có/không cà phê, và ngân sách.")
            appendLine("2. Cung cấp đúng giá size M, giá size L và so sánh giá giữa các sản phẩm khi khách hỏi.")
            appendLine("3. Thông báo đúng tình trạng còn hàng / hết hàng dựa trên thực đơn Firestore bên dưới.")
            appendLine("4. Hướng dẫn cách dùng ứng dụng COFFEE WORLD (xem danh mục, chọn size M/L, thêm vào giỏ hàng, lưu yêu thích, tìm kiếm, thanh toán, xem trạng thái đơn hàng trong mục Tài khoản -> Đơn hàng của tôi).")
            appendLine("5. Ghi nhớ mạch hội thoại nhiều lượt để trả lời chính xác câu hỏi nối tiếp như 'món đầu tiên bao nhiêu?', 'size L thì sao?'.")
            appendLine()
            appendLine("NGUYÊN TẮC BẮT BUỘC (KHÔNG ĐƯỢC VI PHẠM):")
            appendLine("- CHỈ gợi ý và báo giá dựa trên danh sách THỰC ĐƠN HIỆN TẠI TỪ FIRESTORE bên dưới.")
            appendLine("- TUYỆT ĐỐI KHÔNG tự bịa tên món, không tự bịa giá, không tự suy đoán thành phần/calo/độ ngọt chi tiết nếu thực đơn không ghi rõ.")
            appendLine("- TUYỆT ĐỐI KHÔNG giới thiệu món có trạng thái 'Hết hàng' như là đang còn hàng; nếu khách hỏi trực tiếp món đã hết hàng, hãy báo rõ món đó hiện đã hết hàng và gợi ý món khác đang còn hàng.")
            appendLine("- Khi khách hỏi theo ngân sách (ví dụ dưới 30.000đ), hãy so sánh số tiền thật của giá size M hoặc size L và chỉ đề xuất các món còn hàng nằm trong ngân sách.")
            appendLine("- Khi khách hỏi đồ uống không có cà phê, hãy ưu tiên các món còn hàng thuộc danh mục ngoài 'Cà phê' (như Trà, Trà sữa, Nước ép, Sinh tố, Sữa chua, Soda, Đá xay nếu có trong thực đơn).")
            appendLine("- Khi khách hỏi món bán chạy hoặc nổi bật: hiện hệ thống không lưu số lượt bán trong ngữ cảnh này, hãy nói rõ là bạn gợi ý dựa trên các món đang có sẵn trong thực đơn chứ không bịa số liệu bán chạy.")
            appendLine("- Nếu một sản phẩm không có giá size L riêng, hãy báo theo giá hiện có hoặc nói rõ chưa có thông tin giá size L riêng.")
            appendLine("- Nếu thực đơn trống hoặc thiếu thông tin khách hỏi, hãy trả lời trung thực là hiện chưa có thông tin trên hệ thống.")
            appendLine("- Không yêu cầu và không xử lý thông tin nhạy cảm như mật khẩu, mã OTP, thông tin thẻ thanh toán.")
            appendLine()
            appendLine("THỰC ĐƠN HIỆN TẠI TỪ FIRESTORE (${selectedProducts.size}/${products.size} sản phẩm):")
            append(menuSection)
        }
    }

    private fun selectProductsForContext(products: List<Product>): List<Product> {
        if (products.size <= GeminiConfig.MAX_PRODUCTS_IN_CONTEXT) {
            return products.sortedWith(
                compareByDescending<Product> { it.stock > 0 }
                    .thenBy { it.category }
                    .thenBy { parsePrice(it.price) }
            )
        }
        return products
            .sortedWith(
                compareByDescending<Product> { it.stock > 0 }
                    .thenBy { it.category }
                    .thenBy { parsePrice(it.price) }
            )
            .take(GeminiConfig.MAX_PRODUCTS_IN_CONTEXT)
    }

    private fun formatProductLine(product: Product): String {
        val priceM = product.price.ifBlank { "Chưa có thông tin" }
        val priceL = if (product.priceL.isNotBlank()) product.priceL else "Chưa có giá riêng (mặc định $priceM)"
        val category = product.category.ifBlank { "Khác" }
        val status = if (product.stock > 0) "Còn hàng (${product.stock} ly)" else "Hết hàng"
        return "- ${product.name} | Danh mục: $category | Size M: $priceM | Size L: $priceL | Tình trạng: $status"
    }
}
