package com.leviathan.os

import android.animation.ObjectAnimator
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.core.app.NotificationCompat
import org.json.JSONObject

class FloatingPanelService : Service() {

    private lateinit var windowManager: WindowManager
    private var rootContainer: FrameLayout? = null
    private var bubbleView: TextView? = null
    private var panelView: LinearLayout? = null
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingUi()
    }

    private fun startForegroundNotification() {
        val channelId = "leviathan_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Leviathan OS Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Leviathan OS Ativo")
            .setContentText("Toque na bolinha flutuante para abrir o painel")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(101, notification)
    }

    private fun createFloatingUi() {
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
        }

        rootContainer = FrameLayout(this)

        // Bolinha Flutuante com visual Lullaby
        bubbleView = TextView(this).apply {
            text = "🌙"
            textSize = 24f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E61C0E36"))
                setStroke(4, Color.parseColor("#C792EA"))
            }
            setPadding(28, 28, 28, 28)
        }

        // Painel Expandido com Abas
        panelView = buildPanelLayout()
        panelView?.visibility = View.GONE

        rootContainer?.addView(bubbleView)
        rootContainer?.addView(panelView)

        setupDragAndClick(bubbleView!!, params)
        windowManager.addView(rootContainer, params)
    }

    private fun setupDragAndClick(target: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        target.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(rootContainer, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = kotlin.math.abs(event.rawX - initialTouchX)
                    val dy = kotlin.math.abs(event.rawY - initialTouchY)
                    if (dx < 12 && dy < 12) {
                        togglePanelAnimation()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun togglePanelAnimation() {
        isExpanded = !isExpanded
        if (isExpanded) {
            ObjectAnimator.ofFloat(bubbleView, "rotation", 0f, 360f).apply {
                duration = 320
                start()
            }
            bubbleView?.visibility = View.GONE
            panelView?.visibility = View.VISIBLE
            panelView?.scaleX = 0.7f
            panelView?.scaleY = 0.7f
            panelView?.animate()
                ?.scaleX(1f)
                ?.scaleY(1f)
                ?.setDuration(260)
                ?.setInterpolator(OvershootInterpolator())
                ?.start()
        } else {
            panelView?.visibility = View.GONE
            bubbleView?.visibility = View.VISIBLE
        }
    }

    private fun buildPanelLayout(): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 36f
                setColor(Color.parseColor("#EB120826"))
                setStroke(3, Color.parseColor("#9D4EDD"))
            }
            setPadding(28, 24, 28, 24)
        }

        // Cabecalho com Minimizar e Fechar Total (desliga captura/servico para economizar bateria)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "LEVIATHAN OS • FISCH"
            setTextColor(Color.parseColor("#E0AAFF"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnMin = Button(this).apply {
            text = "—"
            setOnClickListener { togglePanelAnimation() }
        }
        val btnClose = Button(this).apply {
            text = "✕"
            setOnClickListener {
                FischAccessibilityService.instance?.stopFarming()
                stopSelf()
            }
        }
        header.addView(title)
        header.addView(btnMin)
        header.addView(btnClose)
        container.addView(header)

        // Conteudo dinamico das abas
        val contentBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 16, 0, 16)
        }

        // Barra de Abas
        val tabBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tabs = listOf("Farm", "Varas", "Guias", "Extra")
        tabs.forEach { tabName ->
            val tabBtn = Button(this).apply {
                text = tabName
                textSize = 11f
                setOnClickListener { renderTabContent(tabName, contentBox) }
            }
            tabBar.addView(tabBtn)
        }
        container.addView(tabBar)
        container.addView(contentBox)

        renderTabContent("Farm", contentBox)
        return container
    }

    private fun renderTabContent(tab: String, box: LinearLayout) {
        box.removeAllViews()
        val metrics = resources.displayMetrics

        when (tab) {
            "Farm" -> {
                val statusTxt = TextView(this).apply {
                    text = if (FischAccessibilityService.isFarming) "Status: FARMANDO AFK" else "Status: Parado"
                    setTextColor(Color.WHITE)
                }
                val btnToggleFarm = Button(this).apply {
                    text = if (FischAccessibilityService.isFarming) "PARAR AUTO-FARM" else "INICIAR AUTO-FARM"
                    setOnClickListener {
                        val svc = FischAccessibilityService.instance
                        if (svc == null) {
                            Toast.makeText(context, "Ative a Acessibilidade primeiro!", Toast.LENGTH_SHORT).show()
                        } else if (FischAccessibilityService.isFarming) {
                            svc.stopFarming()
                            text = "INICIAR AUTO-FARM"
                            statusTxt.text = "Status: Parado"
                        } else {
                            svc.startFarming(metrics.widthPixels, metrics.heightPixels)
                            text = "PARAR AUTO-FARM"
                            statusTxt.text = "Status: FARMANDO AFK"
                        }
                    }
                }
                val swPerfect = Switch(this).apply {
                    text = "Perfect Catch"
                    setTextColor(Color.WHITE)
                    isChecked = FischAccessibilityService.perfectCatchEnabled
                    setOnCheckedChangeListener { _, isChecked -> FischAccessibilityService.perfectCatchEnabled = isChecked }
                }
                val swBoss = Switch(this).apply {
                    text = "Modo Boss / Evasao Ataques"
                    setTextColor(Color.WHITE)
                    isChecked = FischAccessibilityService.bossEvasionEnabled
                    setOnCheckedChangeListener { _, isChecked -> FischAccessibilityService.bossEvasionEnabled = isChecked }
                }
                val swLullaby = Switch(this).apply {
                    text = "Monitor Maestria Lullaby (3m)"
                    setTextColor(Color.WHITE)
                    isChecked = FischAccessibilityService.lullabyBuffMonitor
                    setOnCheckedChangeListener { _, isChecked -> FischAccessibilityService.lullabyBuffMonitor = isChecked }
                }
                box.addView(statusTxt)
                box.addView(btnToggleFarm)
                box.addView(swPerfect)
                box.addView(swBoss)
                box.addView(swLullaby)
            }
            "Varas" -> {
                val jsonStr = assets.open("data/rods.json").bufferedReader().use { it.readText() }
                val rods = JSONObject(jsonStr).getJSONArray("rods")
                for (i in 0 until rods.length()) {
                    val r = rods.getJSONObject(i)
                    val tv = TextView(this).apply {
                        text = "• ${r.getString("name")} | Lure: ${r.getInt("lureSpeed")}% | Luck: ${r.getInt("luck")}%
  Melhores Enchants: ${r.getJSONArray("bestEnchants")}"
                        setTextColor(Color.parseColor("#E0AAFF"))
                        textSize = 12f
                        setPadding(0, 8, 0, 8)
                    }
                    box.addView(tv)
                }
            }
            "Guias" -> {
                val jsonStr = assets.open("data/bestiary_guides.json").bufferedReader().use { it.readText() }
                val guides = JSONObject(jsonStr).getJSONArray("guides")
                for (i in 0 until guides.length()) {
                    val g = guides.getJSONObject(i)
                    val tv = TextView(this).apply {
                        text = "📌 ${g.getString("title")}
${g.getJSONArray("steps").join("
").replace(""", "")}"
                        setTextColor(Color.WHITE)
                        textSize = 11f
                        setPadding(0, 8, 0, 8)
                    }
                    box.addView(tv)
                }
            }
            "Extra" -> {
                val info = TextView(this).apply {
                    text = "Multitarefa: Use a Tela Dividida / Janela Pop-up do Android para abrir YouTube ou Tomato acima do jogo sem pausar o toque."
                    setTextColor(Color.LTGRAY)
                    textSize = 12f
                }
                val btnSplit = Button(this).apply {
                    text = "Abrir Configs / Tela Dividida"
                    setOnClickListener {
                        val intent = packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                        if (intent != null) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                            startActivity(intent)
                        } else {
                            Toast.makeText(context, "Abra o YouTube/Tomato em Janela Pop-up pelo menu Recentes", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                box.addView(info)
                box.addView(btnSplit)
            }
        }
    }

    override fun onDestroy() {
        rootContainer?.let { windowManager.removeView(it) }
        super.onDestroy()
    }
}
