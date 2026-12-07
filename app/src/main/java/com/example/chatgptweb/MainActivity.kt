package com.example.chatgptweb

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var webView: WebView
    private lateinit var root: LinearLayout
    private lateinit var voicePanel: LinearLayout
    private lateinit var voiceScroll: ScrollView
    private lateinit var recognizedText: EditText
    private lateinit var answerText: TextView
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingWebPermission: PermissionRequest? = null
    private val microphoneRequestCode = 701
    private val speechRequestCode = 702
    private val aiHistory = JSONArray()
    private var speechRecognizer: SpeechRecognizer? = null
    private val speechHandler = Handler(Looper.getMainLooper())
    private var handsFreeActive = false
    private var recognitionInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildInterface()
        setupWebView()
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFF7F7F7.toInt())
        }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(6, 4, 6, 4)
        }
        nav.addView(Button(this).apply {
            text = "💬 ChatGPT"
            setOnClickListener { showChat() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        nav.addView(Button(this).apply {
            text = "🎙 Голосовой помощник"
            setOnClickListener { showVoice() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        nav.addView(Button(this).apply {
            text = "Настроить ИИ"
            setOnClickListener { configureAi() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(nav)
        webView = WebView(this)
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        voicePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 18)
        }
        voiceScroll = ScrollView(this).apply { addView(voicePanel) }
        root.addView(voiceScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        voicePanel.addView(TextView(this).apply {
            text = "Голосовой ИИ-помощник"
            textSize = 24f
            setTextColor(0xFF202124.toInt())
            gravity = Gravity.CENTER
        })
        voicePanel.addView(TextView(this).apply {
            text = "Свободно говорите с помощником. Он слушает, отправляет вопросы ИИ и отвечает голосом. Прослушивание работает, пока открыт этот экран приложения."
            textSize = 16f
            setPadding(0, 12, 0, 12)
        })
        recognizedText = EditText(this).apply {
            hint = "Здесь появится распознанная речь"
            minLines = 2
            setTextSize(17f)
        }
        voicePanel.addView(recognizedText)
        voicePanel.addView(Button(this).apply {
            text = "🎙 Начать / остановить слушание"
            textSize = 18f
            setOnClickListener { if (handsFreeActive) stopHandsFree() else startSpeechRecognition() }
        })
        voicePanel.addView(Button(this).apply {
            text = "Спросить / выполнить"
            setOnClickListener { processCommand(recognizedText.text.toString()) }
        })
        answerText = TextView(this).apply {
            text = "Ответ помощника появится здесь."
            textSize = 18f
            setTextColor(0xFF202124.toInt())
            setPadding(0, 18, 0, 12)
        }
        voicePanel.addView(answerText)
        voicePanel.addView(Button(this).apply {
            text = "Озвучить ответ"
            setOnClickListener { speak(answerText.text.toString()) }
        })
        setContentView(root)
        showVoice()
    }

    private fun setupWebView() {
        CookieManager.getInstance().setAcceptCookie(true)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val host = uri.host.orEmpty()
                val internal = uri.scheme == "https" &&
                    (host == "chatgpt.com" || host.endsWith(".chatgpt.com") ||
                     host == "openai.com" || host.endsWith(".openai.com"))
                if (internal) return false
                if (uri.scheme == "https" || uri.scheme == "http") {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    return true
                }
                return true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (request.resources.all { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }) {
                        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED) request.grant(request.resources)
                        else {
                            pendingWebPermission = request
                            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
                        }
                    } else request.deny()
                }
            }
        }
        webView.loadUrl("https://chatgpt.com/")
    }

    private fun showChat() {
        webView.visibility = View.VISIBLE
        voiceScroll.visibility = View.GONE
        if (handsFreeActive) {
            recognitionInProgress = false
            try { speechRecognizer?.cancel() } catch (_: Exception) {}
        }
    }

    private fun showVoice() {
        webView.visibility = View.GONE
        voiceScroll.visibility = View.VISIBLE
        if (handsFreeActive) speechHandler.postDelayed({ beginListening() }, 350)
    }

    private fun startSpeechRecognition() {
        if (handsFreeActive) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            answerText.text = "На телефоне не найден сервис распознавания речи. Проверьте приложение Google или установите голосовой сервис."
            return
        }
        handsFreeActive = true
        answerText.text = "Слушаю. Можешь задавать вопросы…"
        createSpeechRecognizer()
        beginListening()
    }

    private fun stopHandsFree() {
        handsFreeActive = false
        recognitionInProgress = false
        speechHandler.removeCallbacksAndMessages(null)
        try { speechRecognizer?.cancel() } catch (_: Exception) {}
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun createSpeechRecognizer() {
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    runOnUiThread { if (handsFreeActive) answerText.text = "Слушаю… Говори." }
                }
                override fun onBeginningOfSpeech() { }
                override fun onRmsChanged(rmsdB: Float) { }
                override fun onBufferReceived(buffer: ByteArray?) { }
                override fun onEndOfSpeech() { recognitionInProgress = false }
                override fun onError(error: Int) {
                    recognitionInProgress = false
                    if (handsFreeActive && voiceScroll.visibility == View.VISIBLE) {
                        speechHandler.postDelayed({ beginListening() }, 800)
                    }
                }
                override fun onResults(results: Bundle?) {
                    recognitionInProgress = false
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank() && handsFreeActive) {
                        recognizedText.setText(text)
                        processCommand(text)
                    } else if (handsFreeActive) {
                        speechHandler.postDelayed({ beginListening() }, 250)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank() && handsFreeActive) recognizedText.setText(partial)
                }
                override fun onEvent(eventType: Int, params: Bundle?) { }
            })
        }
    }

    private fun beginListening() {
        if (!handsFreeActive || voiceScroll.visibility != View.VISIBLE || recognitionInProgress) return
        if (speechRecognizer == null) createSpeechRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognitionInProgress = true
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            recognitionInProgress = false
            speechHandler.postDelayed({ beginListening() }, 1200)
        }
    }

    private fun processCommand(raw: String) {
        val query = raw.trim()
        if (query.isBlank()) {
            answerText.text = "Сначала нажмите «Слушать» и произнесите команду."
            return
        }
        val normalized = query.lowercase(Locale("ru", "RU"))
        val response = when {
            normalized.contains("открой чат") || normalized.contains("открой chatgpt") -> {
                showChat()
                "Открываю ChatGPT."
            }
            normalized.contains("который час") || normalized.contains("сколько времени") ->
                "Сейчас ${SimpleDateFormat("HH:mm", Locale("ru", "RU")).format(Date())}."
            normalized.contains("какая сегодня дата") || normalized.contains("какое сегодня число") ->
                "Сегодня ${SimpleDateFormat("d MMMM yyyy", Locale("ru", "RU")).format(Date())}."
            normalized.startsWith("поиск ") || normalized.startsWith("найди ") -> {
                val terms = query.substringAfter(' ').trim()
                if (terms.isNotBlank()) startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=" + Uri.encode(terms))))
                "Ищу в интернете: $terms"
            }
            normalized.contains("помощь") || normalized.contains("что ты умеешь") ->
                "Я умею распознавать речь, озвучивать ответы, сообщать время и дату, открывать ChatGPT и искать в интернете. Для свободных ответов на любые вопросы подключим отдельный ИИ-сервис."
            else -> null
        }
        if (response != null) {
            answerText.text = response
            speak(response)
        } else askGroq(query)
    }

    private fun configureAi() {
        val input = EditText(this).apply {
            hint = "Вставьте API-ключ Groq"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(getSharedPreferences("voice_ai", MODE_PRIVATE).getString("groq_api_key", ""))
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Подключение искусственного интеллекта")
            .setMessage("Для свободного диалога нужен бесплатный API-ключ Groq. Создайте его на console.groq.com. Ключ сохранится только в настройках приложения на телефоне. Не публикуйте его в GitHub и не отправляйте другим людям.")
            .setView(input)
            .setPositiveButton("Сохранить и проверить") { _, _ ->
                val key = input.text.toString().trim()
                if (key.isEmpty()) {
                    answerText.text = "Ключ не введён. Помощник пока работает в режиме команд."
                } else {
                    getSharedPreferences("voice_ai", MODE_PRIVATE).edit().putString("groq_api_key", key).apply()
                    answerText.text = "Ключ сохранён. Проверяю подключение…"
                    askGroq("Ответь коротко: подключение работает.")
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun askGroq(question: String) {
        val key = getSharedPreferences("voice_ai", MODE_PRIVATE).getString("groq_api_key", "").orEmpty()
        if (key.isBlank()) {
            val message = "Чтобы помощник отвечал на любые вопросы, нажмите «Настроить ИИ» и добавьте бесплатный API-ключ Groq с сайта console.groq.com."
            answerText.text = message
            speak(message)
            return
        }
        answerText.text = "Думаю…"
        Thread {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("https://api.groq.com/openai/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Authorization", "Bearer $key")
                }
                aiHistory.put(JSONObject().put("role", "user").put("content", question))
                while (aiHistory.length() > 12) aiHistory.remove(0)
                val payload = JSONObject()
                    .put("model", "openai/gpt-oss-20b")
                    .put("messages", aiHistory)
                    .put("max_completion_tokens", 700)
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val answer = if (code in 200..299) {
                    json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
                } else "Ошибка Groq ($code): " + json.optJSONObject("error")?.optString("message", "Проверьте API-ключ и лимит бесплатного тарифа")
                if (code in 200..299) aiHistory.put(JSONObject().put("role", "assistant").put("content", answer))
                runOnUiThread { answerText.text = answer; speak(answer) }
            } catch (e: Exception) {
                runOnUiThread {
                    answerText.text = "Не удалось связаться с Groq. Проверьте интернет и ключ. Подробности: ${e.localizedMessage ?: "ошибка сети"}"
                    speak(answerText.text.toString())
                }
            } finally { connection?.disconnect() }
        }.start()
    }

    private fun speak(text: String) {
        if (text.isBlank()) return
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice-answer")
        } else if (handsFreeActive) {
            speechHandler.postDelayed({ beginListening() }, 1200)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = (tts?.setLanguage(Locale("ru", "RU")) ?: TextToSpeech.LANG_NOT_SUPPORTED) >=
                TextToSpeech.LANG_AVAILABLE
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { }
                override fun onDone(utteranceId: String?) {
                    if (handsFreeActive) speechHandler.postDelayed({ beginListening() }, 500)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (handsFreeActive) speechHandler.postDelayed({ beginListening() }, 700)
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (handsFreeActive) speechHandler.postDelayed({ beginListening() }, 700)
                }
            })
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == microphoneRequestCode) {
            val webRequest = pendingWebPermission
            pendingWebPermission = null
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                webRequest?.grant(webRequest.resources)
                if (webRequest == null) startSpeechRecognition()
            } else webRequest?.deny()
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (voiceScroll.visibility == View.VISIBLE) showChat()
        else if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
