package com.example.data

enum class SpeechLanguageMode(
    val code: String,
    val shortLabel: String,
    val hindiLabel: String,
    val englishHint: String
) {
    AUTO("auto", "Auto", "ऑटो भाषा", "Hindi / Gujarati / EN"),
    HINDI("hi-IN", "हिंदी", "हिंदी (Hindi)", "hi-IN"),
    GUJARATI("gu-IN", "ગુજરાતી", "ગુજરાતી (Gujarati)", "gu-IN"),
    ENGLISH("en-IN", "EN", "English (India)", "en-IN");

    companion object {
        fun fromCode(code: String): SpeechLanguageMode =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class OrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class AppTab(
    val hindiLabel: String,
    val englishHint: String
) {
    HOME("साथी", "Voice"),
    CONTROLS("नियंत्रण", "Controls"),
    MEMORY("यादें", "Tasks"),
    PROFILE("प्रोफ़ाइल", "Profile")
}

data class UserProfile(
    val name: String = "",
    val preferredLanguage: SpeechLanguageMode = SpeechLanguageMode.AUTO,
    val interests: String = "",
    val onboardingCompleted: Boolean = false,
    val handsFreeEnabled: Boolean = false,
    val ttsEnabled: Boolean = true,
    val accessibilityExplained: Boolean = false
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

enum class ActionType {
    OPEN_APP,
    CALL_PHONE,
    OPEN_DIALER,
    SEND_SMS,
    SEND_WHATSAPP,
    TORCH_ON,
    TORCH_OFF,
    VOLUME_UP,
    VOLUME_DOWN,
    VOLUME_MUTE,
    VOLUME_UNMUTE,
    BRIGHTNESS_SET,
    DND_TOGGLE,
    SET_ALARM,
    SET_TIMER,
    ADD_CALENDAR,
    OPEN_WIFI_SETTINGS,
    OPEN_BLUETOOTH_SETTINGS,
    OPEN_DATA_SETTINGS,
    PLAY_MEDIA,
    OPEN_MAPS,
    WEB_SEARCH,
    CREATE_NOTE,
    EDIT_NOTE,
    READ_NOTE,
    DELETE_NOTE,
    ADD_TODO,
    ADD_REMINDER,
    A11Y_TAP,
    A11Y_SCROLL,
    A11Y_TYPE,
    A11Y_HOME,
    A11Y_BACK
}

data class PendingAction(
    val id: String = System.nanoTime().toString(),
    val type: ActionType,
    val title: String,
    val description: String,
    val requiresConfirmation: Boolean,
    val target: String = "",
    val message: String = "",
    val extra: String = "",
    val numberValue: Int = 0
)

/**
 * Safety guard so Saathi never stores, saves, or reads out passwords, OTPs, or bank credentials.
 */
object SensitiveDataGuard {
    private val credentialPatterns = listOf(
        Regex("\\b(password|passwd|pwd|otp|cvv|cvc|atm pin|upi pin|mpin|netbanking|ifsc|account number|card number)\\b", RegexOption.IGNORE_CASE),
        Regex("(पासवर्ड|ओटीपी|एटीएम पिन|यूपीआई पिन|बैंक खाता|कार्ड नंबर|સીવીવી|પાસવર્ડ|ઓટીપી|બેંક ખાતું|એટીએમ પિન)")
    )
    private val cardNumberPattern = Regex("\\b(?:\\d[ -]?){13,19}\\b")
    private val phoneContextPattern = Regex("(call|dial|phone|sms|whatsapp|कॉल|फोन|फ़ोन|मैसेज|संदेश|વ્હોટ્સએપ|કોલ)", RegexOption.IGNORE_CASE)

    fun containsSensitiveInfo(text: String): Boolean {
        if (text.isBlank()) return false
        if (credentialPatterns.any { it.containsMatchIn(text) }) return true
        // Only flag long digit strings when they look like 13-19 digit card/account numbers
        // and are not part of a +country-code phone call/message instruction.
        val hasCardDigits = cardNumberPattern.findAll(text).any { match ->
            val raw = match.value
            val digitsOnly = raw.filter { it.isDigit() }
            val startIdx = match.range.first
            val precededByPlus = startIdx > 0 && text[startIdx - 1] == '+'
            val isIndianPhone = digitsOnly.length == 12 && digitsOnly.startsWith("91")
            digitsOnly.length in 13..19 && !precededByPlus && !(isIndianPhone && phoneContextPattern.containsMatchIn(text))
        }
        return hasCardDigits
    }
}
