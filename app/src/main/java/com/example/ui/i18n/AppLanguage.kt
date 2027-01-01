package com.example.ui.i18n

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    HINDI("hi", "हिंदी", "Hindi"),
    ENGLISH("en", "English", "English"),
    JAPANESE("ja", "日本語", "Japanese"),
    KOREAN("ko", "한국어", "Korean"),
    CHINESE("zh", "中文", "Chinese"),
    BENGALI("bn", "বাংলা", "Bengali"),
    TAMIL("ta", "தமிழ்", "Tamil"),
    TELUGU("te", "తెలుగు", "Telugu"),
    MARATHI("mr", "मराठी", "Marathi"),
    SPANISH("es", "Español", "Spanish"),
    FRENCH("fr", "Français", "French"),
    ARABIC("ar", "العربية", "Arabic", isRtl = true);

    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
        }
    }
}
