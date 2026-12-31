package com.techguru.specs.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.params.StreamConfigurationMap
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Surface
import android.view.WindowManager
import java.io.File
import kotlin.math.sqrt
import kotlin.math.roundToInt

/**
 * Reads device specifications straight from the Android platform APIs.
 * Read-only; needs no special permissions. Single source of truth for the UI.
 */
class DeviceInfoRepository(private val context: Context) {

    fun section(category: SpecCategory): SpecSection = when (category) {
        SpecCategory.DEVICE -> device()
        SpecCategory.SYSTEM -> system()
        SpecCategory.SOC -> soc()
        SpecCategory.GPU -> gpu()
        SpecCategory.MEMORY -> memory()
        SpecCategory.DISPLAY -> display()
        SpecCategory.BATTERY -> battery()
        SpecCategory.CAMERA -> camera()
        SpecCategory.SENSORS -> sensors()
        SpecCategory.FEATURES -> features()
        // Custom screens; not rendered as static lists.
        SpecCategory.LIVE, SpecCategory.ROOT -> SpecSection(category.title, emptyList())
    }

    private fun device() = SpecSection(
        title = "Cihaz",
        items = listOf(
            SpecItem("Model", Build.MODEL),
            SpecItem("Pazarlama adı", prop("ro.product.marketname").ifEmpty { Build.MODEL }),
            SpecItem("Kod adı", Build.DEVICE),
            SpecItem("Marka", Build.BRAND),
            SpecItem("Üretici", Build.MANUFACTURER),
            SpecItem("Ürün", Build.PRODUCT),
            SpecItem("Anakart (board)", Build.BOARD),
            SpecItem("Donanım", Build.HARDWARE),
            SpecItem("Parmak izi", Build.FINGERPRINT),
        ),
    )

    private fun system(): SpecSection {
        val selinux = runShell("getenforce").ifEmpty { "—" }
        return SpecSection(
            title = "Sistem",
            items = buildList {
                add(SpecItem("Android sürümü", Build.VERSION.RELEASE))
                add(SpecItem("API seviyesi", Build.VERSION.SDK_INT.toString()))
                add(SpecItem("Güvenlik yaması", Build.VERSION.SECURITY_PATCH))
                add(SpecItem("Derleme numarası", Build.DISPLAY))
                add(SpecItem("Build ID", Build.ID))
                add(SpecItem("Incremental", Build.VERSION.INCREMENTAL))
                add(SpecItem("Build tipi", Build.TYPE))
                add(SpecItem("Build etiketleri", Build.TAGS))
                add(SpecItem("Bootloader", Build.BOOTLOADER))
                add(SpecItem("Radyo (baseband)", Build.getRadioVersion() ?: "—"))
                add(SpecItem("Kernel", System.getProperty("os.version") ?: "—"))
                add(SpecItem("Java VM", System.getProperty("java.vm.version") ?: "—"))
                add(SpecItem("SELinux", selinux))
                add(SpecItem("A/B güncelleme", boolText(prop("ro.build.ab_update") == "true")))
                add(SpecItem("Dinamik bölümler", boolText(prop("ro.boot.dynamic_partitions") == "true")))
                add(SpecItem("System-as-root", boolText(File("/system/bin/init").exists().not() && File("/init").exists().not())))
                add(SpecItem("Treble (VNDK)", boolText(File("/dev/vndbinder").exists())))
            },
        )
    }

