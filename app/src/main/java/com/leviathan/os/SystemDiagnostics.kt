package com.leviathan.os

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

object SystemDiagnostics {

    data class DeviceReport(
        val model: String,
        val androidVersion: String,
        val screenRes: String,
        val ramUsedMb: Long,
        val ramTotalMb: Long,
        val storageFreeGb: Double,
        val storageTotalGb: Double,
        val cpuTempCelsius: Float
    )

    fun inspectDevice(context: Context): DeviceReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalRam = memInfo.totalMem / (1024 * 1024)
        val availRam = memInfo.availMem / (1024 * 1024)
        val usedRam = totalRam - availRam

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorage = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
        val freeStorage = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)

        val metrics = context.resources.displayMetrics
        val screen = "${metrics.widthPixels}x${metrics.heightPixels} (${metrics.densityDpi}dpi)"

        val temp = readCpuOrBatteryTemp(context)

        return DeviceReport(
            model = "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            screenRes = screen,
            ramUsedMb = usedRam,
            ramTotalMb = totalRam,
            storageFreeGb = String.format("%.1f", freeStorage).replace(",", ".").toDouble(),
            storageTotalGb = String.format("%.1f", totalStorage).replace(",", ".").toDouble(),
            cpuTempCelsius = temp
        )
    }

    private fun readCpuOrBatteryTemp(context: Context): Float {
        try {
            for (i in 0..10) {
                val f = File("/sys/class/thermal/thermal_zone$i/temp")
                if (f.exists() && f.canRead()) {
                    val raw = f.readText().trim().toFloatOrNull() ?: continue
                    val celsius = if (raw > 1000) raw / 1000f else raw
                    if (celsius in 20f..110f) return celsius
                }
            }
        } catch (_: Exception) {}

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val battTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return if (battTemp > 0) battTemp / 10f else 35.0f
    }

    fun testDnsPing(host: String, port: Int = 53): Long {
        return try {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 1500)
            }
            System.currentTimeMillis() - start
        } catch (_: Exception) {
            -1L
        }
    }
}
