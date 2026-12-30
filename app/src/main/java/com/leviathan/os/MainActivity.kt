package com.leviathan.os

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    private val uiScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        val moonBg = LullabyMoonView(this)
        root.addView(moonBg)

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 80)
        }

        val title = TextView(this).apply {
            text = "LEVIATHAN OS"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Fisch Assistant & Auto-Farm Engine"
            textSize = 14f
            setTextColor(Color.parseColor("#E0AAFF"))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 48)
        }

        val btnOverlay = createGlassButton("1. Permitir Sobreposicao (Bolinha)") {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "Sobreposicao ja permitida!", Toast.LENGTH_SHORT).show()
            }
        }

        val btnAccessibility = createGlassButton("2. Ativar Acessibilidade (Auto-Click)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val btnStartBubble = createGlassButton("3. INICIAR BOLINHA FLUTUANTE") {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Conceda a permissao de sobreposicao primeiro!", Toast.LENGTH_SHORT).show()
                return@createGlassButton
            }
            val svcIntent = Intent(this, FloatingPanelService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svcIntent)
            } else {
                startService(svcIntent)
            }
            Toast.makeText(this, "Bolinha ativada! Abra o Roblox.", Toast.LENGTH_SHORT).show()
        }

        val diagBox = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(32, 32, 32, 32)
            background = GradientDrawable().apply {
                cornerRadius = 28f
                setColor(Color.parseColor("#880D0620"))
                setStroke(2, Color.parseColor("#7B2CBF"))
            }
        }

        val report = SystemDiagnostics.inspectDevice(this)
        diagBox.text = """
            VISTORIA DO SISTEMA
            • Aparelho: ${report.model}
            • Sistema: ${report.androidVersion}
            • Tela: ${report.screenRes}
            • RAM: ${report.ramUsedMb}MB / ${report.ramTotalMb}MB
            • Armazenamento Livre: ${report.storageFreeGb}GB / ${report.storageTotalGb}GB
            • Temperatura: ${report.cpuTempCelsius}°C
            • Ping DNS: Testando...
        """.trimIndent()

        uiScope.launch(Dispatchers.IO) {
            val cfPing = SystemDiagnostics.testDnsPing("1.1.1.1")
            val ggPing = SystemDiagnostics.testDnsPing("8.8.8.8")
            withContext(Dispatchers.Main) {
                diagBox.text = diagBox.text.toString().replace(
                    "• Ping DNS: Testando...",
                    "• Ping Cloudflare (1.1.1.1): ${cfPing}ms | Google (8.8.8.8): ${ggPing}ms"
                )
            }
        }

        content.addView(title)
        content.addView(subtitle)
        content.addView(btnOverlay)
        content.addView(btnAccessibility)
        content.addView(btnStartBubble)
        content.addView(diagBox)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun createGlassButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(Color.parseColor("#99240046"))
                setStroke(3, Color.parseColor("#C77DFF"))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 24) }
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    override fun onDestroy() {
        uiScope.cancel()
        super.onDestroy()
    }
}