    private fun soc(): SpecSection {
        val minMax = cpuFreqRange()
        return SpecSection(
            title = "İşlemci (SoC)",
            items = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(SpecItem("SoC üreticisi", Build.SOC_MANUFACTURER))
                    add(SpecItem("SoC modeli", Build.SOC_MODEL))
                }
                add(SpecItem("Donanım", Build.HARDWARE))
                add(SpecItem("Çekirdek sayısı", Runtime.getRuntime().availableProcessors().toString()))
                add(SpecItem("Min / Max frekans", minMax))
                add(SpecItem("Governor", cpuGovernor()))
                add(SpecItem("Desteklenen ABI'lar", Build.SUPPORTED_ABIS.joinToString(", ")))
                add(SpecItem("64-bit ABI'lar", Build.SUPPORTED_64_BIT_ABIS.joinToString(", ").ifEmpty { "—" }))
                add(SpecItem("32-bit ABI'lar", Build.SUPPORTED_32_BIT_ABIS.joinToString(", ").ifEmpty { "—" }))
            },
        )
    }

    private fun gpu(): SpecSection {
        val g = GpuInfo.query()
        return SpecSection(
            title = "GPU",
            items = if (g == null) listOf(SpecItem("GPU", "Okunamadı"))
            else listOf(
                SpecItem("Üretici", g.vendor),
                SpecItem("İşleyici (renderer)", g.renderer),
                SpecItem("OpenGL ES", g.version),
            ),
        )
    }

    private fun memory(): SpecSection {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val data = StatFs(Environment.getDataDirectory().path)
        val totalStorage = data.blockCountLong * data.blockSizeLong
        val freeStorage = data.availableBlocksLong * data.blockSizeLong
        val swap = meminfoKb("SwapTotal")
        return SpecSection(
            title = "Bellek",
            items = listOf(
                SpecItem("Toplam RAM", formatBytes(mi.totalMem)),
                SpecItem("Kullanılabilir RAM", formatBytes(mi.availMem)),
                SpecItem("Düşük bellek eşiği", formatBytes(mi.threshold)),
                SpecItem("Swap", if (swap > 0) formatBytes(swap * 1024) else "Yok"),
                SpecItem("Dahili depolama", formatBytes(totalStorage)),
                SpecItem("Boş depolama", formatBytes(freeStorage)),
            ),
        )
    }

    @Suppress("DEPRECATION")
    private fun display(): SpecSection {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val disp = wm.defaultDisplay
        val metrics = DisplayMetrics().also { disp.getRealMetrics(it) }
        val inches = sqrt(
            (metrics.widthPixels / metrics.xdpi).toDouble() * (metrics.widthPixels / metrics.xdpi) +
                (metrics.heightPixels / metrics.ydpi).toDouble() * (metrics.heightPixels / metrics.ydpi)
        )
        val modes = disp.supportedModes
            .map { "%.0f".format(it.refreshRate) }
            .distinct()
            .joinToString(", ") { "$it Hz" }
        val hdr = disp.hdrCapabilities?.supportedHdrTypes?.map {
            when (it) {
                1 -> "Dolby Vision"; 2 -> "HDR10"; 3 -> "HLG"; 4 -> "HDR10+"; else -> "Tip $it"
            }
        }?.joinToString(", ")?.ifEmpty { "Yok" } ?: "Yok"
        return SpecSection(
            title = "Ekran",
            items = listOf(
                SpecItem("Çözünürlük", "${metrics.widthPixels} × ${metrics.heightPixels} px"),
                SpecItem("Yoğunluk", "${metrics.densityDpi} dpi (${metrics.density}x)"),
                SpecItem("Fiziksel boyut", "%.2f inç".format(inches)),
                SpecItem("Yenileme hızları", modes),
                SpecItem("Mevcut yenileme", "%.0f Hz".format(disp.refreshRate)),
                SpecItem("HDR", hdr),
            ),
        )
    }

    private fun battery(): SpecSection {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val capacity = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val chargeCounter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "—"
        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "İyi"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Aşırı ısınma"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Bitik"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Aşırı voltaj"
            BatteryManager.BATTERY_HEALTH_COLD -> "Soğuk"
            else -> "Bilinmiyor"
        }
        val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, 0)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Şarj oluyor"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Boşalıyor"
            BatteryManager.BATTERY_STATUS_FULL -> "Dolu"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Şarj olmuyor"
            else -> "Bilinmiyor"
        }
        return SpecSection(
            title = "Batarya",
            items = listOf(
                SpecItem("Tasarım kapasitesi", designCapacityMah()),
                SpecItem("Seviye", "$capacity%"),
                SpecItem("Durum", status),
                SpecItem("Sağlık", health),
                SpecItem("Teknoloji", tech),
                SpecItem("Sıcaklık", "%.1f °C".format((intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f)),
                SpecItem("Voltaj", "${intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0} mV"),
                SpecItem("Şarj sayacı", if (chargeCounter > 0) "${chargeCounter / 1000} mAh" else "—"),
            ),
        )
    }

    private fun camera(): SpecSection {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val items = buildList {
            for (id in cm.cameraIdList) {
                val c = cm.getCameraCharacteristics(id)
                val facing = when (c.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "Ön"
                    CameraCharacteristics.LENS_FACING_BACK -> "Arka"
                    else -> "Harici"
                }
                val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                val maxMp = map?.let { bestResolutionMp(it) } ?: 0.0
                val focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.joinToString(", ") { "%.1fmm".format(it) } ?: "—"
                val aperture = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                    ?.joinToString(", ") { "f/%.1f".format(it) } ?: "—"
                add(SpecItem("Kamera $id ($facing)", "%.1f MP".format(maxMp)))
                add(SpecItem("  Odak / diyafram", "$focal · $aperture"))
            }
        }
        return SpecSection("Kamera", items.ifEmpty { listOf(SpecItem("Kamera", "Bulunamadı")) })
    }

    private fun sensors(): SpecSection {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val all = sm.getSensorList(Sensor.TYPE_ALL)
        return SpecSection(
            title = "Sensörler (${all.size})",
            items = all.map { SpecItem(it.name, it.vendor) },
        )
    }

    private fun features(): SpecSection {
        val pm = context.packageManager
        val named = listOf(
            "NFC" to "android.hardware.nfc",
            "Bluetooth LE" to "android.hardware.bluetooth_le",
            "Parmak izi" to "android.hardware.fingerprint",
            "Yüz tanıma" to "android.hardware.biometrics.face",
            "Kamera flaşı" to "android.hardware.camera.flash",
            "Telefon" to "android.hardware.telephony",
            "Çift SIM" to "android.hardware.telephony.euicc",
            "Vulkan seviyesi" to "android.hardware.vulkan.level",
            "Vulkan sürümü" to "android.hardware.vulkan.version",
            "GPS" to "android.hardware.location.gps",
            "Barometre" to "android.hardware.sensor.barometer",
            "USB host" to "android.hardware.usb.host",
        )
        val total = pm.systemAvailableFeatures.size
        return SpecSection(
            title = "Özellikler ($total)",
            items = named.map { (label, feat) -> SpecItem(label, boolText(pm.hasSystemFeature(feat))) },
        )
    }

    // ---- helpers ----

    private fun bestResolutionMp(map: StreamConfigurationMap): Double {
        val sizes = map.getOutputSizes(android.graphics.ImageFormat.JPEG) ?: return 0.0
        val max = sizes.maxByOrNull { it.width.toLong() * it.height } ?: return 0.0
        return (max.width.toLong() * max.height) / 1_000_000.0
    }

    private fun cpuFreqRange(): String {
        val cores = Runtime.getRuntime().availableProcessors()
        var min = Long.MAX_VALUE
        var max = 0L
        for (i in 0 until cores) {
            readLong("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_min_freq")?.let { if (it < min) min = it }
            readLong("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")?.let { if (it > max) max = it }
        }
        if (max == 0L) return "—"
        return "%.0f MHz – %.0f MHz".format(min / 1000f, max / 1000f)
    }

    private fun cpuGovernor(): String =
        File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
            .runCatching { readText().trim() }.getOrDefault("—").ifEmpty { "—" }

    private fun designCapacityMah(): String = runCatching {
        val cls = Class.forName("com.android.internal.os.PowerProfile")
        val inst = cls.getConstructor(Context::class.java).newInstance(context)
        val mah = cls.getMethod("getAveragePower", String::class.java)
            .invoke(inst, "battery.capacity") as Double
        if (mah > 0) "${mah.roundToInt()} mAh" else "—"
    }.getOrDefault("—")

    private fun meminfoKb(key: String): Long = runCatching {
        File("/proc/meminfo").readLines()
            .firstOrNull { it.startsWith(key) }
            ?.filter { it.isDigit() }?.toLongOrNull() ?: 0L
    }.getOrDefault(0L)

    private fun prop(key: String): String = runCatching { runShell("getprop $key") }.getOrDefault("")

    private fun runShell(cmd: String): String = runCatching {
        val p = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor()
        out
    }.getOrDefault("")

    private fun readLong(path: String): Long? =
        runCatching { File(path).readText().trim().toLong() }.getOrNull()

    private fun boolText(b: Boolean) = if (b) "Var" else "Yok"

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble(); var i = 0
        while (value >= 1024 && i < units.lastIndex) { value /= 1024; i++ }
        return "%.1f %s".format(value, units[i])
    }
}
