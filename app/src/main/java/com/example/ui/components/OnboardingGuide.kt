package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrbState
import com.example.data.SpeechLanguageMode
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy

private data class PermissionStep(
    val code: String,
    val title: String,
    val subtitle: String,
    val reason: String,
    val icon: ImageVector,
    val permissionKey: String? = null,
    val isAccessibility: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingGuide(
    initialName: String,
    initialLanguage: SpeechLanguageMode,
    grantedPermissions: Set<String>,
    accessibilityEnabled: Boolean,
    onRequestPermission: (String) -> Unit,
    onOpenAccessibility: () -> Unit,
    onSaveProfile: (String, SpeechLanguageMode) -> Unit,
    onFinish: () -> Unit
) {
    val permissionSteps = remember {
        buildList {
            add(
                PermissionStep(
                    code = "MOD // 01 MIC",
                    title = "माइक्रोफ़ोन (Microphone)",
                    subtitle = "आपकी आवाज़ सुनने के लिए",
                    reason = "ताकि आप साथी से हिंदी, ગુજરાતી या English में बोलकर सीधे बात कर सकें।",
                    icon = Icons.Rounded.Mic,
                    permissionKey = Manifest.permission.RECORD_AUDIO
                )
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(
                    PermissionStep(
                        code = "MOD // 02 ALERTS",
                        title = "सूचनाएँ (Notifications)",
                        subtitle = "समय पर रिमाइंडर के लिए",
                        reason = "ताकि आपके रिमाइंडर सही समय पर स्क्रीन पर दिखाई दें।",
                        icon = Icons.Rounded.NotificationsActive,
                        permissionKey = Manifest.permission.POST_NOTIFICATIONS
                    )
                )
            }
            add(
                PermissionStep(
                    code = "MOD // 03 VOICE CALL",
                    title = "फ़ोन कॉल (Phone Calls)",
                    subtitle = "वैकल्पिक (Optional)",
                    reason = "साथी हर कॉल से पहले आपसे 'हाँ' पूछेगा। आप चाहें तो इसे अभी छोड़ सकते हैं।",
                    icon = Icons.Rounded.Call,
                    permissionKey = Manifest.permission.CALL_PHONE
                )
            )
            add(
                PermissionStep(
                    code = "MOD // 04 SMS",
                    title = "SMS संदेश (Messages)",
                    subtitle = "वैकल्पिक (Optional)",
                    reason = "मैसेज भेजने से पहले हमेशा पूरा संदेश दिखाकर आपकी पुष्टि ली जाएगी।",
                    icon = Icons.Rounded.Sms,
                    permissionKey = Manifest.permission.SEND_SMS
                )
            )
            add(
                PermissionStep(
                    code = "MOD // 05 A11Y",
                    title = "स्मार्ट कंट्रोल (Accessibility)",
                    subtitle = "वैकल्पिक (Optional)",
                    reason = "दूसरे ऐप्स में टैप/स्क्रॉल/टाइप करने के लिए। पासवर्ड और बैंक विवरण हमेशा ब्लॉक रहते हैं।",
                    icon = Icons.Rounded.TouchApp,
                    isAccessibility = true
                )
            )
        }
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName) }
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    val totalSteps = 1 + permissionSteps.size

    BackHandler(enabled = stepIndex > 0) { stepIndex -= 1 }

    Box(modifier = Modifier.fillMaxSize().background(VoidNavy)) {
        Image(
            painter = painterResource(id = R.drawable.img_hud_backdrop_1798068348681),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.30f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(VoidNavy.copy(alpha = 0.72f), VoidNavy.copy(alpha = 0.88f), VoidNavy)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "SAATHI // INITIALIZATION",
                    fontFamily = CodeMonoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcCyan
                )
                Text(
                    text = "0${stepIndex + 1} / 0$totalSteps",
                    fontFamily = CodeMonoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (stepIndex + 1f) / totalSteps },
                color = ArcCyan,
                trackColor = CardNavy,
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
            Spacer(Modifier.height(18.dp))

            AnimatedContent(targetState = stepIndex, label = "hud_onboarding") { current ->
                if (current == 0) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcReactorOrb(
                            orbState = OrbState.IDLE,
                            rmsLevel = 0f,
                            onClick = {},
                            orbSize = 128.dp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "नमस्ते! मैं हूँ साथी",
                            style = MaterialTheme.typography.displayLarge,
                            color = ArcCyan,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "हिंदी, ગુજરાતી और English में बात करें, सीखें, HTML ऐप बनाएँ और फ़ोन के काम करें।",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))

                        HudPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("आपका नाम (Name — optional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(4.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ArcCyan,
                                        unfocusedBorderColor = BorderCyan,
                                        focusedContainerColor = VoidNavy,
                                        unfocusedContainerColor = VoidNavy
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                                )
                                Text(
                                    text = "भाषा चुनें (LANGUAGE)",
                                    fontFamily = CodeMonoFont,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcCyan
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SpeechLanguageMode.entries.forEach { mode ->
                                        val selected = selectedLang == mode
                                        Box(
                                            modifier = Modifier
                                                .background(if (selected) HoloBlueDim else VoidNavy)
                                                .hudBrackets(
                                                    borderColor = if (selected) ArcCyan else BorderCyan,
                                                    accentColor = if (selected) ArcCyan else BorderCyan,
                                                    bracketLength = 6.dp
                                                )
                                                .clickable { selectedLang = mode }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = mode.shortLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = {
                                onSaveProfile(name, selectedLang)
                                stepIndex = 1
                            },
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_start_button")
                        ) {
                            Text("आगे बढ़ें (CONTINUE)", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    val perm = permissionSteps[current - 1]
                    val isGranted = if (perm.isAccessibility) accessibilityEnabled else perm.permissionKey in grantedPermissions

                    HudPanel(
                        accentColor = if (isGranted) SuccessMint else ArcCyan,
                        borderColor = if (isGranted) SuccessMint.copy(alpha = 0.55f) else BorderCyan,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(22.dp)
                        ) {
                            Text(
                                text = perm.code,
                                fontFamily = CodeMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isGranted) SuccessMint else ArcCyan
                            )
                            Spacer(Modifier.height(14.dp))
                            Icon(
                                imageVector = if (isGranted) Icons.Rounded.CheckCircle else perm.icon,
                                contentDescription = null,
                                tint = if (isGranted) SuccessMint else ArcCyan,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = perm.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = perm.subtitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcCyan,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = perm.reason,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))

                            if (!isGranted) {
                                Button(
                                    onClick = {
                                        if (perm.isAccessibility) onOpenAccessibility()
                                        else perm.permissionKey?.let(onRequestPermission)
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_allow_button")
                                ) {
                                    Text("अनुमति दें (ALLOW)", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(Modifier.height(10.dp))
                            } else {
                                HudStatusDot(label = "GRANTED // ACTIVE", color = SuccessMint)
                                Spacer(Modifier.height(16.dp))
                            }

                            val isLast = current == totalSteps - 1
                            OutlinedButton(
                                onClick = { if (isLast) onFinish() else stepIndex += 1 },
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_next_button")
                            ) {
                                Text(
                                    text = when {
                                        isLast -> "साथी शुरू करें (START)"
                                        isGranted -> "अगला कदम (NEXT)"
                                        else -> "अभी छोड़ें (SKIP)"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "सब डेटा फ़ोन में सुरक्षित रहता है। केवल सवाल Gemini को जाते हैं।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
