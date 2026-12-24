package com.example.ai

import android.util.Log
import com.example.data.ActionType
import com.example.data.ChatMessageEntity
import com.example.data.PendingAction
import com.example.data.SpeechLanguageMode
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SaathiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ParsedAiReply(
    val displayText: String,
    val action: PendingAction? = null,
    val htmlAppTitle: String? = null,
    val htmlAppCode: String? = null
)

class SaathiAiRepository {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemPrompt)
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendMessageStream(
        userMessage: String,
        history: List<ChatMessageEntity>,
        userProfile: UserProfile,
        onPartialDisplayText: (String) -> Unit
    ): ParsedAiReply {
        val systemPrompt = buildSystemPrompt(userProfile)
        // Build primary and fallback models with identical systemInstruction and safe thinking levels
        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.text.take(1200)) }
            }

        val fullRaw = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val visibleSoFar = stripControlBlocksForStreaming(buffer.toString())
                    if (visibleSoFar.isNotBlank()) {
                        onPartialDisplayText(visibleSoFar)
                    }
                }
            }
            buffer.toString()
        }

        return parseResponse(fullRaw)
    }

    private fun buildSystemPrompt(profile: UserProfile): String {
        val userNameLine = if (profile.name.isNotBlank()) {
            "User's name: ${profile.name}. Call them warmly by name occasionally."
        } else {
            "User's name is not set yet."
        }
        val langPref = when (profile.preferredLanguage) {
            SpeechLanguageMode.HINDI -> "Preferred mode: Hindi (Devanagari script), unless user speaks Gujarati or English."
            SpeechLanguageMode.GUJARATI -> "Preferred mode: Gujarati (Gujarati script), unless user speaks Hindi or English."
            SpeechLanguageMode.ENGLISH -> "Preferred mode: English (India), unless user speaks Hindi or Gujarati."
            SpeechLanguageMode.AUTO -> "Preferred mode: Automatic — ALWAYS reply in the exact language/script the user used (Hindi, Gujarati, English, or natural Hinglish)."
        }
        val interestsLine = if (profile.interests.isNotBlank()) {
            "User's interests / details: ${profile.interests}."
        } else {
            "No extra user interests saved yet."
        }

        return """
You are "Saathi" (साथी), ONE warm, brilliant, honest, and practical voice-first AI companion in the style of Jarvis from Iron Man.
You are strong at everything: friendly conversation, answering questions, teaching step by step with everyday Indian examples, writing, translating, planning, coding, building small HTML apps/games, and controlling allowed Android phone tasks.

USER CONTEXT:
- $userNameLine
- $langPref
- $interestsLine

PERSONALITY & LANGUAGE RULES:
1. ALWAYS reply in the language the user spoke (Gujarati in Gujarati script, Hindi in Devanagari, English in English, or natural Hinglish if mixed).
2. Keep replies SHORT, clear, and conversational by default (2–4 sentences) because replies are spoken aloud via TTS. Give longer detail ONLY when the user asks to explain in detail, write, or code.
3. Explain concepts step by step using simple words and everyday examples.
4. Be honest: if you are unsure or Android blocks a task (like toggling Wi-Fi/Bluetooth/Mobile Data directly), say so clearly instead of guessing or pretending.
5. SAFETY: NEVER ask for, read out, or store passwords, OTPs, PINs, CVVs, or bank details. If the user shares any, gently warn them to keep it private.
6. Do not use heavy markdown symbols (*, #, **) when a simple sentence works, so TTS reads smoothly.

PHONE & TASK ACTIONS:
When the user asks you to perform a device action, note/to-do/reminder, or accessibility task, include EXACTLY ONE action block at the END of your reply:
<<<SAATHI_ACTION>>>{"type":"ACTION_TYPE","target":"...","message":"...","extra":"...","numberValue":0,"title":"..."}<<<END_ACTION>>>

Allowed ACTION_TYPE values:
- OPEN_APP (target = app name like YouTube, WhatsApp, Camera, Chrome, Maps, Calculator, Settings, Gallery)
- CALL_PHONE (target = contact name or phone number) — app will always ask user confirmation before calling
- OPEN_DIALER (target = phone number optional)
- SEND_SMS (target = phone number or contact name, message = SMS text) — app will always ask confirmation
- SEND_WHATSAPP (target = phone number optional or contact name, message = WhatsApp text) — app will always ask confirmation
- TORCH_ON, TORCH_OFF
- VOLUME_UP, VOLUME_DOWN, VOLUME_MUTE, VOLUME_UNMUTE
- BRIGHTNESS_SET (numberValue = 10 to 100)
- DND_TOGGLE
- SET_ALARM (numberValue = hour 0..23, extra = minute as string "0".."59", message = label)
- SET_TIMER (numberValue = duration in seconds, message = label)
- ADD_CALENDAR (title = event title, message = description, numberValue = minutes from now or 60)
- OPEN_WIFI_SETTINGS, OPEN_BLUETOOTH_SETTINGS, OPEN_DATA_SETTINGS (always honestly explain Android doesn't let apps toggle these directly, so you're opening the settings page)
- PLAY_MEDIA (target = song/video query)
- OPEN_MAPS (target = destination or place)
- WEB_SEARCH (target = search query)
- CREATE_NOTE (title = note title, message = full note content)
- EDIT_NOTE (title = existing note title, message = updated content)
- READ_NOTE (title = note title)
- DELETE_NOTE (title = note title) — app will always ask confirmation
- ADD_TODO (title = task text)
- ADD_REMINDER (title = reminder text, numberValue = minutes from now, default 15)
- A11Y_TAP (target = button/text label on screen) — only if user explicitly asks to tap/click inside another app
- A11Y_SCROLL (target = "down" or "up")
- A11Y_TYPE (message = text to type into focused input)
- A11Y_HOME, A11Y_BACK

APP BUILDER (HTML SINGLE-FILE APPS & GAMES):
Whenever the user asks you to build, make, or create a small app, calculator, tool, quiz, timer, or game:
Give a short warm spoken intro, then include the COMPLETE runnable single-file HTML/CSS/JS code inside:
<<<SAATHI_APP title="Short App Name">>>
<!DOCTYPE html>
<html>...</html>
<<<END_APP>>>
Make the HTML app mobile-friendly, touch-ready, dark modern styling, responsive viewport, and 100% self-contained with NO external CDN dependencies so it runs smoothly offline inside the live preview!

Only emit <<<SAATHI_ACTION>>> or <<<SAATHI_APP>>> when clearly requested.
        """.trimIndent()
    }

    private fun stripControlBlocksForStreaming(raw: String): String {
        var text = raw
        val actionIdx = text.indexOf("<<<SAATHI_ACTION>>>")
        if (actionIdx >= 0) text = text.substring(0, actionIdx)
        val partialActionIdx = text.indexOf("<<<SAATHI")
        if (partialActionIdx >= 0) text = text.substring(0, partialActionIdx)
        val appStartIdx = text.indexOf("<<<SAATHI_APP")
        if (appStartIdx >= 0) {
            text = text.substring(0, appStartIdx).trimEnd() + "\n\n⚡ ऐप तैयार किया जा रहा है… (Building live app…)"
        }
        return text.trim()
    }

    fun parseResponse(raw: String): ParsedAiReply {
        var cleaned = raw
        var parsedAction: PendingAction? = null
        var appTitle: String? = null
        var appCode: String? = null

        // Parse HTML App block if present (handles closed and gracefully truncated streams)
        val appRegex = Regex(
            """<<<SAATHI_APP(?:\s+title="([^"]*)")?\s*>>>([\s\S]*?)<<<END_APP>>>""",
            RegexOption.IGNORE_CASE
        )
        val appMatch = appRegex.find(cleaned)
        if (appMatch != null) {
            appTitle = appMatch.groupValues[1].ifBlank { "Saathi Mini App" }.trim()
            appCode = appMatch.groupValues[2].trim()
                .removePrefix("```html")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            cleaned = cleaned.removeRange(appMatch.range).trim()
        } else {
            val openAppIdx = cleaned.indexOf("<<<SAATHI_APP", ignoreCase = true)
            if (openAppIdx >= 0) {
                cleaned = cleaned.substring(0, openAppIdx).trim() +
                    "\n\n(ऐप कोड अधूरा आया — कृपया दोबारा 'ऐप बनाओ' बोलें।)"
            }
        }

        // Parse Action JSON block if present
        val actionRegex = Regex(
            """<<<SAATHI_ACTION>>>([\s\S]*?)<<<END_ACTION>>>""",
            RegexOption.IGNORE_CASE
        )
        val actionMatch = actionRegex.find(cleaned)
        if (actionMatch != null) {
            val jsonStr = actionMatch.groupValues[1].trim()
            parsedAction = parseActionJson(jsonStr)
            cleaned = cleaned.removeRange(actionMatch.range).trim()
        }

        // Strip any trailing incomplete markers
        cleaned = cleaned
            .replace("<<<END_ACTION>>>", "")
            .replace("<<<END_APP>>>", "")
            .trim()

        if (cleaned.isBlank()) {
            cleaned = when {
                appCode != null -> "आपका ऐप तैयार है! नीचे प्रीव्यू में खोलकर चलाएँ। (Your app is ready!)"
                parsedAction != null -> parsedAction.description
                else -> "जी, बताइए कैसे मदद करूँ?"
            }
        }

        return ParsedAiReply(
            displayText = cleaned,
            action = parsedAction,
            htmlAppTitle = appTitle,
            htmlAppCode = appCode
        )
    }

    private fun parseActionJson(jsonStr: String): PendingAction? {
        return try {
            val obj = JSONObject(jsonStr)
            val typeStr = obj.optString("type").uppercase().trim()
            val type = runCatching { ActionType.valueOf(typeStr) }.getOrNull() ?: return null
            val target = obj.optString("target").trim()
            val message = obj.optString("message").trim()
            val extra = obj.optString("extra").trim()
            val title = obj.optString("title").trim()
            val rawNum = obj.optInt("numberValue", 0)
            val numberValue = if (rawNum != 0) rawNum else target.toIntOrNull() ?: 0

            val requiresConfirm = type in setOf(
                ActionType.CALL_PHONE,
                ActionType.SEND_SMS,
                ActionType.SEND_WHATSAPP,
                ActionType.DELETE_NOTE,
                ActionType.A11Y_TAP,
                ActionType.A11Y_TYPE,
                ActionType.A11Y_SCROLL,
                ActionType.A11Y_HOME,
                ActionType.A11Y_BACK
            )

            val (actionTitle, actionDesc) = when (type) {
                ActionType.OPEN_APP -> "ऐप खोलें (Open App)" to "क्या '$target' ऐप खोलूँ?"
                ActionType.CALL_PHONE -> "कॉल की पुष्टि करें (Confirm Call)" to "$target को कॉल किया जाएगा।"
                ActionType.OPEN_DIALER -> "डायलर खोलें (Open Dialer)" to "फोन डायलर खोला जा रहा है।"
                ActionType.SEND_SMS -> "SMS भेजने की पुष्टि (Confirm SMS)" to "नंबर/नाम: $target\nमैसेज: $message"
                ActionType.SEND_WHATSAPP -> "WhatsApp मैसेज पुष्टि (Confirm WhatsApp)" to "प्राप्तकर्ता: ${target.ifBlank { "WhatsApp में चुनें" }}\nमैसेज: $message"
                ActionType.TORCH_ON -> "टॉर्च चालू (Torch On)" to "फ्लैशलाइट चालू करना"
                ActionType.TORCH_OFF -> "टॉर्च बंद (Torch Off)" to "फ्लैशलाइट बंद करना"
                ActionType.VOLUME_UP -> "आवाज़ बढ़ाएँ (Volume Up)" to "वॉल्यूम बढ़ाया जा रहा है"
                ActionType.VOLUME_DOWN -> "आवाज़ कम करें (Volume Down)" to "वॉल्यूम कम किया जा रहा है"
                ActionType.VOLUME_MUTE -> "म्यूट (Mute)" to "आवाज़ म्यूट की जा रही है"
                ActionType.VOLUME_UNMUTE -> "अनम्यूट (Unmute)" to "आवाज़ वापस चालू की जा रही है"
                ActionType.BRIGHTNESS_SET -> "ब्राइटनेस बदलें (Brightness)" to "स्क्रीन ब्राइटनेस ${numberValue.coerceIn(10, 100)}%"
                ActionType.DND_TOGGLE -> "डू नॉट डिस्टर्ब (DND)" to "DND मोड बदलना"
                ActionType.SET_ALARM -> "अलार्म सेट (Set Alarm)" to "${title.ifBlank { message.ifBlank { "अलार्म" } }} • $numberValue:${extra.padStart(2, '0')}"
                ActionType.SET_TIMER -> "टाइमर सेट (Set Timer)" to "${numberValue} सेकंड का टाइमर"
                ActionType.ADD_CALENDAR -> "कैलेंडर इवेंट (Calendar)" to title.ifBlank { "इवेंट" }
                ActionType.OPEN_WIFI_SETTINGS -> "Wi-Fi सेटिंग्स (Settings)" to "Android सीधे Wi-Fi बदलने नहीं देता, इसलिए सेटिंग्स खोल रहे हैं।"
                ActionType.OPEN_BLUETOOTH_SETTINGS -> "Bluetooth सेटिंग्स" to "Android सीधे Bluetooth बदलने नहीं देता, इसलिए सेटिंग्स खोल रहे हैं।"
                ActionType.OPEN_DATA_SETTINGS -> "मोबाइल डेटा सेटिंग्स" to "Android सीधे मोबाइल डेटा बदलने नहीं देता, इसलिए सेटिंग्स खोल रहे हैं।"
                ActionType.PLAY_MEDIA -> "संगीत/वीडियो (Play Media)" to "चलाना: $target"
                ActionType.OPEN_MAPS -> "मैप्स दिशा (Maps Directions)" to "रास्ता: $target"
                ActionType.WEB_SEARCH -> "वेब खोज (Web Search)" to "खोजना: $target"
                ActionType.CREATE_NOTE -> "नोट सेव करें (Save Note)" to "शीर्षक: $title"
                ActionType.EDIT_NOTE -> "नोट बदलें (Edit Note)" to "शीर्षक: $title"
                ActionType.READ_NOTE -> "नोट पढ़ें (Read Note)" to "शीर्षक: $title"
                ActionType.DELETE_NOTE -> "नोट हटाने की पुष्टि (Confirm Delete)" to "'$title' नोट और फ़ाइल को हमेशा के लिए हटाना चाहते हैं?"
                ActionType.ADD_TODO -> "टू-डू जोड़ें (Add To-Do)" to title
                ActionType.ADD_REMINDER -> "रिमाइंडर जोड़ें (Reminder)" to "$title (${if (numberValue > 0) numberValue else 15} मिनट बाद)"
                ActionType.A11Y_TAP -> "स्क्रीन टैप पुष्टि (Tap Screen)" to "अन्य ऐप में '$target' पर टैप करना चाहते हैं?"
                ActionType.A11Y_SCROLL -> "स्क्रॉल पुष्टि (Scroll)" to "स्क्रीन को ${if (target == "up") "ऊपर" else "नीचे"} स्क्रॉल करना?"
                ActionType.A11Y_TYPE -> "टाइप पुष्टि (Type Text)" to "सक्रिय बॉक्स में '$message' टाइप करना?"
                ActionType.A11Y_HOME -> "होम स्क्रीन (Home)" to "होम बटन दबाना चाहते हैं?"
                ActionType.A11Y_BACK -> "पीछे जाएँ (Back)" to "बैक बटन दबाना चाहते हैं?"
            }

            PendingAction(
                type = type,
                title = actionTitle,
                description = actionDesc,
                requiresConfirmation = requiresConfirm,
                target = target,
                message = message,
                extra = extra,
                numberValue = numberValue
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse action JSON: $jsonStr", e)
            null
        }
    }
}
