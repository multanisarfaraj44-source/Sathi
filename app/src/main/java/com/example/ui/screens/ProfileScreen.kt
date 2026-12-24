package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SpeechLanguageMode
import com.example.data.UserProfile
import com.example.ui.components.HudHairlineDivider
import com.example.ui.components.HudPanel
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusDot
import com.example.ui.components.hudBrackets
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    grantedPermissions: Set<String>,
    accessibilityEnabled: Boolean,
    onSaveProfile: (String, SpeechLanguageMode, String) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onRequestPermission: (String) -> Unit,
    onOpenAccessibilityGuide: () -> Unit,
    onClearHistory: () -> Unit,
    onReplayGuide: () -> Unit
) {
    var name by remember(userProfile.name) { mutableStateOf(userProfile.name) }
    var interests by remember(userProfile.interests) { mutableStateOf(userProfile.interests) }
    var language by remember(userProfile.preferredLanguage) { mutableStateOf(userProfile.preferredLanguage) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text("प्रोफ़ाइल व सेटिंग्स", style = MaterialTheme.typography.headlineLarge, color = ArcCyan)
        Text(
            "SYS // USER DOSSIER & SECURITY",
            fontFamily = CodeMonoFont,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HudHairlineDivider()

        // My Details Panel
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HudSectionHeader(title = "मेरे बारे में (My Details)", techCode = "LOCAL")
                Text(
                    text = "साथी इन्हें याद रखकर बेहतर जवाब देगा। यह केवल फ़ोन में सेव रहता है।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("आपका नाम (Name)") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                OutlinedTextField(
                    value = interests,
                    onValueChange = { interests = it },
                    label = { Text("पसंद व काम (Interests)") },
                    placeholder = { Text("जैसे: क्रिकेट, पढ़ाई, बिज़नेस…") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().testTag("profile_interests_input")
                )
                Text("भाषा (LANGUAGE)", fontFamily = CodeMonoFont, style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechLanguageMode.entries.forEach { mode ->
                        val selected = language == mode
                        Box(
                            modifier = Modifier
                                .background(if (selected) HoloBlueDim else VoidNavy)
                                .hudBrackets(
                                    borderColor = if (selected) ArcCyan else BorderCyan,
                                    accentColor = if (selected) ArcCyan else BorderCyan,
                                    bracketLength = 5.dp
                                )
                                .clickable { language = mode }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = mode.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Button(
                    onClick = { onSaveProfile(name, language, interests) },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("जानकारी सेव करें (SAVE)")
                }
            }
        }

        // Voice Preferences
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HudSectionHeader(title = "आवाज़ सेटिंग्स", techCode = "AUDIO")
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("हैंड्स-फ़्री मोड", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "ऐप खुला रहने पर अपने आप सुनेगा।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = userProfile.handsFreeEnabled,
                        onCheckedChange = onToggleHandsFree,
                        colors = SwitchDefaults.colors(checkedTrackColor = ArcCyan)
                    )
                }
                HudHairlineDivider(color = BorderCyan.copy(alpha = 0.4f))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("बोलकर जवाब (TTS)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "जवाबों को आवाज़ में पढ़कर सुनाएँ।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = userProfile.ttsEnabled,
                        onCheckedChange = onToggleTts,
                        colors = SwitchDefaults.colors(checkedTrackColor = ArcCyan)
                    )
                }
            }
        }

        // Permissions Center
        HudPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HudSectionHeader(title = "अनुमतियाँ (Permissions)", techCode = "ACCESS")
                PermissionRow(
                    title = "माइक्रोफ़ोन (Mic)",
                    desc = "बोलकर बात करने के लिए",
                    granted = Manifest.permission.RECORD_AUDIO in grantedPermissions,
                    onRequest = { onRequestPermission(Manifest.permission.RECORD_AUDIO) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionRow(
                        title = "सूचनाएँ (Notifications)",
                        desc = "समय पर रिमाइंडर अलर्ट के लिए",
                        granted = Manifest.permission.POST_NOTIFICATIONS in grantedPermissions,
                        onRequest = { onRequestPermission(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }
                PermissionRow(
                    title = "फ़ोन कॉल (Call)",
                    desc = "पुष्टि के बाद कॉल लगाने के लिए",
                    granted = Manifest.permission.CALL_PHONE in grantedPermissions,
                    onRequest = { onRequestPermission(Manifest.permission.CALL_PHONE) }
                )
                PermissionRow(
                    title = "कॉन्टैक्ट्स (Contacts)",
                    desc = "नाम से नंबर खोजने के लिए",
                    granted = Manifest.permission.READ_CONTACTS in grantedPermissions,
                    onRequest = { onRequestPermission(Manifest.permission.READ_CONTACTS) }
                )
                PermissionRow(
                    title = "SMS संदेश",
                    desc = "पुष्टि के बाद SMS भेजने के लिए",
                    granted = Manifest.permission.SEND_SMS in grantedPermissions,
                    onRequest = { onRequestPermission(Manifest.permission.SEND_SMS) }
                )
                PermissionRow(
                    title = "स्मार्ट कंट्रोल (Accessibility)",
                    desc = "अन्य ऐप्स में टैप/स्क्रॉल/टाइप (वैकल्पिक)",
                    granted = accessibilityEnabled,
                    onRequest = onOpenAccessibilityGuide
                )
            }
        }

        // Privacy Guarantee
        HudPanel(accentColor = SuccessMint, borderColor = SuccessMint.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = SuccessMint)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "गोपनीयता: आपके नोट्स, चैट, टू-डू और विवरण केवल आपके फ़ोन में रहते हैं। केवल सवाल Gemini को भेजे जाते हैं। पासवर्ड कभी सेव या पढ़े नहीं जाते।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(
            onClick = onReplayGuide,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("replay_guide_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("पहली बार की गाइड फिर से देखें")
        }

        Button(
            onClick = { showClearDialog = true },
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = VoidNavy),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("clear_history_button")
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("चैट इतिहास साफ़ करें (CLEAR)")
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = CardNavy,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.hudBrackets(borderColor = DangerCoral.copy(alpha = 0.5f), accentColor = DangerCoral),
            title = { Text("चैट इतिहास साफ़ करें?", color = DangerCoral) },
            text = { Text("क्या आप वाकई सारी पुरानी बातचीत हमेशा के लिए मिटाना चाहते हैं? (आपके नोट्स और टू-डू सुरक्षित रहेंगे।)") },
            confirmButton = {
                Button(
                    onClick = { showClearDialog = false; onClearHistory() },
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = VoidNavy),
                    modifier = Modifier.testTag("confirm_clear_history_yes")
                ) { Text("हाँ, साफ़ करें") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDialog = false }, shape = RoundedCornerShape(4.dp)) {
                    Text("नहीं")
                }
            }
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    desc: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            HudStatusDot(label = "OK", color = SuccessMint)
        } else {
            OutlinedButton(onClick = onRequest, shape = RoundedCornerShape(4.dp)) {
                Text("दें")
            }
        }
    }
}
