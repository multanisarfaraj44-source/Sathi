package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessAlarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActionType
import com.example.data.InstalledAppInfo
import com.example.data.PendingAction
import com.example.ui.components.HudHairlineDivider
import com.example.ui.components.HudPanel
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.HudStatusDot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy

@Composable
fun ControlsScreen(
    torchOn: Boolean,
    volumePercent: Int,
    brightnessPercent: Int,
    accessibilityEnabled: Boolean,
    installedApps: List<InstalledAppInfo>,
    onToggleTorch: () -> Unit,
    onVolumeAdjust: (String) -> Unit,
    onVolumeSlider: (Int) -> Unit,
    onBrightnessSlider: (Int) -> Unit,
    onToggleDnd: () -> Unit,
    onOpenSettings: (String) -> Unit,
    onQuickAlarm: (Int, Int, String) -> Unit,
    onQuickTimer: (Int, String) -> Unit,
    onQuickSearch: (String) -> Unit,
    onQuickMaps: (String) -> Unit,
    onQuickMedia: (String) -> Unit,
    onRequestConfirmedAction: (PendingAction) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenAccessibilityGuide: () -> Unit
) {
    var appQuery by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var commTarget by remember { mutableStateOf("") }
    var commMessage by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps.take(18)
        else installedApps.filter { it.label.contains(appQuery, ignoreCase = true) }.take(24)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(horizontal = 14.dp)
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            Text("फ़ोन नियंत्रण", style = MaterialTheme.typography.headlineLarge, color = ArcCyan)
            Text(
                "SYS // DEVICE COMMAND DECK",
                fontFamily = CodeMonoFont,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            HudHairlineDivider()
        }

        // Torch + DND
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HudControlTile(
                    icon = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    title = if (torchOn) "टॉर्च चालू" else "टॉर्च बंद",
                    techLabel = if (torchOn) "TORCH // ON" else "TORCH // OFF",
                    active = torchOn,
                    onClick = onToggleTorch,
                    testTag = "control_torch_button",
                    modifier = Modifier.weight(1f)
                )
                HudControlTile(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "डू नॉट डिस्टर्ब",
                    techLabel = "DND // TOGGLE",
                    active = false,
                    onClick = onToggleDnd,
                    testTag = "control_dnd_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Honest Android Network Settings (placed near top for instant 1-tap reach)
        item {
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    HudSectionHeader(title = "नेटवर्क सेटिंग्स", techCode = "1-TAP")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Android सीधे Wi-Fi, Bluetooth या मोबाइल डेटा बदलने नहीं देता, इसलिए ये बटन सीधे सेटिंग्स पेज खोलते हैं।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenSettings("wifi") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_wifi_button")
                        ) {
                            Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Wi-Fi", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenSettings("bluetooth") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_bt_button")
                        ) {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = "Bluetooth", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("BT", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenSettings("data") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_data_button")
                        ) {
                            Icon(Icons.Rounded.SignalCellularAlt, contentDescription = "Mobile Data", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("डेटा", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Volume Control
        item {
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    HudSectionHeader(title = "आवाज़ (Volume)", techCode = "$volumePercent%")
                    Slider(
                        value = volumePercent.toFloat(),
                        onValueChange = { onVolumeSlider(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = ArcCyan, activeTrackColor = ArcCyan)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onVolumeAdjust("down") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = "Volume down", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("कम", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onVolumeAdjust("mute") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = "Mute", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("म्यूट", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onVolumeAdjust("up") },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume up", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("तेज़", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Brightness Control
        item {
            HudPanel(accentColor = AmberGold, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    HudSectionHeader(title = "ब्राइटनेस (Brightness)", techCode = "$brightnessPercent%")
                    Slider(
                        value = brightnessPercent.toFloat(),
                        onValueChange = { onBrightnessSlider(it.toInt()) },
                        valueRange = 10f..100f,
                        colors = SliderDefaults.colors(thumbColor = AmberGold, activeTrackColor = AmberGold)
                    )
                }
            }
        }

        // Quick Call / SMS / WhatsApp with Safety Confirmation Gate
        item {
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudSectionHeader(title = "कॉल व मैसेज", techCode = "SAFE-GATE")
                    OutlinedTextField(
                        value = commTarget,
                        onValueChange = { commTarget = it },
                        label = { Text("नाम या फ़ोन नंबर") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().testTag("comm_target_input")
                    )
                    OutlinedTextField(
                        value = commMessage,
                        onValueChange = { commMessage = it },
                        label = { Text("मैसेज (SMS / WhatsApp के लिए)") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().testTag("comm_message_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onRequestConfirmedAction(
                                    PendingAction(
                                        type = ActionType.CALL_PHONE,
                                        title = "कॉल की पुष्टि",
                                        description = "नंबर/नाम: ${commTarget.ifBlank { "डायलर खुलेगा" }} को कॉल लगाना चाहते हैं?",
                                        requiresConfirmation = true,
                                        target = commTarget
                                    )
                                )
                            },
                            enabled = commTarget.isNotBlank(),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("quick_call_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("कॉल", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onRequestConfirmedAction(
                                    PendingAction(
                                        type = ActionType.SEND_SMS,
                                        title = "SMS भेजने की पुष्टि",
                                        description = "प्राप्तकर्ता: $commTarget\nमैसेज: $commMessage",
                                        requiresConfirmation = true,
                                        target = commTarget,
                                        message = commMessage
                                    )
                                )
                            },
                            enabled = commTarget.isNotBlank() && commMessage.isNotBlank(),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("quick_sms_button")
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SMS", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                onRequestConfirmedAction(
                                    PendingAction(
                                        type = ActionType.SEND_WHATSAPP,
                                        title = "WhatsApp पुष्टि",
                                        description = "प्राप्तकर्ता: ${commTarget.ifBlank { "WhatsApp में चुनें" }}\nमैसेज: $commMessage",
                                        requiresConfirmation = true,
                                        target = commTarget,
                                        message = commMessage
                                    )
                                )
                            },
                            enabled = commMessage.isNotBlank(),
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("quick_wa_button")
                        ) {
                            Text("WA", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Alarm & Timer
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HudControlTile(
                    icon = Icons.Rounded.AccessAlarm,
                    title = "अलार्म सेट करें",
                    techLabel = "07:00 AM",
                    active = false,
                    onClick = { onQuickAlarm(7, 0, "Saathi Morning Alarm") },
                    testTag = "control_alarm_button",
                    modifier = Modifier.weight(1f)
                )
                HudControlTile(
                    icon = Icons.Rounded.Timer,
                    title = "टाइमर सेट करें",
                    techLabel = "05:00 MIN",
                    active = false,
                    onClick = { onQuickTimer(300, "Saathi 5 Min Timer") },
                    testTag = "control_timer_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search, Maps & Media
        item {
            HudPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    HudSectionHeader(title = "खोज, मैप्स व संगीत", techCode = "WEB // GEO")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("गाना, जगह या सवाल लिखें…") },
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onQuickSearch(searchQuery.ifBlank { "weather today" }) },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("खोज", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onQuickMaps(searchQuery.ifBlank { "nearest hospital" }) },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("मैप्स", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onQuickMedia(searchQuery.ifBlank { "hindi songs" }) },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("गाना", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Accessibility Service Card
        item {
            HudPanel(
                accentColor = if (accessibilityEnabled) SuccessMint else AmberGold,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_a11y_guide_card")
                    .clickable(onClick = onOpenAccessibilityGuide)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (accessibilityEnabled) SuccessMint else AmberGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("स्मार्ट कंट्रोल (Accessibility)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (accessibilityEnabled) "चालू है • बंद करने के लिए टैप करें" else "वैकल्पिक: टैप/स्क्रॉल/टाइप करने के लिए",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HudStatusDot(
                        label = if (accessibilityEnabled) "ON" else "OFF",
                        color = if (accessibilityEnabled) SuccessMint else AmberGold
                    )
                }
            }
        }

        // Installed Apps Launcher
        item {
            HudSectionHeader(title = "इंस्टॉल ऐप्स खोलें", techCode = "${installedApps.size} APPS")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = appQuery,
                onValueChange = { appQuery = it },
                placeholder = { Text("ऐप का नाम खोजें…") },
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth().testTag("app_search_input")
            )
        }

        items(filteredApps, key = { it.packageName }) { app ->
            HudPanel(
                containerColor = CardNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLaunchApp(app) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            app.packageName,
                            fontFamily = CodeMonoFont,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Launch ${app.label}", tint = ArcCyan)
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun HudControlTile(
    icon: ImageVector,
    title: String,
    techLabel: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    HudPanel(
        containerColor = if (active) HoloBlueDim else CardNavy,
        accentColor = if (active) SuccessMint else ArcCyan,
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) SuccessMint else ArcCyan,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = techLabel,
                fontFamily = CodeMonoFont,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) SuccessMint else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
