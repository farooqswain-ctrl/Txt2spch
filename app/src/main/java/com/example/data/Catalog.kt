package com.example.data

object VoxCatalog {

    val autoDetectLanguage = LanguageOption(
        code = "auto",
        englishName = "Auto-Detect",
        nativeName = "Detect any language automatically",
        badgeCode = "AI",
        isAutoDetect = true,
    )

    val worldLanguages: List<LanguageOption> = listOf(
        LanguageOption("en-US", "English", "English", "EN"),
        LanguageOption("es-ES", "Spanish", "Español", "ES"),
        LanguageOption("fr-FR", "French", "Français", "FR"),
        LanguageOption("de-DE", "German", "Deutsch", "DE"),
        LanguageOption("ar-SA", "Arabic", "العربية", "AR"),
        LanguageOption("ur-PK", "Urdu", "اردو", "UR"),
        LanguageOption("hi-IN", "Hindi", "हिन्दी", "HI"),
        LanguageOption("bn-BD", "Bengali", "বাংলা", "BN"),
        LanguageOption("pa-PK", "Punjabi", "پنجابی / ਪੰਜਾਬੀ", "PA"),
        LanguageOption("zh-CN", "Chinese (Simplified)", "简体中文", "ZH"),
        LanguageOption("zh-TW", "Chinese (Traditional)", "繁體中文", "TW"),
        LanguageOption("ja-JP", "Japanese", "日本語", "JA"),
        LanguageOption("ko-KR", "Korean", "한국어", "KO"),
        LanguageOption("pt-BR", "Portuguese (Brazil)", "Português (BR)", "PT"),
        LanguageOption("pt-PT", "Portuguese (Portugal)", "Português (PT)", "PT"),
        LanguageOption("ru-RU", "Russian", "Русский", "RU"),
        LanguageOption("tr-TR", "Turkish", "Türkçe", "TR"),
        LanguageOption("it-IT", "Italian", "Italiano", "IT"),
        LanguageOption("nl-NL", "Dutch", "Nederlands", "NL"),
        LanguageOption("pl-PL", "Polish", "Polski", "PL"),
        LanguageOption("uk-UA", "Ukrainian", "Українська", "UK"),
        LanguageOption("fa-IR", "Persian (Farsi)", "فارسی", "FA"),
        LanguageOption("ps-AF", "Pashto", "پښتو", "PS"),
        LanguageOption("sd-PK", "Sindhi", "سنڌي", "SD"),
        LanguageOption("id-ID", "Indonesian", "Bahasa Indonesia", "ID"),
        LanguageOption("ms-MY", "Malay", "Bahasa Melayu", "MS"),
        LanguageOption("vi-VN", "Vietnamese", "Tiếng Việt", "VI"),
        LanguageOption("th-TH", "Thai", "ไทย", "TH"),
        LanguageOption("fil-PH", "Filipino (Tagalog)", "Filipino", "TL"),
        LanguageOption("ta-IN", "Tamil", "தமிழ்", "TA"),
        LanguageOption("te-IN", "Telugu", "తెలుగు", "TE"),
        LanguageOption("mr-IN", "Marathi", "मराठी", "MR"),
        LanguageOption("gu-IN", "Gujarati", "ગુજરાતી", "GU"),
        LanguageOption("kn-IN", "Kannada", "ಕನ್ನಡ", "KN"),
        LanguageOption("ml-IN", "Malayalam", "മലയാളം", "ML"),
        LanguageOption("ne-NP", "Nepali", "नेपाली", "NE"),
        LanguageOption("si-LK", "Sinhala", "සිංහල", "SI"),
        LanguageOption("my-MM", "Burmese", "မြန်မာ", "MY"),
        LanguageOption("sw-KE", "Swahili", "Kiswahili", "SW"),
        LanguageOption("am-ET", "Amharic", "አማርኛ", "AM"),
        LanguageOption("ha-NG", "Hausa", "Hausa", "HA"),
        LanguageOption("yo-NG", "Yoruba", "Yorùbá", "YO"),
        LanguageOption("ig-NG", "Igbo", "Igbo", "IG"),
        LanguageOption("so-SO", "Somali", "Soomaali", "SO"),
        LanguageOption("af-ZA", "Afrikaans", "Afrikaans", "AF"),
        LanguageOption("zu-ZA", "Zulu", "isiZulu", "ZU"),
        LanguageOption("el-GR", "Greek", "Ελληνικά", "EL"),
        LanguageOption("he-IL", "Hebrew", "עברית", "HE"),
        LanguageOption("sv-SE", "Swedish", "Svenska", "SV"),
        LanguageOption("no-NO", "Norwegian", "Norsk", "NO"),
        LanguageOption("da-DK", "Danish", "Dansk", "DA"),
        LanguageOption("fi-FI", "Finnish", "Suomi", "FI"),
        LanguageOption("cs-CZ", "Czech", "Čeština", "CS"),
        LanguageOption("sk-SK", "Slovak", "Slovenčina", "SK"),
        LanguageOption("ro-RO", "Romanian", "Română", "RO"),
        LanguageOption("hu-HU", "Hungarian", "Magyar", "HU"),
        LanguageOption("bg-BG", "Bulgarian", "Български", "BG"),
        LanguageOption("hr-HR", "Croatian", "Hrvatski", "HR"),
        LanguageOption("sr-RS", "Serbian", "Српски", "SR"),
        LanguageOption("ca-ES", "Catalan", "Català", "CA"),
        LanguageOption("uz-UZ", "Uzbek", "Oʻzbek", "UZ"),
        LanguageOption("kk-KZ", "Kazakh", "Қазақша", "KK"),
        LanguageOption("az-AZ", "Azerbaijani", "Azərbaycan", "AZ"),
        LanguageOption("ka-GE", "Georgian", "ქართული", "KA"),
        LanguageOption("hy-AM", "Armenian", "Հայերեն", "HY"),
        LanguageOption("cy-GB", "Welsh", "Cymraeg", "CY"),
        LanguageOption("ga-IE", "Irish", "Gaeilge", "GA"),
        LanguageOption("is-IS", "Icelandic", "Íslenska", "IS"),
        LanguageOption("la", "Latin", "Latina", "LA"),
    )

