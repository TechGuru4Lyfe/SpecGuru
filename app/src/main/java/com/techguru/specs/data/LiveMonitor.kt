package com.techguru.specs.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit

/** A snapshot of continuously-changing device metrics. */
data class LiveStats(
    val usedRamBytes: Long,
    val totalRamBytes: Long,
    val coreFrequenciesKhz: List<Long?>,
    val batteryPercent: Int,
    val batteryTempC: Float,
    val batteryVoltageMv: Int,
    val uptimeMillis: Long,
) {
    val ramUsedFraction: Float
        get() = if (totalRamBytes > 0) usedRamBytes.toFloat() / totalRamBytes else 0f
}

/**
 * Polls fast-changing metrics on a fixed interval. Expose this as a Flow and
 * collect it lifecycle-aware so polling pauses when the screen is not visible.
 */
class LiveMonitor(private val context: Context) {

    private val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val coreCount = Runtime.getRuntime().availableProcessors()

    fun stream(intervalMillis: Long = 1000L): Flow<LiveStats> = flow {
        while (true) {
            emit(sample())
            delay(intervalMillis)
        }
    }

    private fun sample(): LiveStats {
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return LiveStats(
            usedRamBytes = mi.totalMem - mi.availMem,
            totalRamBytes = mi.totalMem,
            coreFrequenciesKhz = (0 until coreCount).map { readCoreFreqKhz(it) },
            batteryPercent = battery.batteryPercent(),
            batteryTempC = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f,
            batteryVoltageMv = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0,
            uptimeMillis = SystemClock.elapsedRealtime(),
        )
    }

    /** Current frequency for one core, or null if the kernel doesn't expose it. */
    private fun readCoreFreqKhz(core: Int): Long? = runCatching {
        File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
            .readText().trim().toLong()
    }.getOrNull()

    private fun Intent?.batteryPercent(): Int {
        val level = this?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = this?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100 / scale) else -1
    }

    companion object {
        fun formatUptime(ms: Long): String {
            val h = TimeUnit.MILLISECONDS.toHours(ms)
            val m = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
            val s = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
            return "%02d:%02d:%02d".format(h, m, s)
        }
    }
}
