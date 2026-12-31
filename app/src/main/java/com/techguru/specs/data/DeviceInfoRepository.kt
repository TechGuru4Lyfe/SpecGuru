package com.techguru.specs.data

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File

/**
 * Reads device specifications straight from the Android platform APIs.
 *
 * Everything here is read-only and needs no special permissions. This is the
 * single source of truth for the UI — screens just render what this returns.
 */
class DeviceInfoRepository(private val context: Context) {

    fun section(category: SpecCategory): SpecSection = when (category) {
        SpecCategory.OVERVIEW -> overview()
        // LIVE is rendered by LiveScreen (continuous updates), not as a static section.
        SpecCategory.LIVE -> SpecSection("Canlı", emptyList())
        SpecCategory.SOC -> soc()
        SpecCategory.MEMORY -> memory()
        SpecCategory.DISPLAY -> display()
        SpecCategory.SENSORS -> sensors()
        SpecCategory.CAMERA -> camera()
        SpecCategory.SYSTEM -> system()
    }

    private fun overview() = SpecSection(
        title = "Genel Bakış",
        items = listOf(
            SpecItem("Model", Build.MODEL),
            SpecItem("Üretici", Build.MANUFACTURER),
            SpecItem("Cihaz", Build.DEVICE),
            SpecItem("Ürün", Build.PRODUCT),
            SpecItem("Android sürümü", Build.VERSION.RELEASE),
            SpecItem("API seviyesi", Build.VERSION.SDK_INT.toString()),
        ),
    )

    private fun soc() = SpecSection(
        title = "İşlemci (SoC)",
        items = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(SpecItem("Üretici", Build.SOC_MANUFACTURER))
                add(SpecItem("Model", Build.SOC_MODEL))
            }
            add(SpecItem("Çekirdek sayısı", Runtime.getRuntime().availableProcessors().toString()))
            add(SpecItem("Desteklenen ABI'lar", Build.SUPPORTED_ABIS.joinToString(", ")))
            add(SpecItem("64-bit ABI'lar", Build.SUPPORTED_64_BIT_ABIS.joinToString(", ").ifEmpty { "—" }))
        },
    )

    private fun memory(): SpecSection {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val internal = StatFs(Environment.getDataDirectory().path)
        val totalStorage = internal.blockCountLong * internal.blockSizeLong
        val freeStorage = internal.availableBlocksLong * internal.blockSizeLong
        return SpecSection(
            title = "Bellek",
            items = listOf(
                SpecItem("Toplam RAM", formatBytes(mi.totalMem)),
                SpecItem("Kullanılabilir RAM", formatBytes(mi.availMem)),
                SpecItem("Düşük bellek eşiği", formatBytes(mi.threshold)),
                SpecItem("Dahili depolama", formatBytes(totalStorage)),
                SpecItem("Boş depolama", formatBytes(freeStorage)),
            ),
        )
    }

    @Suppress("DEPRECATION")
    private fun display(): SpecSection {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(metrics)
        val refreshRate = wm.defaultDisplay.refreshRate
        return SpecSection(
            title = "Ekran",
            items = listOf(
                SpecItem("Çözünürlük", "${metrics.widthPixels} × ${metrics.heightPixels} px"),
                SpecItem("Yoğunluk", "${metrics.densityDpi} dpi (${metrics.density}x)"),
                SpecItem("Yenileme hızı", "%.0f Hz".format(refreshRate)),
            ),
        )
    }

    private fun sensors(): SpecSection {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val all = sm.getSensorList(Sensor.TYPE_ALL)
        return SpecSection(
            title = "Sensörler (${all.size})",
            items = all.map { SpecItem(it.name, it.vendor) },
        )
    }

    private fun camera(): SpecSection {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val items = buildList {
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val facing = when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "Ön"
                    CameraCharacteristics.LENS_FACING_BACK -> "Arka"
                    else -> "Harici"
                }
                val focal = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.joinToString(", ") { "%.1fmm".format(it) } ?: "—"
                add(SpecItem("Kamera $id ($facing)", "Odak: $focal"))
            }
        }
        return SpecSection("Kamera", items.ifEmpty { listOf(SpecItem("Kamera", "Bulunamadı")) })
    }

    private fun system(): SpecSection {
        val pm = context.packageManager
        val hasTreble = File("/system/bin/vndservicemanager").exists() ||
            File("/dev/vndbinder").exists()
        return SpecSection(
            title = "Sistem",
            items = listOf(
                SpecItem("Güvenlik yaması", Build.VERSION.SECURITY_PATCH),
                SpecItem("Derleme numarası", Build.DISPLAY),
                SpecItem("Bootloader", Build.BOOTLOADER),
                SpecItem("Çekirdek (kernel)", System.getProperty("os.version") ?: "—"),
                SpecItem("Treble (VNDK)", if (hasTreble) "Var" else "Yok / belirsiz"),
                SpecItem("Vulkan 1.1", pm.boolFeature("android.hardware.vulkan.version")),
            ),
        )
    }

    private fun PackageManager.boolFeature(name: String): String =
        if (hasSystemFeature(name)) "Var" else "Yok"

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var i = 0
        while (value >= 1024 && i < units.lastIndex) {
            value /= 1024; i++
        }
        return "%.1f %s".format(value, units[i])
    }
}
