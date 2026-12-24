package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PendingAction
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.VoidNavy

@Composable
fun SafetyConfirmationDialog(
    action: PendingAction,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = CardNavy,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.hudBrackets(borderColor = AmberGold.copy(alpha = 0.55f), accentColor = AmberGold, bracketLength = 14.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Safety confirmation",
                    tint = AmberGold
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "SAFETY GATE // CONFIRMATION REQUIRED",
                        fontFamily = CodeMonoFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HudPanel(
                    containerColor = VoidNavy,
                    borderColor = AmberGold.copy(alpha = 0.35f),
                    accentColor = AmberGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = action.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "आपकी स्पष्ट 'हाँ' के बिना साथी कोई कॉल, मैसेज या डिलीट नहीं करता।",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy),
                modifier = Modifier.height(48.dp).testTag("confirm_action_yes_button")
            ) {
                Text("हाँ, करें (YES)")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.height(48.dp).testTag("confirm_action_no_button")
            ) {
                Text("नहीं (NO)")
            }
        }
    )
}
