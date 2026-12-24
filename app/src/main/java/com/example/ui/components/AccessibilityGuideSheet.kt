package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SuccessSurface
import com.example.ui.theme.VoidNavy

@Composable
fun AccessibilityGuideScreen(
    isEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Surface(color = VoidNavy, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("a11y_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ArcCyan
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = "स्मार्ट कंट्रोल",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ArcCyan
                    )
                    Text(
                        text = "ACCESSIBILITY // OPTIONAL MODULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HudHairlineDivider()
            Spacer(Modifier.height(16.dp))

            HudPanel(
                containerColor = if (isEnabled) SuccessSurface else CardNavy,
                accentColor = if (isEnabled) SuccessMint else ArcCyan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnabled) "स्थिति: चालू है" else "स्थिति: बंद है",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isEnabled) SuccessMint else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnabled) "बंद करने के लिए नीचे बटन दबाएँ" else "यह सुविधा पूरी तरह वैकल्पिक (optional) है",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HudStatusDot(
                        label = if (isEnabled) "ACTIVE" else "OFF",
                        color = if (isEnabled) SuccessMint else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            HudInfoBlock(
                icon = Icons.Rounded.TouchApp,
                title = "यह क्या करता है? (Capabilities)",
                body = "केवल आपके कहने और 'हाँ' करने पर साथी दूसरे ऐप्स में टैप (Tap), स्क्रॉल (Scroll) और टाइप (Type) करता है।"
            )
            Spacer(Modifier.height(10.dp))
            HudInfoBlock(
                icon = Icons.Rounded.Lock,
                title = "पासवर्ड सुरक्षा (Security)",
                body = "पासवर्ड बॉक्स और संवेदनशील फ़ील्ड को सिस्टम स्तर पर ब्लॉक रखा जाता है। कोई स्क्रीन डेटा कहीं भेजा नहीं जाता।"
            )
            Spacer(Modifier.height(10.dp))
            HudInfoBlock(
                icon = Icons.Rounded.VerifiedUser,
                title = "तुरंत बंद करें (Easy Off Switch)",
                body = "आप जब चाहें एक टैप से Android Accessibility सेटिंग्स में जाकर इसे तुरंत बंद कर सकते हैं।"
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isEnabled) DangerCoral else ArcCyan,
                    contentColor = VoidNavy
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("a11y_open_settings_button")
            ) {
                Text(
                    text = if (isEnabled) "बंद करने के लिए सेटिंग्स खोलें" else "समझ गया, सेटिंग्स खोलें",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("वापस जाएँ (Back)")
            }
        }
    }
}

@Composable
private fun HudInfoBlock(icon: ImageVector, title: String, body: String) {
    HudPanel(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = ArcCyan)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
