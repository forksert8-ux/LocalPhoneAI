package local.phoneai

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizerOptions
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var messagesRecyclerView: RecyclerView
    private lateinit var inputEditText: EditText
    private lateinit var sendButton: Button
    private lateinit var micButton: Button
    private lateinit var cameraButton: Button

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: MessageAdapter

    private val commandEngine by lazy { CommandEngine(this) }

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var lastBitmap: Bitmap? = null

    private val photoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            lastBitmap = bitmap
            addBotMessage("Фото получено. Читаю текст...")
            recognizeBitmap(bitmap)
        } else {
            addBotMessage("Фото отменено.")
        }
    }

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()

            if (!spoken.isNullOrEmpty()) {
                inputEditText.setText(spoken)
                sendMessage()
            } else {
                addBotMessage("Я не расслышал.")
            }
        } else {
            addBotMessage("Голосовой ввод отменён или недоступен.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        messagesRecyclerView = findViewById(R.id.messagesRecyclerView)
        inputEditText = findViewById(R.id.inputEditText)
        sendButton = findViewById(R.id.sendButton)
        micButton = findViewById(R.id.micButton)
        cameraButton = findViewById(R.id.cameraButton)

        adapter = MessageAdapter(messages)
        messagesRecyclerView.layoutManager = LinearLayoutManager(this)
        messagesRecyclerView.adapter = adapter

        initTTS()

        addBotMessage(
            "Привет. Я локальный ассистент. Нажми 📷, чтобы сфотографировать текст, " +
                "или напиши «помощь»."
        )

        sendButton.setOnClickListener {
            sendMessage()
        }

        micButton.setOnClickListener {
            startVoiceInput()
        }

        cameraButton.setOnClickListener {
            photoLauncher.launch(null)
        }
    }

    private fun sendMessage() {
        val text = inputEditText.text.toString().trim()
        if (text.isEmpty()) return

        addUserMessage(text)
        inputEditText.setText("")

        val result = commandEngine.process(text, lastBitmap != null)

        when (result.action) {
            Action.TAKE_PHOTO -> {
                addBotMessage(result.reply)
                speak(result.reply)
                photoLauncher.launch(null)
            }

            Action.READ_PHOTO -> {
                val bitmap = lastBitmap

                if (bitmap == null) {
                    addBotMessage("Сначала нажми 📷 и сделай фото.")
                } else {
                    addBotMessage(result.reply)
                    speak(result.reply)
                    recognizeBitmap(bitmap)
                }
            }

            Action.NONE -> {
                addBotMessage(result.reply)
                speak(result.reply)
            }
        }
    }

    private fun addUserMessage(text: String) {
        adapter.addMessage(ChatMessage(text, true))
        messagesRecyclerView.scrollToPosition(adapter.itemCount - 1)
    }

    private fun addBotMessage(text: String) {
        adapter.addMessage(ChatMessage(text, false))
        messagesRecyclerView.scrollToPosition(adapter.itemCount - 1)
    }

    private fun initTTS() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val ruResult = tts?.setLanguage(Locale("ru", "RU"))

                if (ruResult == TextToSpeech.LANG_MISSING_DATA ||
                    ruResult == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts?.setLanguage(Locale.US)
                }

                ttsReady = true
            } else {
                ttsReady = false
            }
        }
    }

    private fun speak(text: String) {
        if (ttsReady) {
            tts?.speak(
                text,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "local_phone_ai"
            )
        }
    }

    private fun startVoiceInput() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажите команду")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    Locale.getDefault().toLanguageTag()
                )
            }

            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            addBotMessage("На этом телефоне нет доступного голосового распознавателя.")
        }
    }

    private fun recognizeBitmap(bitmap: Bitmap) {
        try {
            val image = InputImage.fromBitmap(bitmap, 0)

            TextRecognition
                .getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener { result ->
                    val recognized = result.text?.trim().orEmpty()

                    if (recognized.isEmpty()) {
                        addBotMessage(
                            "Текст на фото не найден. " +
                                "Текущий OCR лучше всего работает с английским/латиницей. " +
                                "Для русского текста следующим шагом добавим Tesseract."
                        )
                    } else {
                        addBotMessage("Распознано:\n$recognized")
                        speak(recognized)
                    }
                }
                .addOnFailureListener { e ->
                    addBotMessage("Ошибка OCR: ${e.message}")
                }
        } catch (e: Exception) {
            addBotMessage("Не удалось обработать фото: ${e.message}")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
