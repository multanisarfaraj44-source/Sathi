package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.graphics.toColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.PreviewAppState
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AppPreviewDialog(
    state: PreviewAppState,
    onToggleFullScreen: () -> Unit,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    var showCode by remember { mutableStateOf(false) }
    var webViewError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = !state.isFullScreen
        )
    ) {
        BackHandler {
            if (state.isFullScreen) onToggleFullScreen() else onDismiss()
        }

        Surface(
            color = VoidNavy,
            shape = RoundedCornerShape(0.dp),
            modifier = if (state.isFullScreen) {
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 20.dp)
                    .height(580.dp)
                    .hudBrackets(borderColor = BorderCyan, accentColor = ArcCyan, bracketLength = 14.dp)
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardNavy)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showCode) "SOURCE // SINGLE-FILE HTML" else "SANDBOX // LIVE PREVIEW",
                            fontFamily = CodeMonoFont,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleFullScreen,
                        modifier = Modifier.testTag("preview_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (state.isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = "Toggle full screen",
                            tint = ArcCyan
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close preview",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HudHairlineDivider()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(VoidNavy)
                ) {
                    when {
                        showCode -> {
                            val vScroll = rememberScrollState()
                            val hScroll = rememberScrollState()
                            Text(
                                text = state.htmlCode,
                                fontFamily = CodeMonoFont,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = SuccessMint,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(vScroll)
                                    .horizontalScroll(hScroll)
                                    .padding(14.dp)
                            )
                        }
                        webViewError != null -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize().padding(24.dp)
                            ) {
                                Text(
                                    text = webViewError.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = DangerCoral
                                )
                            }
                        }
                        else -> {
                            AndroidView(
                                factory = { ctx ->
                                    try {
                                        WebView(ctx).apply {
                                            setBackgroundColor("#03070F".toColorInt())
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.allowFileAccess = false
                                            settings.allowContentAccess = false
                                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                            webViewClient = WebViewClient()
                                            webChromeClient = WebChromeClient()
                                            tag = state.htmlCode
                                            loadDataWithBaseURL(null, state.htmlCode, "text/html", "UTF-8", null)
                                        }
                                    } catch (e: Exception) {
                                        webViewError = "इस डिवाइस में WebView प्रीव्यू उपलब्ध नहीं है। कृपया 'कोड' बटन से HTML कॉपी करें।"
                                        android.view.View(ctx)
                                    }
                                },
                                update = { view ->
                                    if (view is WebView && view.tag != state.htmlCode) {
                                        view.tag = state.htmlCode
                                        view.loadDataWithBaseURL(null, state.htmlCode, "text/html", "UTF-8", null)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                HudHairlineDivider()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardNavy)
                        .padding(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCode = !showCode },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_toggle_code_button")
                    ) {
                        Icon(
                            imageVector = if (showCode) Icons.Rounded.PlayArrow else Icons.Rounded.Code,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showCode) "चलाएँ" else "कोड", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText(state.title, state.htmlCode))
                            Toast.makeText(
                                context,
                                "कोड कॉपी हो गया (Code copied!)",
                                Toast.LENGTH_SHORT
                            ).show()
                            onCopied()
                        },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_copy_code_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("कॉपी करें", maxLines = 1)
                    }
                }
            }
        }
    }
}
