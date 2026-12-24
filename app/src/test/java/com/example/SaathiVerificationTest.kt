package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SaathiAiRepository
import com.example.data.ActionType
import com.example.data.ChatMessageEntity
import com.example.data.OrbState
import com.example.data.PendingAction
import com.example.data.SaathiDatabase
import com.example.data.SaathiRepository
import com.example.data.SensitiveDataGuard
import com.example.data.SpeechLanguageMode
import com.example.data.UserProfile
import com.example.ui.components.AccessibilityGuideScreen
import com.example.ui.components.OnboardingGuide
import com.example.ui.components.SafetyConfirmationDialog
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.HomeVoiceScreen
import com.example.ui.screens.MemoryTasksScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.SaathiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
// Test specifically on a compact small phone screen (360x640dp)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class SaathiVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SaathiDatabase
    private lateinit var repo: SaathiRepository
    private val aiRepo = SaathiAiRepository()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SaathiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SaathiRepository(context, db.saathiDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `sensitive data guard blocks credentials and allows phone numbers`() {
        assertTrue(SensitiveDataGuard.containsSensitiveInfo("My password is secret"))
        assertTrue(SensitiveDataGuard.containsSensitiveInfo("OTP 482910 mat batana"))
        assertTrue(SensitiveDataGuard.containsSensitiveInfo("मेरा पासवर्ड लिख लो"))
        assertTrue(SensitiveDataGuard.containsSensitiveInfo("મારો પાસવર્ડ સાચવો"))
        assertTrue(SensitiveDataGuard.containsSensitiveInfo("4111 2222 3333 4444"))
        assertFalse(SensitiveDataGuard.containsSensitiveInfo("Call +919876543210"))
        assertFalse(SensitiveDataGuard.containsSensitiveInfo("WhatsApp 919876543210 hello"))
        assertFalse(SensitiveDataGuard.containsSensitiveInfo("आज का मौसम कैसा है?"))
    }

    @Test
    fun `ai parser handles Hindi Gujarati English actions and HTML app builder`() {
        val actionRaw = """
            जरूर, मैं टॉर्च चालू कर रहा हूँ।
            <<<SAATHI_ACTION>>>{"type":"TORCH_ON"}<<<END_ACTION>>>
        """.trimIndent()
        val parsedTorch = aiRepo.parseResponse(actionRaw)
        assertEquals(ActionType.TORCH_ON, parsedTorch.action?.type)
        assertFalse(parsedTorch.action!!.requiresConfirmation)
        assertFalse(parsedTorch.displayText.contains("SAATHI_ACTION"))

        val waRaw = """
            WhatsApp मैसेज भेजने से पहले पुष्टि करें।
            <<<SAATHI_ACTION>>>{"type":"SEND_WHATSAPP","target":"Raj","message":"Namaste!"}<<<END_ACTION>>>
        """.trimIndent()
        val parsedWa = aiRepo.parseResponse(waRaw)
        assertEquals(ActionType.SEND_WHATSAPP, parsedWa.action?.type)
        assertTrue(parsedWa.action!!.requiresConfirmation)

        val alarmFallback = aiRepo.parseResponse(
            """अलार्म लगा रहा हूँ<<<SAATHI_ACTION>>>{"type":"SET_ALARM","target":"7","extra":"30","message":"Gym"}<<<END_ACTION>>>"""
        )
        assertEquals(7, alarmFallback.action?.numberValue)

        val appRaw = """
            તમારી કેલ્ક્યુલેટર એપ તૈયાર છે!
            <<<SAATHI_APP title="Mini Calc">>>
            ```html
            <!DOCTYPE html><html><body><h1>Calc</h1></body></html>
            ```
            <<<END_APP>>>
        """.trimIndent()
        val parsedApp = aiRepo.parseResponse(appRaw)
        assertEquals("Mini Calc", parsedApp.htmlAppTitle)
        assertTrue(parsedApp.htmlAppCode!!.startsWith("<!DOCTYPE html>"))
        assertFalse(parsedApp.displayText.contains("<html>"))

        val truncatedApp = aiRepo.parseResponse("Here is your app <<<SAATHI_APP title=\"Broken\">>><html><body>")
        assertNull(truncatedApp.htmlAppCode)
        assertTrue(truncatedApp.displayText.contains("अधूरा"))

        val badJson = aiRepo.parseResponse("Test <<<SAATHI_ACTION>>>{not-json}<<<END_ACTION>>>")
        assertNull(badJson.action)
    }

    @Test
    fun `repository persists notes files tasks reminders apps and chat history`() = runTest {
        val saved = repo.saveNoteAndFile("शॉपिंग", "दूध और ब्रेड")
        val noteFile = File(repo.getNotesFolderPath(), saved.fileName)
        assertTrue("Note file should exist on disk", noteFile.exists())
        assertEquals("दूध और ब्रेड", repo.readNoteFileContent(saved.fileName))

        repo.saveNoteAndFile("शॉपिंग", "दूध, ब्रेड और फल", saved.id)
        assertEquals("दूध, ब्रेड और फल", repo.readNoteFileContent(saved.fileName))

        repo.deleteNoteAndFile(saved)
        assertFalse("Note file should be deleted", noteFile.exists())
        assertTrue(repo.notes.first().isEmpty())

        val taskId = repo.addTask("किताब पढ़ना")
        val taskList = repo.tasks.first()
        assertEquals(1, taskList.size)
        repo.toggleTask(taskList.first())
        assertTrue(repo.tasks.first().first().isDone)
        repo.deleteTask(taskId)
        assertTrue(repo.tasks.first().isEmpty())

        val remId = repo.addReminder("पानी पीना", System.currentTimeMillis() + 60_000L)
        assertEquals(1, repo.reminders.first().size)
        repo.deleteReminder(remId)
        assertTrue(repo.reminders.first().isEmpty())

        val appId = repo.saveGeneratedApp("Quiz", "<html></html>")
        assertEquals(1, repo.generatedApps.first().size)
        repo.deleteGeneratedApp(appId)
        assertTrue(repo.generatedApps.first().isEmpty())

        repo.addMessage("user", "नमस्ते")
        repo.addMessage("model", "नमस्ते दोस्त!")
        assertEquals(2, repo.messages.first().size)
        repo.clearChatHistory()
        assertTrue(repo.messages.first().isEmpty())
    }

    @Test
    fun `onboarding guide navigates and finishes on small phone`() {
        var finished = false
        var savedName = ""
        composeRule.setContent {
            SaathiTheme {
                OnboardingGuide(
                    initialName = "",
                    initialLanguage = SpeechLanguageMode.AUTO,
                    grantedPermissions = emptySet(),
                    accessibilityEnabled = false,
                    onRequestPermission = {},
                    onOpenAccessibility = {},
                    onSaveProfile = { n, _ -> savedName = n },
                    onFinish = { finished = true }
                )
            }
        }
        composeRule.onNodeWithTag("onboarding_name_input").performScrollTo().performTextInput("Rahul")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_start_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Rahul", savedName)

        repeat(6) {
            if (!finished) {
                composeRule.onNodeWithTag("onboarding_next_button").performScrollTo().performClick()
                composeRule.waitForIdle()
            }
        }
        assertTrue("Onboarding should finish after final step", finished)
    }

    @Test
    fun `home voice screen switches languages and opens app preview`() {
        var selectedLang = SpeechLanguageMode.AUTO
        var previewOpened = false
        val msgs = listOf(
            ChatMessageEntity(id = 1, role = "user", text = "एक गेम बनाओ"),
            ChatMessageEntity(
                id = 2,
                role = "model",
                text = "गेम तैयार है!",
                htmlAppTitle = "Tic Tac Toe",
                htmlAppCode = "<html><body>OK</body></html>"
            )
        )
        composeRule.setContent {
            SaathiTheme {
                HomeVoiceScreen(
                    userProfile = UserProfile(name = "Aarav"),
                    messages = msgs,
                    orbState = OrbState.IDLE,
                    rmsLevel = 0f,
                    partialSpeechText = "",
                    streamingText = "",
                    isProcessing = false,
                    onOrbClick = {},
                    onLanguageSelected = { selectedLang = it },
                    onToggleHandsFree = {},
                    onToggleTts = {},
                    onSendPrompt = {},
                    onSpeakMessage = {},
                    onOpenAppPreview = { _, _ -> previewOpened = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lang_chip_gujarati").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(SpeechLanguageMode.GUJARATI, selectedLang)

        composeRule.onNodeWithTag("open_generated_app_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Preview button should invoke callback", previewOpened)
    }

    @Test
    fun `safety confirmation dialog confirms cleanly`() {
        var confirmed = false
        composeRule.setContent {
            SaathiTheme {
                SafetyConfirmationDialog(
                    action = PendingAction(
                        type = ActionType.SEND_SMS,
                        title = "SMS पुष्टि",
                        description = "To: Raj\nMsg: Hello",
                        requiresConfirmation = true
                    ),
                    onConfirm = { confirmed = true },
                    onCancel = {}
                )
            }
        }
        composeRule.onNodeWithTag("confirm_action_yes_button").performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)
    }

    @Test
    fun `memory tabs switch smoothly on small phone`() {
        composeRule.setContent {
            SaathiTheme {
                MemoryTasksScreen(
                    notes = emptyList(),
                    tasks = emptyList(),
                    reminders = emptyList(),
                    generatedApps = emptyList(),
                    notesFolderPath = "/data/saathi_notes",
                    onSaveNote = { _, _, _ -> },
                    onRequestDeleteNote = {},
                    onAddTask = {},
                    onToggleTask = {},
                    onDeleteTask = {},
                    onAddReminder = { _, _ -> },
                    onToggleReminder = {},
                    onDeleteReminder = {},
                    onOpenAppPreview = { _, _ -> },
                    onDeleteGeneratedApp = {}
                )
            }
        }
        (0..3).forEach { idx ->
            composeRule.onNodeWithTag("memory_tab_$idx").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("memory_tab_0").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `controls screen shows torch and wifi settings immediately`() {
        composeRule.setContent {
            SaathiTheme {
                ControlsScreen(
                    torchOn = false,
                    volumePercent = 50,
                    brightnessPercent = 70,
                    accessibilityEnabled = false,
                    installedApps = emptyList(),
                    onToggleTorch = {},
                    onVolumeAdjust = {},
                    onVolumeSlider = {},
                    onBrightnessSlider = {},
                    onToggleDnd = {},
                    onOpenSettings = {},
                    onQuickAlarm = { _, _, _ -> },
                    onQuickTimer = { _, _ -> },
                    onQuickSearch = {},
                    onQuickMaps = {},
                    onQuickMedia = {},
                    onRequestConfirmedAction = {},
                    onLaunchApp = {},
                    onOpenAccessibilityGuide = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("control_torch_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_wifi_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_bt_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_data_button").assertIsDisplayed()
    }

    @Test
    fun `profile screen saves details and shows clear history confirmation`() {
        var cleared = false
        composeRule.setContent {
            SaathiTheme {
                ProfileScreen(
                    userProfile = UserProfile(name = "Priya"),
                    grantedPermissions = emptySet(),
                    accessibilityEnabled = false,
                    onSaveProfile = { _, _, _ -> },
                    onToggleHandsFree = {},
                    onToggleTts = {},
                    onRequestPermission = {},
                    onOpenAccessibilityGuide = {},
                    onClearHistory = { cleared = true },
                    onReplayGuide = {}
                )
            }
        }
        composeRule.onNodeWithTag("clear_history_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_clear_history_yes").performClick()
        composeRule.waitForIdle()
        assertTrue(cleared)
    }

    @Test
    fun `accessibility explanation screen renders and handles back`() {
        var backPressed = false
        composeRule.setContent {
            SaathiTheme {
                AccessibilityGuideScreen(
                    isEnabled = false,
                    onOpenSettings = {},
                    onBack = { backPressed = true }
                )
            }
        }
        composeRule.onNodeWithText("स्मार्ट कंट्रोल").assertIsDisplayed()
        composeRule.onNodeWithTag("a11y_open_settings_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("a11y_back_button").performClick()
        composeRule.waitForIdle()
        assertTrue(backPressed)
    }
}
