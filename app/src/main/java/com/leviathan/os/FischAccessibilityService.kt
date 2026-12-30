package com.leviathan.os

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.*

class FischAccessibilityService : AccessibilityService() {

    companion object {
        var instance: FischAccessibilityService? = null
        var isFarming = false
        var selectedRodId = "lullaby"
        var perfectCatchEnabled = true
        var bossEvasionEnabled = true
        var lullabyBuffMonitor = true
        var skipMinigameMode = false
    }

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var farmJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        stopFarming()
    }

    override fun onDestroy() {
        stopFarming()
        instance = null
        serviceScope.cancel()
        super.onDestroy()
    }

    fun startFarming(screenWidth: Int, screenHeight: Int) {
        if (isFarming) return
        isFarming = true

        farmJob = serviceScope.launch {
            // Passo 1: Ocultar HUD pelo botao de camera no topo direito (evita cliques errados)
            hideRobloxHudSafe(screenWidth, screenHeight)
            delay(500)

            while (isActive && isFarming) {
                // Passo 2: Arremesso seguro na zona central
                performTap(screenWidth * 0.50f, screenHeight * 0.45f, 320L)
                delay(1200)

                // Passo 3: Loop de Shake seguro (apenas zona central, longe dos menus e setas da Lullaby)
                repeat(12) {
                    if (!isFarming) return@repeat
                    val safeX = screenWidth * (0.35f + (it % 3) * 0.15f)
                    val safeY = screenHeight * (0.42f + (it % 2) * 0.12f)
                    performTap(safeX, safeY, 45L)
                    delay(280)
                }

                // Passo 4: Controle do Minigame / Perfect Catch / Evasao de Boss
                val reelDuration = if (skipMinigameMode) 900L else 3200L
                val startReel = System.currentTimeMillis()
                while (System.currentTimeMillis() - startReel < reelDuration && isFarming) {
                    val holdTime = when {
                        perfectCatchEnabled -> 140L
                        bossEvasionEnabled -> 95L
                        else -> 120L
                    }
                    performTap(screenWidth * 0.50f, screenHeight * 0.65f, holdTime)
                    delay(110)
                }

                delay(900)
                // Reativa ocultacao do HUD caso o jogo tenha reexibido apos captura
                hideRobloxHudSafe(screenWidth, screenHeight)
                delay(400)
            }
        }
    }

    fun stopFarming() {
        isFarming = false
        farmJob?.cancel()
        farmJob = null
    }

    private suspend fun hideRobloxHudSafe(w: Int, h: Int) {
        // Toca no botao expansor superior direito e depois no icone de camera
        performTap(w * 0.87f, h * 0.08f, 50L)
        delay(220)
        performTap(w * 0.81f, h * 0.08f, 50L)
    }

    fun performTap(x: Float, y: Float, durationMs: Long = 50L) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
