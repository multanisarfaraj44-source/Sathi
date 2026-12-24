package com.example.ui

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SaathiAiRepository
import com.example.data.ActionType
import com.example.data.AppTab
import com.example.data.ChatMessageEntity
import com.example.data.GeneratedAppEntity
import com.example.data.InstalledAppInfo
import com.example.data.NoteEntity
import com.example.data.OrbState
import com.example.data.PendingAction
import com.example.data.ReminderEntity
import com.example.data.SaathiDatabase
import com.example.data.SaathiRepository
import com.example.data.SensitiveDataGuard
import com.example.data.SpeechLanguageMode
import com.example.data.TaskEntity
import com.example.data.UserPreferencesRepository
import com.example.data.UserProfile
import com.example.device.PhoneControlManager
import com.example.device.ReminderScheduler
import com.example.device.SaathiAccessibilityService
import com.example.voice.SpeechController
import com.example.voice.TtsController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SaathiViewModel"

data class PreviewAppState(
    val title: String,
    val htmlCode: String,
    val isFullScreen: Boolean = false
)

class SaathiViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SaathiDatabase.getInstance(application)
    private val repository = SaathiRepository(application, db.saathiDao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val aiRepo = SaathiAiRepository()
    val phoneControl = PhoneControlManager(application)
    private val reminderScheduler = ReminderScheduler(application)

    private var appInForeground: Boolean = true
    private var lastActivityRef: java.lang.ref.WeakReference<Activity>? = null

    val userProfile: StateFlow<UserProfile> = prefsRepo.userProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val generatedApps: StateFlow<List<GeneratedAppEntity>> = repository.generatedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _orbState = MutableStateFlow(OrbState.IDLE)
    val orbState: StateFlow<OrbState> = _orbState.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingAction?>(null)
    val pendingConfirmation: StateFlow<PendingAction?> = _pendingConfirmation.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _previewApp = MutableStateFlow<PreviewAppState?>(null)
    val previewApp: StateFlow<PreviewAppState?> = _previewApp.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _volumePercent = MutableStateFlow(phoneControl.getCurrentVolumePercent())
    val volumePercent: StateFlow<Int> = _volumePercent.asStateFlow()

    private val _brightnessPercent = MutableStateFlow(70)
    val brightnessPercent: StateFlow<Int> = _brightnessPercent.asStateFlow()

    private val _showAccessibilityGuide = MutableStateFlow(false)
    val showAccessibilityGuide: StateFlow<Boolean> = _showAccessibilityGuide.asStateFlow()

    private val _showOnboardingOverride = MutableStateFlow(false)
    val showOnboardingOverride: StateFlow<Boolean> = _showOnboardingOverride.asStateFlow()

    private val _notesFolderPath = MutableStateFlow(repository.getNotesFolderPath())
    val notesFolderPath: StateFlow<String> = _notesFolderPath.asStateFlow()

    private val _permissionNeededEvent = MutableStateFlow<String?>(null)
    val permissionNeededEvent: StateFlow<String?> = _permissionNeededEvent.asStateFlow()

    val speechController: SpeechController = SpeechController(
        context = application,
        onResult = { spokenText ->
            _orbState.value = OrbState.THINKING
            sendUserPrompt(spokenText, fromVoice = true)
        },
        onError = { errorMsg ->
            _orbState.value = OrbState.IDLE
            showStatus(errorMsg)
            // In hands-free mode, politely pause on permission error; retry gently on no-match
            if (userProfile.value.handsFreeEnabled &&
                appInForeground &&
                !errorMsg.contains("अनुमति") &&
                !errorMsg.contains("इंटरनेट") &&
                !errorMsg.contains("उपलब्ध नहीं")
            ) {
                viewModelScope.launch {
                    delay(1800)
                    if (userProfile.value.handsFreeEnabled && appInForeground && !_isProcessing.value) {
                        startListeningInternal()
                    }
                }
            }
        }
    )

    val ttsController: TtsController = TtsController(
        context = application,
        onSpeechFinished = {
            if (!_isProcessing.value) {
                _orbState.value = OrbState.IDLE
            }
            if (userProfile.value.handsFreeEnabled &&
                appInForeground &&
                _pendingConfirmation.value == null &&
                _previewApp.value == null
            ) {
                viewModelScope.launch {
                    delay(650)
                    if (userProfile.value.handsFreeEnabled &&
                        appInForeground &&
                        !_isProcessing.value &&
                        !ttsController.isSpeaking.value
                    ) {
                        startListeningInternal()
                    }
                }
            }
        }
    )

    init {
        viewModelScope.launch {
            _installedApps.value = phoneControl.getLaunchableApps()
        }
        phoneControl.observeTorchState { enabled ->
            _torchOn.value = enabled
        }
        viewModelScope.launch {
            speechController.isListening.collect { listening ->
                if (listening) _orbState.value = OrbState.LISTENING
                else if (_orbState.value == OrbState.LISTENING && !_isProcessing.value) {
                    _orbState.value = OrbState.IDLE
                }
            }
        }
        viewModelScope.launch {
            ttsController.isSpeaking.collect { speaking ->
                if (speaking) _orbState.value = OrbState.SPEAKING
                else if (_orbState.value == OrbState.SPEAKING && !_isProcessing.value) {
                    _orbState.value = OrbState.IDLE
                }
            }
        }
    }

    fun attachActivity(activity: Activity) {
        lastActivityRef = java.lang.ref.WeakReference(activity)
    }

    fun onForegroundChanged(isForeground: Boolean) {
        appInForeground = isForeground
        if (!isForeground) {
            speechController.stopListening()
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.CONTROLS && _installedApps.value.isEmpty()) {
            _installedApps.value = phoneControl.getLaunchableApps()
        }
    }

    fun refreshInstalledApps() {
        _installedApps.value = phoneControl.getLaunchableApps()
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearPermissionNeededEvent() {
        _permissionNeededEvent.value = null
    }

    private fun showStatus(message: String) {
        _statusBanner.value = message
    }

    fun onOrbTapped(hasMicPermission: Boolean, requestMicPermission: () -> Unit) {
        if (ttsController.isSpeaking.value) {
            ttsController.stop()
            _orbState.value = OrbState.IDLE
            return
        }
        if (speechController.isListening.value) {
            speechController.stopListening()
            _orbState.value = OrbState.IDLE
            return
        }
        if (!hasMicPermission) {
            requestMicPermission()
            return
        }
        startListeningInternal()
    }

    fun startListeningInternal() {
        ttsController.stop()
        speechController.startListening(userProfile.value.preferredLanguage)
    }

    fun setLanguageMode(mode: SpeechLanguageMode) {
        viewModelScope.launch {
            prefsRepo.setLanguage(mode)
            showStatus("भाषा बदली गई: ${mode.hindiLabel}")
        }
    }

    fun setHandsFree(enabled: Boolean, hasMicPermission: Boolean, requestMicPermission: () -> Unit) {
        if (enabled && !hasMicPermission) {
            requestMicPermission()
            return
        }
        viewModelScope.launch {
            prefsRepo.setHandsFreeEnabled(enabled)
            if (enabled) {
                showStatus("हैंड्स-फ़्री मोड चालू — ऐप खुला रहने तक साथी सुनता रहेगा।")
                if (!_isProcessing.value && !ttsController.isSpeaking.value) {
                    startListeningInternal()
                }
            } else {
                speechController.stopListening()
                showStatus("हैंड्स-फ़्री मोड बंद किया गया।")
            }
        }
    }

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTtsEnabled(enabled)
            if (!enabled) ttsController.stop()
        }
    }

    fun updateUserProfile(name: String, language: SpeechLanguageMode, interests: String) {
        viewModelScope.launch {
            prefsRepo.updateProfile(name, language, interests)
            showStatus("आपकी जानकारी फ़ोन में सुरक्षित सेव कर दी गई है।")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
            _showOnboardingOverride.value = false
        }
    }

    fun replayOnboarding() {
        _showOnboardingOverride.value = true
    }

    fun openAccessibilityGuide() {
        _showAccessibilityGuide.value = true
    }

    fun closeAccessibilityGuide() {
        _showAccessibilityGuide.value = false
    }

    fun openAccessibilitySettings() {
        viewModelScope.launch {
            prefsRepo.setAccessibilityExplained(true)
        }
        val res = phoneControl.openSettingsPage("accessibility")
        showStatus(res.messageHindi)
    }

    fun sendUserPrompt(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank() || _isProcessing.value) return

        // Safety check for passwords / OTPs / bank details
        if (SensitiveDataGuard.containsSensitiveInfo(text)) {
            viewModelScope.launch {
                val warn = "सुरक्षा नियम: साथी कभी भी पासवर्ड, OTP, PIN या बैंक विवरण पढ़ता या सेव नहीं करता। कृपया इन्हें गुप्त रखें।"
                repository.addMessage("model", warn, actionBadge = "सुरक्षा चेतावनी (Safety)")
                showStatus(warn)
                if (userProfile.value.ttsEnabled) {
                    ttsController.speak(warn, userProfile.value.preferredLanguage)
                }
            }
            return
        }

        if (!phoneControl.isOnline()) {
            viewModelScope.launch {
                repository.addMessage("user", text)
                val offlineMsg = "इंटरनेट कनेक्शन नहीं है (No Internet)। कृपया Wi-Fi या मोबाइल डेटा चालू करें — फ़ोन कंट्रोल, नोट्स और टू-डू बिना इंटरनेट के भी चलते हैं।"
                repository.addMessage("model", offlineMsg, isError = true)
                _orbState.value = OrbState.ERROR
                if (userProfile.value.ttsEnabled && fromVoice) {
                    ttsController.speak(offlineMsg, userProfile.value.preferredLanguage)
                }
            }
            return
        }

        viewModelScope.launch {
            _isProcessing.value = true
            _orbState.value = OrbState.THINKING
            _streamingText.value = ""
            ttsController.stop()

            val currentHistory = messages.value
            repository.addMessage("user", text)

            try {
                val parsed = aiRepo.sendMessageStream(
                    userMessage = text,
                    history = currentHistory,
                    userProfile = userProfile.value,
                    onPartialDisplayText = { partial ->
                        _streamingText.value = partial
                    }
                )

                _streamingText.value = ""

                var badge: String? = null
                if (parsed.htmlAppCode != null) {
                    val appTitle = parsed.htmlAppTitle ?: "Saathi Mini App"
                    repository.saveGeneratedApp(appTitle, parsed.htmlAppCode)
                    badge = "ऐप तैयार: $appTitle"
                    _previewApp.value = PreviewAppState(title = appTitle, htmlCode = parsed.htmlAppCode)
                }

                val action = parsed.action
                if (action != null) {
                    if (action.requiresConfirmation) {
                        _pendingConfirmation.value = action
                        badge = action.title
                    } else {
                        val resultMessage = executeActionNow(action)
                        badge = resultMessage
                    }
                }

                repository.addMessage(
                    role = "model",
                    text = parsed.displayText,
                    actionBadge = badge,
                    htmlAppTitle = parsed.htmlAppTitle,
                    htmlAppCode = parsed.htmlAppCode
                )

                _isProcessing.value = false
                if (userProfile.value.ttsEnabled) {
                    ttsController.speak(parsed.displayText, userProfile.value.preferredLanguage)
                } else {
                    _orbState.value = OrbState.IDLE
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI call timed out", e)
                _isProcessing.value = false
                _streamingText.value = ""
                _orbState.value = OrbState.ERROR
                val msg = "जवाब आने में ज़्यादा समय लग गया (Timeout)। कृपया दोबारा कोशिश करें।"
                repository.addMessage("model", msg, isError = true)
            } catch (e: CancellationException) {
                _isProcessing.value = false
                _streamingText.value = ""
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _isProcessing.value = false
                _streamingText.value = ""
                _orbState.value = OrbState.ERROR
                val friendly = buildFriendlyAiError(e)
                repository.addMessage("model", friendly, isError = true)
                showStatus(friendly)
            }
        }
    }

    private fun buildFriendlyAiError(e: Exception): String {
        val raw = e.message.orEmpty().lowercase()
        return when {
            "app check" in raw || "403" in raw ->
                "AI सुरक्षा सत्यापन (App Check) में दिक्कत आई। कृपया थोड़ी देर बाद या ऐप दोबारा खोलकर कोशिश करें।"
            "quota" in raw || "429" in raw ->
                "अभी AI सेवा व्यस्त है (Limit reached)। कुछ सेकंड बाद दोबारा पूछें।"
            "network" in raw || "unable to resolve" in raw || "connect" in raw ->
                "इंटरनेट कनेक्शन नहीं मिल रहा। कृपया नेटवर्क जाँचें।"
            else ->
                "अभी जवाब नहीं मिल पाया। कृपया दोबारा कोशिश करें। (${e.localizedMessage ?: "Error"})"
        }
    }

    fun confirmPendingAction() {
        val action = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val resultText = executeActionNow(action)
            showStatus(resultText)
            repository.addMessage("model", resultText, actionBadge = "पूर्ण (Done)")
            if (userProfile.value.ttsEnabled) {
                ttsController.speak(resultText, userProfile.value.preferredLanguage)
            }
        }
    }

    fun cancelPendingAction() {
        val action = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        val msg = "ठीक है, '${action.title}' रद्द कर दिया गया है।"
        showStatus(msg)
        viewModelScope.launch {
            repository.addMessage("model", msg, actionBadge = "रद्द (Cancelled)")
        }
    }

    private suspend fun executeActionNow(action: PendingAction): String {
        return when (action.type) {
            ActionType.OPEN_APP -> phoneControl.openAppByName(action.target).messageHindi
            ActionType.CALL_PHONE -> {
                val res = phoneControl.callPhone(action.target)
                res.needsPermission?.let { _permissionNeededEvent.value = it }
                res.messageHindi
            }
            ActionType.OPEN_DIALER -> phoneControl.openDialer(action.target).messageHindi
            ActionType.SEND_SMS -> {
                val res = phoneControl.sendSms(action.target, action.message)
                res.needsPermission?.let { _permissionNeededEvent.value = it }
                res.messageHindi
            }
            ActionType.SEND_WHATSAPP -> phoneControl.openWhatsApp(action.target, action.message).messageHindi
            ActionType.TORCH_ON -> {
                val res = phoneControl.setTorch(true)
                if (res.success) _torchOn.value = true
                res.messageHindi
            }
            ActionType.TORCH_OFF -> {
                val res = phoneControl.setTorch(false)
                if (res.success) _torchOn.value = false
                res.messageHindi
            }
            ActionType.VOLUME_UP -> {
                val res = phoneControl.adjustVolume("up")
                _volumePercent.value = phoneControl.getCurrentVolumePercent()
                res.messageHindi
            }
            ActionType.VOLUME_DOWN -> {
                val res = phoneControl.adjustVolume("down")
                _volumePercent.value = phoneControl.getCurrentVolumePercent()
                res.messageHindi
            }
            ActionType.VOLUME_MUTE -> {
                val res = phoneControl.adjustVolume("mute")
                _volumePercent.value = phoneControl.getCurrentVolumePercent()
                res.messageHindi
            }
            ActionType.VOLUME_UNMUTE -> {
                val res = phoneControl.adjustVolume("unmute")
                _volumePercent.value = phoneControl.getCurrentVolumePercent()
                res.messageHindi
            }
            ActionType.BRIGHTNESS_SET -> {
                val target = action.numberValue.coerceIn(10, 100)
                _brightnessPercent.value = target
                phoneControl.setBrightness(target, lastActivityRef?.get()).messageHindi
            }
            ActionType.DND_TOGGLE -> phoneControl.toggleDnd().messageHindi
            ActionType.SET_ALARM -> {
                val minute = action.extra.toIntOrNull() ?: 0
                phoneControl.setAlarm(action.numberValue, minute, action.message).messageHindi
            }
            ActionType.SET_TIMER -> phoneControl.setTimer(
                if (action.numberValue > 0) action.numberValue else 60,
                action.message
            ).messageHindi
            ActionType.ADD_CALENDAR -> phoneControl.addCalendarEvent(
                action.title,
                action.message,
                if (action.numberValue > 0) action.numberValue else 60
            ).messageHindi
            ActionType.OPEN_WIFI_SETTINGS -> phoneControl.openSettingsPage("wifi").messageHindi
            ActionType.OPEN_BLUETOOTH_SETTINGS -> phoneControl.openSettingsPage("bluetooth").messageHindi
            ActionType.OPEN_DATA_SETTINGS -> phoneControl.openSettingsPage("data").messageHindi
            ActionType.PLAY_MEDIA -> phoneControl.playMedia(action.target).messageHindi
            ActionType.OPEN_MAPS -> phoneControl.openMaps(action.target).messageHindi
            ActionType.WEB_SEARCH -> phoneControl.webSearch(action.target).messageHindi
            ActionType.CREATE_NOTE -> {
                if (SensitiveDataGuard.containsSensitiveInfo(action.message)) {
                    "सुरक्षा नियम: पासवर्ड या बैंक विवरण नोट में सेव नहीं किए जा सकते।"
                } else {
                    val saved = repository.saveNoteAndFile(action.title, action.message)
                    "नोट '${saved.title}' सेव हो गया (${saved.fileName})।"
                }
            }
            ActionType.EDIT_NOTE -> {
                if (SensitiveDataGuard.containsSensitiveInfo(action.message)) {
                    "सुरक्षा नियम: पासवर्ड या बैंक विवरण नोट में सेव नहीं किए जा सकते।"
                } else {
                    val existing = repository.findNote(action.title)
                    val saved = repository.saveNoteAndFile(
                        title = existing?.title ?: action.title,
                        content = action.message,
                        existingId = existing?.id ?: 0L
                    )
                    "नोट '${saved.title}' अपडेट हो गया।"
                }
            }
            ActionType.READ_NOTE -> {
                val found = repository.findNote(action.title)
                if (found != null) {
                    val content = repository.readNoteFileContent(found.fileName) ?: found.content
                    "नोट '${found.title}': $content"
                } else {
                    "'${action.title}' नाम का कोई नोट नहीं मिला।"
                }
            }
            ActionType.DELETE_NOTE -> {
                val idTarget = action.target.toLongOrNull()
                val found = if (idTarget != null) {
                    notes.value.firstOrNull { it.id == idTarget } ?: repository.findNote(action.title)
                } else {
                    repository.findNote(action.title)
                }
                if (found != null) {
                    repository.deleteNoteAndFile(found)
                    "नोट '${found.title}' और उसकी फ़ाइल हटा दी गई है।"
                } else {
                    "'${action.title}' नाम का कोई नोट नहीं मिला।"
                }
            }
            ActionType.ADD_TODO -> {
                repository.addTask(action.title)
                "टू-डू में '${action.title}' जोड़ दिया गया है।"
            }
            ActionType.ADD_REMINDER -> {
                val mins = if (action.numberValue > 0) action.numberValue else 15
                val triggerAt = System.currentTimeMillis() + (mins * 60_000L)
                val id = repository.addReminder(action.title, triggerAt)
                reminderScheduler.schedule(id, action.title, triggerAt)
                "रिमाइंडर '${action.title}' $mins मिनट बाद के लिए सेट हो गया है।"
            }
            ActionType.A11Y_TAP -> {
                val svc = SaathiAccessibilityService.instance
                    ?: return "स्मार्ट कंट्रोल (Accessibility Service) अभी बंद है। 'नियंत्रण' टैब से इसे चालू करें।"
                if (svc.tapByText(action.target)) "'${action.target}' पर टैप कर दिया।"
                else "स्क्रीन पर '${action.target}' नहीं मिला।"
            }
            ActionType.A11Y_SCROLL -> {
                val svc = SaathiAccessibilityService.instance
                    ?: return "स्मार्ट कंट्रोल (Accessibility Service) अभी बंद है।"
                if (svc.scroll(action.target != "up")) "स्क्रीन स्क्रॉल कर दी।" else "स्क्रॉल नहीं हो सका।"
            }
            ActionType.A11Y_TYPE -> {
                val svc = SaathiAccessibilityService.instance
                    ?: return "स्मार्ट कंट्रोल (Accessibility Service) अभी बंद है।"
                if (svc.typeIntoFocused(action.message)) "टेक्स्ट टाइप कर दिया।" else "टाइप करने के लिए कोई बॉक्स नहीं मिला (पासवर्ड बॉक्स सुरक्षित रूप से ब्लॉक रहते हैं)।"
            }
            ActionType.A11Y_HOME -> {
                val svc = SaathiAccessibilityService.instance
                    ?: return "स्मार्ट कंट्रोल (Accessibility Service) अभी बंद है।"
                if (svc.pressHome()) "होम स्क्रीन पर गए।" else "होम नहीं जा सके।"
            }
            ActionType.A11Y_BACK -> {
                val svc = SaathiAccessibilityService.instance
                    ?: return "स्मार्ट कंट्रोल (Accessibility Service) अभी बंद है।"
                if (svc.pressBack()) "पीछे गए।" else "पीछे नहीं जा सके।"
            }
        }
    }

    // Direct UI controls
    fun toggleTorch() {
        val next = !_torchOn.value
        val res = phoneControl.setTorch(next)
        if (res.success) _torchOn.value = next
        showStatus(res.messageHindi)
    }

    fun adjustVolume(direction: String) {
        val res = phoneControl.adjustVolume(direction)
        _volumePercent.value = phoneControl.getCurrentVolumePercent()
        showStatus(res.messageHindi)
    }

    fun updateVolumeSlider(percent: Int) {
        _volumePercent.value = percent
        phoneControl.setVolumePercent(percent)
    }

    fun updateBrightnessSlider(percent: Int) {
        _brightnessPercent.value = percent
        val res = phoneControl.setBrightness(percent, lastActivityRef?.get())
        if (!res.success) showStatus(res.messageHindi)
    }

    fun toggleDnd() {
        showStatus(phoneControl.toggleDnd().messageHindi)
    }

    fun openSettings(type: String) {
        showStatus(phoneControl.openSettingsPage(type).messageHindi)
    }

    fun launchApp(app: InstalledAppInfo) {
        showStatus(phoneControl.launchPackage(app.packageName, app.label).messageHindi)
    }

    fun quickAlarm(hour: Int, minute: Int, label: String) {
        showStatus(phoneControl.setAlarm(hour, minute, label).messageHindi)
    }

    fun quickTimer(seconds: Int, label: String) {
        showStatus(phoneControl.setTimer(seconds, label).messageHindi)
    }

    fun quickSearch(query: String) {
        showStatus(phoneControl.webSearch(query).messageHindi)
    }

    fun quickMaps(dest: String) {
        showStatus(phoneControl.openMaps(dest).messageHindi)
    }

    fun quickMedia(query: String) {
        showStatus(phoneControl.playMedia(query).messageHindi)
    }

    // Notes, Tasks, Reminders, Apps CRUD
    fun saveNote(title: String, content: String, existingId: Long = 0L) {
        if (SensitiveDataGuard.containsSensitiveInfo(content) || SensitiveDataGuard.containsSensitiveInfo(title)) {
            showStatus("सुरक्षा नियम: पासवर्ड या बैंक विवरण नोट में सेव नहीं किए जा सकते।")
            return
        }
        viewModelScope.launch {
            val saved = repository.saveNoteAndFile(title, content, existingId)
            showStatus("नोट सेव हुआ: ${saved.fileName}")
        }
    }

    fun requestDeleteNote(note: NoteEntity) {
        _pendingConfirmation.value = PendingAction(
            type = ActionType.DELETE_NOTE,
            title = note.title,
            description = "'${note.title}' नोट और उसकी फ़ाइल (${note.fileName}) हमेशा के लिए हट जाएगी। क्या पक्का हटाएँ?",
            requiresConfirmation = true,
            target = note.id.toString()
        )
    }

    fun confirmDeleteNoteById(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNoteAndFile(note)
            showStatus("नोट हटा दिया गया।")
        }
    }

    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title)
            showStatus("टू-डू जोड़ा गया।")
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTask(task) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun addReminder(title: String, triggerAtMillis: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.addReminder(title, triggerAtMillis)
            reminderScheduler.schedule(id, title, triggerAtMillis)
            showStatus("रिमाइंडर समय के साथ सेट हो गया!")
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.toggleReminder(reminder)
            if (!reminder.isCompleted) reminderScheduler.cancel(reminder.id)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderScheduler.cancel(reminder.id)
            repository.deleteReminder(reminder.id)
        }
    }

    fun openAppPreview(title: String, htmlCode: String, fullScreen: Boolean = false) {
        _previewApp.value = PreviewAppState(title = title, htmlCode = htmlCode, isFullScreen = fullScreen)
    }

    fun togglePreviewFullScreen() {
        _previewApp.value = _previewApp.value?.let { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun closeAppPreview() {
        _previewApp.value = null
    }

    fun deleteGeneratedApp(id: Long) {
        viewModelScope.launch { repository.deleteGeneratedApp(id) }
    }

    fun speakMessage(text: String) {
        if (ttsController.isSpeaking.value) {
            ttsController.stop()
        } else {
            ttsController.speak(text, userProfile.value.preferredLanguage)
        }
    }

    fun requestConfirmedAction(action: PendingAction) {
        if (SensitiveDataGuard.containsSensitiveInfo(action.message)) {
            showStatus("सुरक्षा नियम: पासवर्ड, OTP या बैंक विवरण मैसेज में नहीं भेजे जा सकते।")
            return
        }
        _pendingConfirmation.value = action
    }

    fun clearHistoryConfirmed() {
        viewModelScope.launch {
            repository.clearChatHistory()
            showStatus("चैट इतिहास साफ़ कर दिया गया है (History Cleared)।")
        }
    }

    override fun onCleared() {
        phoneControl.releaseCallbacks()
        speechController.release()
        ttsController.release()
        super.onCleared()
    }
}
