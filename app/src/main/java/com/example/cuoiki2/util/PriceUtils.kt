package com.example.cuoiki2.util

fun parsePrice(price: String): Long =
    price.replace(".", "").replace("đ", "").replace(",", "").trim().toLongOrNull() ?: 0L

fun formatPrice(amount: Long): String {
    val s = amount.toString()
    val result = StringBuilder()
    s.reversed().forEachIndexed { i, c ->
        if (i > 0 && i % 3 == 0) result.append('.')
        result.append(c)
    }
    return result.reverse().toString() + "đ"
}

val productCategories = listOf(
    "Cà phê",
    "Trà",
    "Trà sữa",
    "Sữa chua",
    "Nước ép",
    "Sinh tố",
    "Soda",
    "Đá xay"
)

val categories = listOf("Tất cả") + productCategories

fun matchesCategory(productCategory: String, selectedCategory: String): Boolean {
    val selected = selectedCategory.trim()
    if (selected.equals("Tất cả", ignoreCase = true)) return true
    return productCategory.trim().equals(selected, ignoreCase = true)
}