    val aiVoices: List<VoiceProfile> = listOf(
        VoiceProfile("Kore", "Kore", "Crisp & warm", "Balanced"),
        VoiceProfile("Aoede", "Aoede", "Smooth & breezy", "Expressive"),
        VoiceProfile("Zephyr", "Zephyr", "Bright & clear", "Clear"),
        VoiceProfile("Puck", "Puck", "Lively & upbeat", "Energetic"),
        VoiceProfile("Charon", "Charon", "Deep & steady", "Warm Low"),
        VoiceProfile("Fenrir", "Fenrir", "Bold & confident", "Broadcast"),
        VoiceProfile("Leda", "Leda", "Gentle & young", "Soft"),
        VoiceProfile("Orus", "Orus", "Firm & calm", "Grounded"),
    )

    val speedOptions: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    val starterPresets: List<StarterPreset> = listOf(
        StarterPreset(
            id = "greeting",
            category = "Business",
            title = "Customer Welcome",
            text = "Hello! Thank you for reaching out. We received your message and will reply shortly with full details.",
            suggestedTargetCode = "es-ES",
            suggestedTone = VoiceTone.FRIENDLY,
        ),
        StarterPreset(
            id = "order_ready",
            category = "Business",
            title = "Order Ready Notice",
            text = "Your order is packed and ready for pickup. Please bring your confirmation code when you arrive.",
            suggestedTargetCode = "ar-SA",
            suggestedTone = VoiceTone.NATURAL,
        ),
        StarterPreset(
            id = "delivery",
            category = "Business",
            title = "Delivery Update",
            text = "Good news! Your package is out for delivery today and should arrive within the next two hours.",
            suggestedTargetCode = "ur-PK",
            suggestedTone = VoiceTone.FRIENDLY,
        ),
        StarterPreset(
            id = "appointment",
            category = "Schedule",
            title = "Appointment Reminder",
            text = "This is a friendly reminder about your appointment tomorrow at ten in the morning. Please let us know if you need to reschedule.",
            suggestedTargetCode = "fr-FR",
            suggestedTone = VoiceTone.SLOW_CLEAR,
        ),
        StarterPreset(
            id = "thank_you",
            category = "Personal",
            title = "Warm Thank You",
            text = "Thank you so much for your kindness and support today. I truly appreciate you taking the time to help.",
            suggestedTargetCode = "ja-JP",
            suggestedTone = VoiceTone.CALM,
        ),
        StarterPreset(
            id = "travel",
            category = "Travel",
            title = "Asking Directions",
            text = "Excuse me, could you please point me toward the nearest train station? Thank you for your help!",
            suggestedTargetCode = "de-DE",
            suggestedTone = VoiceTone.SLOW_CLEAR,
        ),
        StarterPreset(
            id = "announcement",
            category = "Broadcast",
            title = "Team Announcement",
            text = "Attention everyone: our weekly update call starts in fifteen minutes. Please join using the link shared in the group chat.",
            suggestedTargetCode = "hi-IN",
            suggestedTone = VoiceTone.NEWS_ANCHOR,
        ),
        StarterPreset(
            id = "story",
            category = "Creative",
            title = "Story Opening",
            text = "Just before sunrise, the harbor grew quiet enough to hear distant bells ringing across the misty water.",
            suggestedTargetCode = "it-IT",
            suggestedTone = VoiceTone.STORYTELLER,
        ),
    )

    fun findLanguageByCode(code: String): LanguageOption {
        if (code == "auto") return autoDetectLanguage
        return worldLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: LanguageOption(
                code = code,
                englishName = code,
                nativeName = "Custom language",
                badgeCode = code.take(2).uppercase(),
                isCustom = true,
            )
    }

    fun customLanguage(name: String): LanguageOption {
        val cleaned = name.trim()
        val badge = cleaned.filter { it.isLetter() }.take(2).uppercase().ifEmpty { "LG" }
        return LanguageOption(
            code = cleaned,
            englishName = cleaned,
            nativeName = "Custom language",
            badgeCode = badge,
            isCustom = true,
        )
    }

    fun findVoice(voiceId: String): VoiceProfile =
        aiVoices.firstOrNull { it.id.equals(voiceId, ignoreCase = true) } ?: aiVoices.first()
}
