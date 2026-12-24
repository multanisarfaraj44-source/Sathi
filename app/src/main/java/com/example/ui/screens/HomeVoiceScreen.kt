package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessageEntity
import com.example.data.OrbState
import com.example.data.SpeechLanguageMode
import com.example.data.UserProfile
import com.example.ui.components.ArcReactorOrb
import com.example.ui.components.HudHairlineDivider
import com.example.ui.components.HudPanel
import com.example.ui.components.HudStatusDot
import com.example.ui.components.hudBrackets
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.DangerSurface
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy

@Composable
fun HomeVoiceScreen(
    userProfile: UserProfile,
    messages: List<ChatMessageEntity>,
    orbState: OrbState,
    rmsLevel: Float,
    partialSpeechText: String,
    streamingText: String,
    isProcessing: Boolean,
    onOrbClick: () -> Unit,
    onLanguageSelected: (SpeechLanguageMode) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onSendPrompt: (String) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onOpenAppPreview: (String, String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        val total = messages.size + (if (isProcessing || streamingText.isNotBlank()) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    val quickChips = remember {
        listOf(
            "टॉर्च चालू" to "टॉर्च चालू करो",
            "ऐप बनाओ" to "एक मज़ेदार टिक-टैक-टो (Tic Tac Toe) गेम बनाओ single-file HTML में",
            "Wi-Fi" to "Wi-Fi सेटिंग्स खोलो",
            "अंग्रेज़ी सिखाओ" to "मुझे रोज़ काम आने वाले 5 आसान अंग्रेज़ी वाक्य सिखाओ",
            "5m टाइमर" to "5 मिनट का टाइमर लगाओ",
            "टू-डू जोड़ो" to "आज के टू-डू में दूध लाना जोड़ो"
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidNavy)) {
        Image(
            painter = painterResource(id = R.drawable.img_hud_backdrop_1798068348681),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.22f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VoidNavy.copy(alpha = 0.78f),
                            VoidNavy.copy(alpha = 0.56f),
                            VoidNavy.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // Compact sharp tactical HUD header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidNavy.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SAATHI // साथी",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ArcCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (userProfile.name.isNotBlank()) "नमस्ते ${userProfile.name} • तैयार हूँ" else "SYS // VOICE READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact Hands-Free toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(if (userProfile.handsFreeEnabled) HoloBlueDim else CardNavy)
                        .hudBrackets(
                            borderColor = if (userProfile.handsFreeEnabled) ArcCyan else BorderCyan,
                            accentColor = if (userProfile.handsFreeEnabled) ArcCyan else BorderCyan,
                            bracketLength = 5.dp
                        )
                        .testTag("hands_free_toggle")
                        .clickable { onToggleHandsFree(!userProfile.handsFreeEnabled) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = "Hands-free mode",
                        tint = if (userProfile.handsFreeEnabled) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (userProfile.handsFreeEnabled) "HF ON" else "HF",
                        fontFamily = CodeMonoFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (userProfile.handsFreeEnabled) ArcCyan else MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { onToggleTts(!userProfile.ttsEnabled) },
                    modifier = Modifier.testTag("tts_toggle_button")
                ) {
                    Icon(
                        imageVector = if (userProfile.ttsEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (userProfile.ttsEnabled) "Mute voice reply" else "Enable voice reply",
                        tint = if (userProfile.ttsEnabled) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HudHairlineDivider()

            // Language selector strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                SpeechLanguageMode.entries.forEach { mode ->
                    val selected = userProfile.preferredLanguage == mode
                    Box(
                        modifier = Modifier
                            .background(if (selected) HoloBlueDim else CardNavy.copy(alpha = 0.7f))
                            .hudBrackets(
                                borderColor = if (selected) ArcCyan else BorderCyan.copy(alpha = 0.6f),
                                accentColor = if (selected) ArcCyan else BorderCyan,
                                bracketLength = 5.dp,
                                bracketWidth = if (selected) 1.5.dp else 1.dp
                            )
                            .testTag("lang_chip_${mode.name.lowercase()}")
                            .clickable { onLanguageSelected(mode) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mode.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Center Orb OR Conversation
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isShortHeight = maxHeight < 420.dp
                val welcomeOrbSize = if (isShortHeight) 136.dp else 178.dp

                if (messages.isEmpty() && !isProcessing) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                    ) {
                        ArcReactorOrb(
                            orbState = orbState,
                            rmsLevel = rmsLevel,
                            onClick = onOrbClick,
                            orbSize = welcomeOrbSize
                        )
                        Spacer(Modifier.height(14.dp))
                        HudStatusDot(
                            label = when (orbState) {
                                OrbState.LISTENING -> "MIC // LISTENING"
                                OrbState.THINKING -> "AI // PROCESSING"
                                OrbState.SPEAKING -> "TTS // SPEAKING"
                                OrbState.ERROR -> "SYS // RETRY"
                                else -> "CORE // STANDBY"
                            },
                            color = when (orbState) {
                                OrbState.THINKING -> AmberGold
                                OrbState.SPEAKING -> SuccessMint
                                OrbState.ERROR -> DangerCoral
                                else -> ArcCyan
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when (orbState) {
                                OrbState.LISTENING -> "सुन रहा हूँ… बोलिए"
                                OrbState.THINKING -> "सोच रहा हूँ…"
                                OrbState.SPEAKING -> "बोल रहा हूँ… रोकने के लिए टैप करें"
                                OrbState.ERROR -> "दोबारा बोलने के लिए टैप करें"
                                else -> "बोलने के लिए ऑर्ब दबाएँ"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (partialSpeechText.isNotBlank()) "\"$partialSpeechText\""
                            else "हिंदी, ગુજરાતી या English में कुछ भी पूछें — सवाल, सीखना, ऐप बनाना या फ़ोन नियंत्रण।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Compact docked orb bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            ArcReactorOrb(
                                orbState = orbState,
                                rmsLevel = rmsLevel,
                                onClick = onOrbClick,
                                orbSize = 62.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                HudStatusDot(
                                    label = when (orbState) {
                                        OrbState.LISTENING -> "LISTENING"
                                        OrbState.THINKING -> "PROCESSING"
                                        OrbState.SPEAKING -> "SPEAKING"
                                        OrbState.ERROR -> "ERROR"
                                        else -> "READY"
                                    },
                                    color = when (orbState) {
                                        OrbState.THINKING -> AmberGold
                                        OrbState.SPEAKING -> SuccessMint
                                        OrbState.ERROR -> DangerCoral
                                        else -> ArcCyan
                                    }
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        partialSpeechText.isNotBlank() -> partialSpeechText
                                        orbState == OrbState.SPEAKING -> "रोकने के लिए ऑर्ब दबाएँ"
                                        else -> "बोलने के लिए ऑर्ब टैप करें"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HudHairlineDivider(color = BorderCyan.copy(alpha = 0.4f))

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                HudChatMessage(
                                    message = msg,
                                    onSpeakMessage = onSpeakMessage,
                                    onOpenAppPreview = onOpenAppPreview
                                )
                            }
                            if (isProcessing || streamingText.isNotBlank()) {
                                item(key = "streaming_indicator") {
                                    if (streamingText.isNotBlank()) {
                                        HudPanel(
                                            containerColor = CardNavy,
                                            accentColor = ArcCyan,
                                            modifier = Modifier.widthIn(max = 320.dp)
                                        ) {
                                            Text(
                                                text = streamingText,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    } else {
                                        HudTypingIndicator()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Command Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                quickChips.forEach { (label, prompt) ->
                    Box(
                        modifier = Modifier
                            .background(CardNavy.copy(alpha = 0.9f))
                            .hudBrackets(borderColor = BorderCyan.copy(alpha = 0.7f), accentColor = ArcCyan, bracketLength = 4.dp, bracketWidth = 1.dp)
                            .clickable(enabled = !isProcessing) { onSendPrompt(prompt) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan,
                            maxLines = 1
                        )
                    }
                }
            }

            HudHairlineDivider()
            // Sharp bottom command bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidNavy.copy(alpha = 0.96f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "साथी को निर्देश दें…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardNavy,
                        unfocusedContainerColor = CardNavy,
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = BorderCyan
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (inputText.isNotBlank() && !isProcessing) {
                            onSendPrompt(inputText)
                            inputText = ""
                        }
                    }),
                    modifier = Modifier.weight(1f).testTag("chat_text_input")
                )
                Spacer(Modifier.width(8.dp))
                val showSend = inputText.isNotBlank()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(if (orbState == OrbState.LISTENING) AmberGold else ArcCyan)
                        .testTag(if (showSend) "chat_send_button" else "chat_inline_mic_button")
                        .clickable {
                            if (showSend && !isProcessing) {
                                onSendPrompt(inputText)
                                inputText = ""
                            } else {
                                onOrbClick()
                            }
                        }
                ) {
                    Icon(
                        imageVector = when {
                            showSend -> Icons.AutoMirrored.Rounded.Send
                            orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING -> Icons.Rounded.Stop
                            else -> Icons.Rounded.GraphicEq
                        },
                        contentDescription = if (showSend) "Send message" else "Voice button",
                        tint = VoidNavy
                    )
                }
            }
        }
    }
}

@Composable
private fun HudChatMessage(
    message: ChatMessageEntity,
    onSpeakMessage: (String) -> Unit,
    onOpenAppPreview: (String, String) -> Unit
) {
    val context = LocalContext.current
    val isUser = message.role == "user"

    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        HudPanel(
            containerColor = when {
                isUser -> HoloBlueDim
                message.isError -> DangerSurface
                else -> CardNavy
            },
            borderColor = when {
                isUser -> ArcCyan.copy(alpha = 0.5f)
                message.isError -> DangerCoral.copy(alpha = 0.6f)
                else -> BorderCyan.copy(alpha = 0.7f)
            },
            accentColor = when {
                isUser -> ArcCyan
                message.isError -> DangerCoral
                else -> ArcCyan.copy(alpha = 0.7f)
            },
            modifier = Modifier.widthIn(max = 316.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (isUser) "USER // आप" else "SAATHI // साथी",
                    fontFamily = CodeMonoFont,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isError) DangerCoral else ArcCyan.copy(alpha = 0.8f)
                )
                AnimatedVisibility(visible = !message.actionBadge.isNullOrBlank()) {
                    Text(
                        text = "[ ${message.actionBadge.orEmpty()} ]",
                        fontFamily = CodeMonoFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!message.htmlAppCode.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onOpenAppPreview(
                                message.htmlAppTitle ?: "Saathi Mini App",
                                message.htmlAppCode
                            )
                        },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_generated_app_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ऐप चलाएँ (LIVE PREVIEW)")
                    }
                }

                if (!isUser && !message.isError) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSpeakMessage(message.text) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = ArcCyan.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Saathi", message.text))
                            Toast.makeText(context, "कॉपी हो गया (Copied)", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudTypingIndicator() {
    val infinite = rememberInfiniteTransition(label = "hud_typing")
    val bars = (0 until 3).map { i ->
        infinite.animateFloat(
            0.25f, 1f,
            infiniteRepeatable(tween(480, delayMillis = i * 140), RepeatMode.Reverse),
            label = "b$i"
        ).value
    }
    HudPanel(accentColor = AmberGold, borderColor = AmberGold.copy(alpha = 0.45f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            bars.forEach { a ->
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(3.dp)
                        .alpha(a)
                        .background(AmberGold)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "PROCESSING…",
                fontFamily = CodeMonoFont,
                style = MaterialTheme.typography.labelSmall,
                color = AmberGold
            )
        }
    }
}
