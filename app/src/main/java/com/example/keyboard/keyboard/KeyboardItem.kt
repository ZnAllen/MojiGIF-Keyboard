package com.example.keyboard.keyboard

// 定義一個鍵盤項目
data class KeyboardItem(
    val type: ItemType,   // Emoji 或 GIF
    val content: String,   // 文字或 GIF URL / 檔案路徑
    val category: String
)

// 類型 enum
enum class ItemType {
    EMOJI,
    GIF
}
