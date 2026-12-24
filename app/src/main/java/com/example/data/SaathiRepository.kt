package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class SaathiRepository(
    context: Context,
    private val dao: SaathiDao
) {
    private val notesFolder: File = File(context.applicationContext.filesDir, "saathi_notes").apply {
        if (!exists()) mkdirs()
    }

    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val generatedApps: Flow<List<GeneratedAppEntity>> = dao.observeGeneratedApps()

    fun getNotesFolderPath(): String = notesFolder.absolutePath

    suspend fun addMessage(
        role: String,
        text: String,
        actionBadge: String? = null,
        htmlAppTitle: String? = null,
        htmlAppCode: String? = null,
        isError: Boolean = false
    ): Long = dao.insertMessage(
        ChatMessageEntity(
            role = role,
            text = text,
            actionBadge = actionBadge,
            htmlAppTitle = htmlAppTitle,
            htmlAppCode = htmlAppCode,
            isError = isError
        )
    )

    suspend fun clearChatHistory() = dao.clearAllMessages()

    suspend fun saveNoteAndFile(title: String, content: String, existingId: Long = 0L): NoteEntity =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim().ifEmpty { "नोट ${System.currentTimeMillis() % 10000}" }
            val safeFileBase = cleanTitle
                .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F\\u0A80-\\u0AFF_-]"), "_")
                .take(40)
                .ifEmpty { "note" }
            val fileName = "${safeFileBase}.txt"
            val file = File(notesFolder, fileName)
            file.writeText(content)

            val note = NoteEntity(
                id = existingId,
                title = cleanTitle,
                content = content,
                fileName = fileName,
                updatedAt = System.currentTimeMillis()
            )
            if (existingId == 0L) {
                val id = dao.insertNote(note)
                note.copy(id = id)
            } else {
                dao.updateNote(note)
                note
            }
        }

    suspend fun findNote(query: String): NoteEntity? = dao.findNoteByTitle(query)

    suspend fun readNoteFileContent(fileName: String): String? = withContext(Dispatchers.IO) {
        val safeName = File(fileName).name
        val file = File(notesFolder, safeName)
        if (file.exists()) file.readText() else null
    }

    suspend fun deleteNoteAndFile(note: NoteEntity) = withContext(Dispatchers.IO) {
        val file = File(notesFolder, File(note.fileName).name)
        if (file.exists()) file.delete()
        dao.deleteNoteById(note.id)
    }

    suspend fun addTask(title: String): Long =
        dao.insertTask(TaskEntity(title = title.trim()))

    suspend fun toggleTask(task: TaskEntity) =
        dao.setTaskDone(task.id, !task.isDone)

    suspend fun deleteTask(id: Long) = dao.deleteTaskById(id)

    suspend fun addReminder(title: String, triggerAtMillis: Long): Long =
        dao.insertReminder(ReminderEntity(title = title.trim(), triggerAtMillis = triggerAtMillis))

    suspend fun toggleReminder(reminder: ReminderEntity) =
        dao.setReminderCompleted(reminder.id, !reminder.isCompleted)

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun saveGeneratedApp(title: String, htmlCode: String): Long =
        dao.insertGeneratedApp(
            GeneratedAppEntity(
                title = title.trim().ifEmpty { "Saathi App" },
                htmlCode = htmlCode
            )
        )

    suspend fun deleteGeneratedApp(id: Long) = dao.deleteGeneratedAppById(id)
}
