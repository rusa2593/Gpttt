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
import android.widget.FrameLayout
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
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
    private lateinit var root: SwipeFrameLayout
    private lateinit var menuDrawer: LinearLayout
    private var menuOpen = false
    private lateinit var voicePanel: LinearLayout
    private lateinit var voiceScroll: LinearLayout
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
        // UNIVERSE native interface is the app's primary experience.
        // Final visual pass: neon control surfaces and animated orbital core.
    }

    private lateinit var messagesContainer: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var micButton: Button
    private lateinit var messagesScroll: ScrollView
    private lateinit var voiceOrb: VoiceOrbView

    private fun buildInterface() {
        root = SwipeFrameLayout(this).apply {
            background = roundedSurface(intArrayOf(0xFF050B18.toInt(), 0xFF0B1830.toInt(), 0xFF071020.toInt()), 0, 0, 0)
            onHorizontalSwipe = {
                // A horizontal page gesture toggles between Home and the full-screen Modules page.
                if (!menuOpen) openMenuDrawer() else closeMenuDrawer()
            }
        }
        voicePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(9), dp(4), dp(12))
        }
        header.addView(TextView(this).apply {
            text = "U N I V E R S E"
            textSize = 30f
            letterSpacing = 0.38f
            gravity = Gravity.CENTER
            setTextColor(0xFFEAF4FF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        header.addView(TextView(this).apply {
            text = "YOUR PERSONAL INTELLIGENCE SYSTEM"
            textSize = 10f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFF79BDF5.toInt())
            setPadding(0, 3, 0, 0)
        })
        val deviceLine = TextView(this).apply {
            text = "UNIVERSE NEURAL SYSTEM  /  CORE NODE 01"
            textSize = 9f
            gravity = Gravity.CENTER
            setTextColor(0xFF829ABB.toInt())
            setPadding(0, 9, 0, 0)
        }
        header.addView(deviceLine)
        voicePanel.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(10))
        }
        voiceOrb = VoiceOrbView(this)
        hero.addView(voiceOrb, LinearLayout.LayoutParams(dp(272), dp(272)))
        hero.addView(TextView(this).apply {
            text = "✧  QUANTUM NEURAL CORE  ✧"
            textSize = 11f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFF91BCEB.toInt())
            setPadding(0, 2, 0, 0)
        })
        voicePanel.addView(hero)

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = roundedSurface(intArrayOf(0xFF162B49.toInt(), 0xFF10213A.toInt()), 0xFF315D8A.toInt(), dp(18), dp(1))
        }
        statusText = TextView(this).apply {
            text = "NEURAL CORE  •  READY"
            textSize = 13f
            setTextColor(0xFFBBD3F7.toInt())
        }
        statusCard.addView(TextView(this).apply {
            text = "◉"
            textSize = 18f
            setTextColor(0xFF69B7FF.toInt())
            setPadding(0, 0, 10, 0)
        })
        statusCard.addView(statusText)
        voicePanel.addView(statusCard)

        val deviceCards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, dp(5))
        }
        fun deviceCard(label: String, state: String, active: Boolean): TextView =
            TextView(this).apply {
                text = (if (active) "● " else "○ ") + label + "\n" + state
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(if (active) 0xFF69DDAA.toInt() else 0xFF91A4C2.toInt())
                setPadding(dp(5), dp(11), dp(5), dp(11))
                background = roundedSurface(intArrayOf(0xFF172B48.toInt(), 0xFF101C31.toInt()), 0xFF263F61.toInt(), dp(14), dp(1))
            }
        deviceCards.addView(deviceCard("ТЕЛЕФОН", "Активен", true), LinearLayout.LayoutParams(0, dp(48), 1f))
        deviceCards.addView(deviceCard("КОМПЬЮТЕР", "Не подключён", false), LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(5) })
        deviceCards.addView(deviceCard("СЕРВЕР", "Не проверен", false), LinearLayout.LayoutParams(0, dp(48), 1f).apply { leftMargin = dp(5) })
        voicePanel.addView(deviceCards)

        val quickActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(6))
        }
        val menuButton = Button(this).apply {
            text = "☰  МОДУЛИ  ·  СВАЙП В СТОРОНУ"
            isAllCaps = false
            textSize = 11f
            setTextColor(0xFFBFE4FF.toInt())
            background = roundedSurface(intArrayOf(0xFF1B3A61.toInt(), 0xFF122844.toInt()), 0xFF3B6593.toInt(), dp(14), dp(1))
            setOnClickListener { openMenuDrawer() }
        }
        val settingsButton = Button(this).apply {
            text = "🔑  НАСТРОИТЬ ИИ / API-КЛЮЧ"
            isAllCaps = false
            textSize = 11f
            setTextColor(0xFFBFE4FF.toInt())
            background = roundedSurface(intArrayOf(0xFF164C65.toInt(), 0xFF12364F.toInt()), 0xFF3A9CB4.toInt(), dp(14), dp(1))
            setOnClickListener { configureAi() }
        }
        quickActions.addView(menuButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        quickActions.addView(settingsButton, LinearLayout.LayoutParams(0, dp(42), 1f).apply { leftMargin = dp(8) })
        voicePanel.addView(quickActions)

        messagesScroll = ScrollView(this).apply {
            isFillViewport = true
            setClipToPadding(false)
            setPadding(0, 12, 0, 12)
        }
        messagesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2, 4, 2, 12)
        }
        messagesScroll.addView(messagesContainer)
        voicePanel.addView(messagesScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        answerText = TextView(this).apply {
            text = ""
            textSize = 1f
            visibility = View.GONE
        }
        voicePanel.addView(answerText)

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(7), dp(7), dp(7))
            background = roundedSurface(intArrayOf(0xFF172A45.toInt(), 0xFF101D31.toInt()), 0xFF294766.toInt(), dp(18), dp(1))
        }
        recognizedText = EditText(this).apply {
            hint = "Напиши сообщение…"
            textSize = 15f
            setTextColor(0xFFF0F5FF.toInt())
            setHintTextColor(0xFF8294B2.toInt())
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setBackgroundColor(0x00000000)
            setPadding(8, 8, 8, 8)
        }
        composer.addView(recognizedText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val sendButton = Button(this).apply {
            text = "➤"
            textSize = 18f
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            background = roundedSurface(intArrayOf(0xFF3D91E8.toInt(), 0xFF245DB2.toInt()), 0xFF78BFFF.toInt(), dp(13), dp(1))
            setOnClickListener {
                val message = recognizedText.text.toString()
                recognizedText.setText("")
                processCommand(message)
            }
        }
        composer.addView(sendButton)
        voicePanel.addView(composer)

        micButton = Button(this).apply {
            text = "◉  АКТИВИРОВАТЬ ГОЛОСОВОЙ РЕЖИМ"
            textSize = 14f
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 12, 12, 12)
            background = roundedSurface(intArrayOf(0xFF2878C8.toInt(), 0xFF174A8A.toInt()), 0xFF6BCBFF.toInt(), dp(18), dp(1))
            setOnClickListener { if (handsFreeActive) stopHandsFree() else startSpeechRecognition() }
        }
        val micRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 2)
        }
        micRow.addView(micButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        micRow.addView(TextView(this).apply {
            text = "Говори свободно — помощник ответит голосом"
            textSize = 11f
            setTextColor(0xFF8294B2.toInt())
            setPadding(0, 6, 0, 0)
        })
        voicePanel.addView(micRow)

        voiceScroll = voicePanel
        root.addView(voiceScroll, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        menuDrawer = buildMenuDrawer()
        val pageWidth = resources.displayMetrics.widthPixels
        menuDrawer.translationX = pageWidth.toFloat()
        menuDrawer.visibility = View.GONE
        root.addView(menuDrawer, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
        appendMessage("assistant", "UNIVERSE готова к работе. Я могу общаться голосом и текстом. Подключение компьютера и сервера пока не настроено.")
        showVoice()
    }

    private fun buildMenuDrawer(): LinearLayout {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedSurface(
                intArrayOf(0xFF050B18.toInt(), 0xFF0B1B34.toInt(), 0xFF071020.toInt()),
                0, 0, 0
            )
            setPadding(dp(20), dp(34), dp(20), dp(22))
        }
        page.addView(TextView(this).apply {
            text = "U N I V E R S E"
            textSize = 28f
            letterSpacing = 0.26f
            gravity = Gravity.CENTER
            setTextColor(0xFFF0F8FF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        page.addView(TextView(this).apply {
            text = "SYSTEM MODULES  /  NAVIGATION"
            textSize = 10f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFF73C5FF.toInt())
            setPadding(0, dp(8), 0, dp(8))
        })
        page.addView(TextView(this).apply {
            text = "Выбери модуль системы"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(0xFFB7CDE8.toInt())
            setPadding(0, 0, 0, dp(22))
        })
        val list = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val entries = listOf(
            "⌂" to "Главная",
            "▤" to "Центр задач",
            "▣" to "Устройства и ПК",
            "▧" to "Файлы",
            "◈" to "Память и проекты",
            "◎" to "Интернет и поиск",
            "⚒" to "Инструменты",
            "◷" to "Активность",
            "♧" to "Уведомления",
            "⚿" to "Безопасность",
            "⚙" to "Настройки ИИ / API",
            "ⓘ" to "О UNIVERSE"
        )
        entries.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            pair.forEach { entry ->
                val index = entries.indexOf(entry)
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(19), dp(8), dp(19))
                    background = roundedSurface(
                        intArrayOf(0xFF162E4D.toInt(), 0xFF0D1D33.toInt()),
                        0xFF315D88.toInt(), dp(19), dp(1)
                    )
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        closeMenuDrawer()
                        when (index) {
                            0 -> { setAssistantStatus("Готов к разговору"); voiceScroll.visibility = View.VISIBLE }
                            1 -> showSection("ЦЕНТР ЗАДАЧ", "Поручения и очередь выполнения", "Сервер задач пока не подключён. Здесь появятся активные, ожидающие и завершённые задачи.")
                            2 -> showSection("УСТРОЙСТВА", "Телефон • активен\\nПК Windows 10 • не подключён\\nСервер • не настроен", "После установки Windows-агента здесь появятся состояние соединения, ИИ-управление и удалённый рабочий стол.")
                            3 -> showSection("ФАЙЛЫ", "Единое пространство файлов", "Удалённый доступ к файлам будет доступен после настройки защищённого соединения.")
                            4 -> showSection("ПАМЯТЬ И ПРОЕКТЫ", "Контекст и рабочие пространства", "Общая память и синхронизация проектов ещё не подключены.")
                            5 -> showSection("ИНТЕРНЕТ И ПОИСК", "Поиск и источники", "Расширенный браузерный поиск будет добавлен отдельно.")
                            6 -> showSection("ИНСТРУМЕНТЫ", "Возможности системы", "Инструменты управления ПК появятся после подключения Windows-агента.")
                            7 -> showSection("АКТИВНОСТЬ", "Журнал событий", "Журнал удалённых задач пока пуст: агенты ещё не подключены.")
                            8 -> showSection("УВЕДОМЛЕНИЯ", "Результаты и важные события", "Системные уведомления ещё не настроены.")
                            9 -> showSection("БЕЗОПАСНОСТЬ", "Доступ и подтверждения", "Защита удалённых действий и подтверждения опасных операций будут реализованы при подключении устройств.")
                            10 -> configureAi()
                            11 -> showSection("UNIVERSE", "YOUR PERSONAL INTELLIGENCE SYSTEM", "Android-оболочка персональной интеллектуальной системы.")
                        }
                    }
                }
                tile.addView(TextView(this).apply {
                    text = entry.first
                    textSize = 29f
                    gravity = Gravity.CENTER
                    setTextColor(0xFF83D5FF.toInt())
                    setPadding(0, 0, 0, dp(9))
                })
                tile.addView(TextView(this).apply {
                    text = entry.second
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setTextColor(0xFFE2F0FF.toInt())
                })
                row.addView(tile, LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    if (row.childCount > 0) leftMargin = dp(10)
                })
            }
            if (pair.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, dp(112), 1f).apply { leftMargin = dp(10) })
            grid.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            })
        }
        list.addView(grid)
        page.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        page.addView(TextView(this).apply {
            text = "← / →  СВАЙП ДЛЯ ВОЗВРАТА НА ГЛАВНЫЙ ЭКРАН"
            textSize = 9f
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setTextColor(0xFF78A5D1.toInt())
            setPadding(0, dp(16), 0, 0)
        })
        return page
    }

    private fun openMenuDrawer() {
        if (menuOpen || !::menuDrawer.isInitialized) return
        menuOpen = true
        val width = root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        menuDrawer.visibility = View.VISIBLE
        menuDrawer.translationX = width.toFloat()
        voiceScroll.animate().translationX(-width.toFloat()).setDuration(300)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        menuDrawer.animate().translationX(0f).setDuration(300)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }

    private fun closeMenuDrawer() {
        if (!menuOpen || !::menuDrawer.isInitialized) return
        menuOpen = false
        val width = root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        menuDrawer.animate().translationX(width.toFloat()).setDuration(280)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).withEndAction {
                if (!menuOpen) menuDrawer.visibility = View.GONE
            }.start()
        voiceScroll.animate().translationX(0f).setDuration(280)
            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }

    private fun showSection(title: String, subtitle: String, details: String) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        content.addView(TextView(this).apply {
            text = subtitle
            textSize = 14f
            setTextColor(0xFF9CCBFA.toInt())
            setPadding(0, 0, 0, dp(12))
        })
        content.addView(TextView(this).apply {
            text = details
            textSize = 14f
            setTextColor(0xFFE2ECFA.toInt())
            setLineSpacing(dp(3).toFloat(), 1f)
        })
        android.app.AlertDialog.Builder(this)
            .setTitle("UNIVERSE  •  $title")
            .setView(content)
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun showInfo(title: String, message: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun appendMessage(role: String, message: String) {
        if (!::messagesContainer.isInitialized || message.isBlank()) return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (role == "user") Gravity.END else Gravity.START
            setPadding(0, 5, 0, 5)
        }
        val label = TextView(this).apply {
            text = if (role == "user") "ТЫ" else "✦ ИИ-ПОМОЩНИК"
            textSize = 10f
            setTextColor(if (role == "user") 0xFF7FAFFF.toInt() else 0xFF79D9D0.toInt())
            setPadding(8, 0, 8, 4)
        }
        val bubble = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(0xFFEAF1FF.toInt())
            setPadding(14, 11, 14, 11)
            maxWidth = (resources.displayMetrics.widthPixels * 0.82f).toInt()
            background = roundedSurface(
                if (role == "user") intArrayOf(0xFF24558A.toInt(), 0xFF193C68.toInt())
                else intArrayOf(0xFF1B3452.toInt(), 0xFF14253D.toInt()),
                if (role == "user") 0xFF4E91D0.toInt() else 0xFF315477.toInt(),
                dp(16), dp(1)
            )
        }
        row.addView(label)
        row.addView(bubble)
        messagesContainer.addView(row)
        messagesScroll.post { messagesScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun setAssistantStatus(message: String) {
        if (::statusText.isInitialized) statusText.text = message
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedSurface(
        colors: IntArray,
        strokeColor: Int,
        radiusPx: Int,
        strokeWidth: Int
    ): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        colors
    ).apply {
        cornerRadius = radiusPx.toFloat()
        if (strokeWidth > 0) setStroke(strokeWidth, strokeColor)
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
        // Legacy navigation target retained for compatibility; the Jarvis screen is now the only screen.
        showVoice()
    }

    private fun showVoice() {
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
            setAssistantStatus("Не найден сервис распознавания речи. Проверь Google.")
            return
        }
        handsFreeActive = true
        setAssistantStatus("Слушаю тебя…")
        if (::voiceOrb.isInitialized) voiceOrb.setListening(true)
        micButton.text = "■  ОСТАНОВИТЬ ПРОСЛУШИВАНИЕ"
        createSpeechRecognizer()
        beginListening()
    }

    private fun stopHandsFree() {
        handsFreeActive = false
        if (::micButton.isInitialized) micButton.text = "🎙  НАЧАТЬ ГОЛОСОВОЙ ДИАЛОГ"
        setAssistantStatus("Прослушивание остановлено")
        if (::voiceOrb.isInitialized) voiceOrb.setListening(false)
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
                    runOnUiThread { if (handsFreeActive) setAssistantStatus("Слушаю тебя…") }
                }
                override fun onBeginningOfSpeech() { }
                override fun onRmsChanged(rmsdB: Float) {
                    if (::voiceOrb.isInitialized) voiceOrb.setLevel(rmsdB)
                }
                override fun onBufferReceived(buffer: ByteArray?) { }
                override fun onEndOfSpeech() { recognitionInProgress = false }
                override fun onError(error: Int) {
                    recognitionInProgress = false
                    val reason = when (error) {
                        1 -> "тайм-аут сети"
                        2 -> "нет соединения с сервисом распознавания"
                        3 -> "ошибка записи звука"
                        4 -> "ошибка сервера распознавания"
                        5 -> "ошибка аудиосервиса"
                        6 -> "не обнаружена речь"
                        7 -> "не удалось разобрать слова"
                        8 -> "сервис распознавания занят"
                        9 -> "нет разрешения на микрофон"
                        10 -> "слишком много запросов"
                        11 -> "сервис распознавания отключился"
                        12 -> "русский языковой пакет недоступен"
                        13 -> "русский язык не поддерживается сервисом"
                        else -> "неизвестная ошибка ($error)"
                    }
                    if (handsFreeActive && voiceScroll.visibility == View.VISIBLE) {
                        setAssistantStatus("Распознавание: $reason. Повторяю…")
                        if (error == 9) {
                            stopHandsFree()
                            setAssistantStatus("Нет доступа к микрофону. Разреши его в настройках Android.")
                        } else {
                            speechHandler.postDelayed({
                                if (handsFreeActive && (error == 5 || error == 11)) createSpeechRecognizer()
                                beginListening()
                            }, if (error == 6 || error == 7) 500L else 1400L)
                        }
                    }
                }
                override fun onResults(results: Bundle?) {
                    recognitionInProgress = false
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                    if (text.isNotBlank() && handsFreeActive) {
                        recognizedText.setText(text)
                        setAssistantStatus("Речь распознана. Отправляю запрос…")
                        processCommand(text)
                    } else if (handsFreeActive) {
                        setAssistantStatus("Не удалось разобрать фразу. Слушаю снова…")
                        speechHandler.postDelayed({ beginListening() }, 500)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank() && handsFreeActive) {
                        recognizedText.setText(partial)
                        setAssistantStatus("Слышу: $partial")
                    }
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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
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
        if (query.isBlank()) return
        appendMessage("user", query)
        setAssistantStatus("Обрабатываю сообщение…")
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
            appendMessage("assistant", response)
            setAssistantStatus("Отвечаю голосом…")
            if (::voiceOrb.isInitialized) voiceOrb.setSpeaking(true)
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
            .setTitle("НАСТРОЙКА ИСКУССТВЕННОГО ИНТЕЛЛЕКТА")
            .setMessage("Вставьте API-ключ Groq. Получить его можно на console.groq.com. Ключ сохраняется на этом телефоне. Не публикуйте его в GitHub и не отправляйте другим людям.")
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
            .setNeutralButton("Удалить ключ") { _, _ ->
                getSharedPreferences("voice_ai", MODE_PRIVATE).edit().remove("groq_api_key").apply()
                answerText.text = "API-ключ удалён. Для свободного диалога добавьте новый ключ."
                setAssistantStatus("ИИ не подключён")
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun askGroq(question: String) {
        val key = getSharedPreferences("voice_ai", MODE_PRIVATE).getString("groq_api_key", "").orEmpty()
        if (key.isBlank()) {
            val message = "Чтобы включить свободный диалог с ИИ, откройте меню и выберите «Настройки», затем добавьте API-ключ Groq."
            appendMessage("assistant", message)
            setAssistantStatus("Нужна настройка ИИ")
            answerText.text = message
            speak(message)
            return
        }
        setAssistantStatus("ИИ обрабатывает запрос…")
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
                runOnUiThread {
                    appendMessage("assistant", answer)
                    setAssistantStatus("Ответ готов")
                    answerText.text = answer
                    if (::voiceOrb.isInitialized) voiceOrb.setSpeaking(true)
                    speak(answer)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    val errorMessage = "Не удалось связаться с ИИ. Проверь интернет и API-ключ. Подробности: ${e.localizedMessage ?: "ошибка сети"}"
                    appendMessage("assistant", errorMessage)
                    setAssistantStatus("Не удалось получить ответ")
                    answerText.text = errorMessage
                    speak(errorMessage)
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
                    if (::voiceOrb.isInitialized) voiceOrb.setSpeaking(false)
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
        if (menuOpen) closeMenuDrawer()
        else if (handsFreeActive) stopHandsFree()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}


private class SwipeFrameLayout(context: android.content.Context) : FrameLayout(context) {
    var onHorizontalSwipe: ((Int) -> Unit)? = null
    private var startX = 0f
    private var startY = 0f
    private var trackingSwipe = false

    override fun onInterceptTouchEvent(event: android.view.MotionEvent): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                trackingSwipe = true
                return false
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!trackingSwipe) return false
                val dx = event.x - startX
                val dy = event.y - startY
                if (kotlin.math.abs(dx) > dp(34) && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.25f) {
                    return true
                }
            }
            android.view.MotionEvent.ACTION_CANCEL -> trackingSwipe = false
        }
        return false
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                trackingSwipe = true
                return true
            }
            android.view.MotionEvent.ACTION_UP -> {
                if (trackingSwipe) {
                    val dx = event.x - startX
                    val dy = event.y - startY
                    if (kotlin.math.abs(dx) > dp(64) && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f) {
                        onHorizontalSwipe?.invoke(if (dx > 0) 1 else -1)
                    }
                }
                trackingSwipe = false
                performClick()
                return true
            }
            android.view.MotionEvent.ACTION_CANCEL -> {
                trackingSwipe = false
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

private class VoiceOrbView(context: android.content.Context) : View(context) {
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f }
    private val wave = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3.2f; strokeCap = Paint.Cap.ROUND }
    private val mic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 5f; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND; color = 0xFFEAF6FF.toInt()
    }
    private var listening = false
    private var speaking = false
    private var level = 0f
    private var phase = 0f
    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 2400; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
        start()
    }
    fun setListening(value: Boolean) { listening = value; if (!value) level = 0f; invalidate() }
    fun setSpeaking(value: Boolean) { speaking = value; invalidate() }
    fun setLevel(value: Float) { level = ((value + 2f) / 12f).coerceIn(0f, 1f); invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val base = minOf(width, height) * 0.31f
        val active = listening || speaking
        val breathe = 1f + (if (active) 0.075f else 0.035f) *
            kotlin.math.sin(phase.toDouble()).toFloat()

        // Ambient halo and the luminous planetary core.
        glow.style = Paint.Style.FILL
        glow.color = 0x553A9BFF
        glow.setShadowLayer(base * 0.8f, 0f, 0f, if (active) 0xFF42BFFF.toInt() else 0xAA2568D8.toInt())
        canvas.drawCircle(cx, cy, base * 1.24f * breathe, glow)
        glow.clearShadowLayer()
        glow.shader = android.graphics.RadialGradient(
            cx - base * 0.22f, cy - base * 0.28f, base * 1.48f,
            intArrayOf(0xFFB8F2FF.toInt(), 0xFF398DDF.toInt(), 0xFF123B72.toInt(), 0xFF06152D.toInt()),
            floatArrayOf(0f, 0.26f, 0.68f, 1f), android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, base * 0.72f * breathe, glow)
        glow.shader = null

        // Three animated orbital paths, like a miniature holographic universe.
        for (index in 0..2) {
            val orbitRadius = base * (1.13f + index * 0.19f)
            ring.color = when (index) {
                0 -> if (active) 0xE0B8F4FF.toInt() else 0xA080C9F0.toInt()
                1 -> 0x9075B9F0.toInt()
                else -> 0x7061A4D8.toInt()
            }
            ring.strokeWidth = (if (index == 0) 2.2f else 1.5f) * resources.displayMetrics.density
            canvas.save()
            canvas.rotate(phase * (if (index == 1) -48f else 36f) + index * 57f, cx, cy)
            val oval = RectF(
                cx - orbitRadius * 1.22f, cy - orbitRadius * 0.43f,
                cx + orbitRadius * 1.22f, cy + orbitRadius * 0.43f
            )
            canvas.drawOval(oval, ring)
            glow.color = if (active) 0xFFF0FDFF.toInt() else 0xFF83D5FF.toInt()
            glow.setShadowLayer(10f * resources.displayMetrics.density, 0f, 0f, 0xFF59C7FF.toInt())
            canvas.drawCircle(cx + orbitRadius * 1.12f, cy, 4f * resources.displayMetrics.density, glow)
            canvas.restore()
            glow.clearShadowLayer()
        }

        // A visible spherical nucleus, not a microphone glyph.
        val sphere = base * 0.60f * breathe
        glow.color = 0xB84BBFFF.toInt()
        glow.setShadowLayer(base * 0.45f, 0f, 0f, 0xFF55C7FF.toInt())
        canvas.drawCircle(cx, cy, sphere * 1.16f, glow)
        glow.clearShadowLayer()
        glow.shader = android.graphics.RadialGradient(
            cx - sphere * 0.34f, cy - sphere * 0.38f, sphere * 1.48f,
            intArrayOf(0xFFF7FEFF.toInt(), 0xFF91E5FF.toInt(), 0xFF367FD0.toInt(), 0xFF0A2450.toInt()),
            floatArrayOf(0f, 0.22f, 0.58f, 1f), android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, sphere, glow)
        glow.shader = null

        // Curved latitude/longitude traces create the holographic sphere effect.
        ring.color = 0xA9E1F9FF.toInt()
        ring.strokeWidth = 1.1f * resources.displayMetrics.density
        val latitude = RectF(cx - sphere * 0.88f, cy - sphere * 0.30f, cx + sphere * 0.88f, cy + sphere * 0.30f)
        canvas.drawOval(latitude, ring)
        canvas.save()
        canvas.rotate(phase * 42f, cx, cy)
        val meridian = RectF(cx - sphere * 0.36f, cy - sphere, cx + sphere * 0.36f, cy + sphere)
        canvas.drawOval(meridian, ring)
        canvas.restore()

        // Voice activity becomes a moving luminous signal around the core.
        wave.color = if (speaking) 0xFFF2FCFF.toInt() else 0xFF77D5FF.toInt()
        wave.strokeWidth = 2.4f * resources.displayMetrics.density
        val signal = Path()
        val signalSpan = base * 1.72f
        for (step in 0..64) {
            val x = cx - signalSpan / 2f + signalSpan * step / 64f
            val envelope = kotlin.math.sin(Math.PI * step / 64.0).toFloat()
            val amplitude = (if (active) 4f + level * 18f else 2.5f) * envelope
            val y = cy + kotlin.math.sin((step * 0.34f + phase * 2.2f).toDouble()).toFloat() * amplitude
            if (step == 0) signal.moveTo(x, y) else signal.lineTo(x, y)
        }
        canvas.drawPath(signal, wave)
        postInvalidateDelayed(32)
    }
}
