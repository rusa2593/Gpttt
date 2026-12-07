package com.example.chatgptweb

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
            text = "ChatGPT"
            setOnClickListener { showChat() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        nav.addView(Button(this).apply {
            text = "Голосовой помощник"
            setOnClickListener { showVoice() }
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
            text = "Голосовой помощник"
            textSize = 24f
            setTextColor(0xFF202124.toInt())
            gravity = Gravity.CENTER
        })
        voicePanel.addView(TextView(this).apply {
            text = "Нажмите «Слушать» и произнесите команду или вопрос. Помощник распознает русскую речь и ответит голосом."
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
            text = "🎙 Слушать"
            textSize = 18f
            setOnClickListener { startSpeechRecognition() }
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
        showChat()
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
    }

    private fun showVoice() {
        webView.visibility = View.GONE
        voiceScroll.visibility = View.VISIBLE
    }

    private fun startSpeechRecognition() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), microphoneRequestCode)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            answerText.text = "На телефоне не найден сервис распознавания речи. Проверьте приложение Google или установите голосовой сервис."
            speak(answerText.text.toString())
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Говорите по-русски")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, speechRequestCode)
        } catch (_: Exception) {
            answerText.text = "Не удалось запустить распознавание речи."
        }
    }

    @Deprecated("Legacy activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequestCode && resultCode == RESULT_OK) {
            val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = words?.firstOrNull().orEmpty()
            recognizedText.setText(text)
            if (text.isNotBlank()) processCommand(text)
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
            else ->
                "Я распознал: $query. Голосовой ввод работает. Для ответов на любые вопросы нужно подключить отдельный ИИ-сервис. Пока можно сказать: «поиск» и ваш запрос."
        }
        answerText.text = response
        speak(response)
    }

    private fun speak(text: String) {
        if (ttsReady && text.isNotBlank()) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice-answer")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = (tts?.setLanguage(Locale("ru", "RU")) ?: TextToSpeech.LANG_NOT_SUPPORTED) >=
                TextToSpeech.LANG_AVAILABLE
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
