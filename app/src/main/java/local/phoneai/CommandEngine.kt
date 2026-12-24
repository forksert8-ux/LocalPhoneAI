package local.phoneai

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Action {
    NONE,
    TAKE_PHOTO,
    READ_PHOTO
}

data class CommandResult(
    val reply: String,
    val action: Action = Action.NONE
)

class CommandEngine(
    private val context: Context
) {
    private val prefs = context.getSharedPreferences(
        "local_phone_ai_notes",
        Context.MODE_PRIVATE
    )

    fun process(raw: String, hasPhoto: Boolean): CommandResult {
        val input = raw.trim().lowercase(Locale.getDefault())

        return when {
            input.isEmpty() ->
                CommandResult("Скажи команду или напиши «помощь».")

            input == "помощь" || input == "help" ->
                CommandResult(helpText())

            input == "время" || input == "time" ->
                CommandResult(nowTime())

            input == "дата" || input == "date" ->
                CommandResult(nowDate())

            input.startsWith("заметка ") || input.startsWith("note ") -> {
                val note = raw.trim().substringAfter(" ", "").trim()

                if (note.isEmpty()) {
                    CommandResult("Напиши текст заметки, например: заметка купить молоко.")
                } else {
                    saveNote(note)
                    CommandResult("Заметка сохранена: $note")
                }
            }

            input == "заметки" || input == "notes" ->
                CommandResult(listNotes())

            input.contains("фото") ||
            input.contains("сфоткай") ||
            input.contains("camera") ->
                CommandResult("Делаю фото...", Action.TAKE_PHOTO)

            input.contains("прочитай") ||
            input.contains("текст") ||
            input.contains("ocr") ->
                if (hasPhoto) {
                    CommandResult("Читаю текст с последнего фото.", Action.READ_PHOTO)
                } else {
                    CommandResult("Сначала нажми 📷 и сделай фото.")
                }

            input.contains("привет") ||
            input == "hi" ||
            input == "hello" ->
                CommandResult("Привет. Я локальный ассистент. Напиши «помощь», чтобы увидеть команды.")

            else ->
                CommandResult("Не понял. Напиши «помощь».")
        }
    }

    private fun helpText(): String {
        return """
            Доступно:
            • помощь / help
            • время / дата
            • заметка <текст>
            • заметки
            • фото / сфоткай
            • прочитай текст с фото
            • 🎤 — голосовая команда
            • 📷 — сделать фото и распознать текст
        """.trimIndent()
    }

    private fun nowTime(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    private fun nowDate(): String {
        return SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
    }

    private fun saveNote(note: String) {
        val current = prefs.getString("notes", "").orEmpty()
        val updated = if (current.isBlank()) {
            note
        } else {
            "$current\n$note"
        }

        prefs.edit()
            .putString("notes", updated)
            .apply()
    }

    private fun listNotes(): String {
        val notes = prefs.getString("notes", "").orEmpty()

        if (notes.isBlank()) {
            return "Заметок пока нет."
        }

        val lines = notes.lines().filter { it.isNotBlank() }
        val last = lines.takeLast(5).joinToString("\n") { "• $it" }

        return "Последние заметки:\n$last"
    }
}
