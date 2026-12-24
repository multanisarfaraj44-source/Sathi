package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedAppEntity
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.TaskEntity
import com.example.ui.components.HudHairlineDivider
import com.example.ui.components.HudPanel
import com.example.ui.components.hudBrackets
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.CodeMonoFont
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VoidNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryTasksScreen(
    notes: List<NoteEntity>,
    tasks: List<TaskEntity>,
    reminders: List<ReminderEntity>,
    generatedApps: List<GeneratedAppEntity>,
    notesFolderPath: String,
    onSaveNote: (String, String, Long) -> Unit,
    onRequestDeleteNote: (NoteEntity) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddReminder: (String, Long) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onOpenAppPreview: (String, String) -> Unit,
    onDeleteGeneratedApp: (Long) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    val sections = listOf("नोट्स", "टू-डू", "रिमाइंडर", "मेरे ऐप्स")
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Scaffold(
        containerColor = VoidNavy,
        floatingActionButton = {
            if (selectedSection < 3) {
                FloatingActionButton(
                    onClick = {
                        when (selectedSection) {
                            0 -> { editingNote = null; showNoteDialog = true }
                            1 -> showTaskDialog = true
                            2 -> showReminderDialog = true
                        }
                    },
                    shape = RoundedCornerShape(4.dp),
                    containerColor = ArcCyan,
                    contentColor = VoidNavy,
                    modifier = Modifier.testTag("memory_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add item")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text("यादें व कार्य", style = MaterialTheme.typography.headlineLarge, color = ArcCyan)
            Text(
                "MEM // LOCAL STORAGE VAULT",
                fontFamily = CodeMonoFont,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            HudHairlineDivider()
            Spacer(Modifier.height(10.dp))

            // Horizontally scrollable sharp HUD section selector (prevents overflow on small phones)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                sections.forEachIndexed { idx, label ->
                    val selected = selectedSection == idx
                    Box(
                        modifier = Modifier
                            .background(if (selected) HoloBlueDim else CardNavy)
                            .hudBrackets(
                                borderColor = if (selected) ArcCyan else BorderCyan,
                                accentColor = if (selected) ArcCyan else BorderCyan,
                                bracketLength = 5.dp
                            )
                            .testTag("memory_tab_$idx")
                            .clickable { selectedSection = idx }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            when (selectedSection) {
                0 -> {
                    Text(
                        text = "DIR // .../${notesFolderPath.substringAfterLast('/')}",
                        fontFamily = CodeMonoFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (notes.isEmpty()) {
                        EmptyMemoryState(
                            icon = Icons.Rounded.Description,
                            message = "अभी कोई नोट नहीं है।\n'+' दबाएँ या बोलें: \"नोट लिखो...\""
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(notes, key = { it.id }) { note ->
                                HudPanel(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = ArcCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    note.fileName,
                                                    fontFamily = CodeMonoFont,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { editingNote = note; showNoteDialog = true }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = ArcCyan)
                                            }
                                            IconButton(onClick = { onRequestDeleteNote(note) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = DangerCoral)
                                            }
                                        }
                                        HudHairlineDivider(color = BorderCyan.copy(alpha = 0.4f))
                                        Spacer(Modifier.height(8.dp))
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(88.dp)) }
                        }
                    }
                }

                1 -> {
                    if (tasks.isEmpty()) {
                        EmptyMemoryState(
                            icon = Icons.Rounded.Add,
                            message = "टू-डू लिस्ट खाली है।\n'+' दबाएँ या बोलें: \"टू-डू में दूध जोड़ो\""
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tasks, key = { it.id }) { task ->
                                HudPanel(
                                    accentColor = if (task.isDone) SuccessMint else ArcCyan,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Checkbox(
                                            checked = task.isDone,
                                            onCheckedChange = { onToggleTask(task) },
                                            colors = CheckboxDefaults.colors(checkedColor = SuccessMint)
                                        )
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteTask(task.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = DangerCoral)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(88.dp)) }
                        }
                    }
                }

                2 -> {
                    if (reminders.isEmpty()) {
                        EmptyMemoryState(
                            icon = Icons.Rounded.Alarm,
                            message = "कोई रिमाइंडर सेट नहीं है।\n'+' दबाएँ या बोलें: \"10 मिनट बाद पानी पीने का रिमाइंडर लगाओ\""
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(reminders, key = { it.id }) { rem ->
                                HudPanel(
                                    accentColor = if (rem.isCompleted) BorderCyan else AmberGold,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                    ) {
                                        Checkbox(
                                            checked = rem.isCompleted,
                                            onCheckedChange = { onToggleReminder(rem) },
                                            colors = CheckboxDefaults.colors(checkedColor = AmberGold)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rem.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = timeFormatter.format(Date(rem.triggerAtMillis)),
                                                fontFamily = CodeMonoFont,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberGold
                                            )
                                        }
                                        IconButton(onClick = { onDeleteReminder(rem) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = DangerCoral)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(88.dp)) }
                        }
                    }
                }

                3 -> {
                    if (generatedApps.isEmpty()) {
                        EmptyMemoryState(
                            icon = Icons.Rounded.Code,
                            message = "अभी कोई मिनी ऐप नहीं बना है।\nहोम पर साथी से कहें: \"एक कैलकुलेटर या गेम ऐप बनाओ!\""
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(generatedApps, key = { it.id }) { app ->
                                HudPanel(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, tint = ArcCyan)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = timeFormatter.format(Date(app.createdAt)),
                                                fontFamily = CodeMonoFont,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onOpenAppPreview(app.title, app.htmlCode) }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run app", tint = SuccessMint)
                                        }
                                        IconButton(onClick = { onDeleteGeneratedApp(app.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete app", tint = DangerCoral)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(88.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            initial = editingNote,
            onSave = { title, content ->
                onSaveNote(title, content, editingNote?.id ?: 0L)
                showNoteDialog = false
            },
            onDismiss = { showNoteDialog = false }
        )
    }
    if (showTaskDialog) {
        QuickTextDialog(
            dialogTitle = "नया टू-डू (Add To-Do)",
            placeholder = "जैसे: सब्ज़ी लाना…",
            onConfirm = { onAddTask(it); showTaskDialog = false },
            onDismiss = { showTaskDialog = false }
        )
    }
    if (showReminderDialog) {
        AddReminderDialog(
            onConfirm = { title, minutes ->
                val triggerAt = System.currentTimeMillis() + (minutes * 60_000L)
                onAddReminder(title, triggerAt)
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false }
        )
    }
}

@Composable
private fun EmptyMemoryState(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(28.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ArcCyan.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initial: NoteEntity?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardNavy,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.hudBrackets(borderColor = BorderCyan, accentColor = ArcCyan),
        title = { Text(if (initial == null) "नया नोट" else "नोट बदलें", color = ArcCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("शीर्षक (Title)") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("नोट लिखें (Content)") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content) },
                enabled = content.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy)
            ) { Text("सेव (Save)") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(4.dp)) { Text("रद्द") }
        }
    )
}

@Composable
private fun QuickTextDialog(
    dialogTitle: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardNavy,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.hudBrackets(borderColor = BorderCyan, accentColor = ArcCyan),
        title = { Text(dialogTitle, color = ArcCyan) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidNavy)
            ) { Text("जोड़ें (Add)") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(4.dp)) { Text("रद्द") }
        }
    )
}

@Composable
private fun AddReminderDialog(
    onConfirm: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("15") }
    val presets = listOf(5, 15, 30, 60, 180)
    val parsedMinutes = minutesText.toIntOrNull()?.coerceIn(1, 10080) ?: 15

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardNavy,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.hudBrackets(borderColor = AmberGold.copy(alpha = 0.5f), accentColor = AmberGold),
        title = { Text("नया रिमाइंडर", color = AmberGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("क्या याद दिलाएँ?") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { v -> minutesText = v.filter { it.isDigit() }.take(5) },
                    label = { Text("कितने मिनट बाद (Minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    presets.forEach { m ->
                        val label = if (m >= 60) "${m / 60}h" else "${m}m"
                        val selected = parsedMinutes == m
                        Box(
                            modifier = Modifier
                                .background(if (selected) AmberGold else VoidNavy)
                                .hudBrackets(borderColor = AmberGold.copy(alpha = 0.6f), accentColor = AmberGold, bracketLength = 4.dp)
                                .clickable { minutesText = m.toString() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(label, fontFamily = CodeMonoFont, color = if (selected) VoidNavy else AmberGold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, parsedMinutes) },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = VoidNavy)
            ) { Text("सेट करें") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(4.dp)) { Text("रद्द") }
        }
    )
}
