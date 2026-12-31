package com.techguru.specs.data

import android.content.Context
import android.content.pm.PackageManager
import java.io.File

/**
 * A root MANAGER, in the spirit of the Magisk app's manager side.
 *
 * It does NOT gain root on its own and contains no exploit or bootloader
 * bypass: that is impossible from an app and is not how Magisk works either.
 * Root must already exist on the device (bootloader unlocked + Magisk/KernelSU
 * flashed). This class only detects that root, requests it via `su`, and runs
 * root-requiring utilities once the user's root solution grants permission.
 */
object RootManager {

    /** Common locations a `su` binary is installed to by root solutions. */
    private val SU_PATHS = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
        "/system/sbin/su", "/vendor/bin/su", "/magisk/.core/bin/su",
        "/debug_ramdisk/su",
    )

    data class Status(
        val suBinaryPresent: Boolean,
        val granted: Boolean,
        val solution: String,
        val selinux: String,
    )

    fun status(context: Context): Status = Status(
        suBinaryPresent = SU_PATHS.any { File(it).exists() },
        granted = isGranted(),
        solution = detectSolution(context),
        selinux = runUser("getenforce").ifEmpty { "—" },
    )

    /** Runs `su -c id`; uid=0 in the output means root was granted. */
    fun isGranted(): Boolean = runCatching { runRoot("id").contains("uid=0") }.getOrDefault(false)

    /** Identify which root solution is installed, if any. */
    fun detectSolution(context: Context): String {
        val pm = context.packageManager
        val pkgs = listOf(
            "com.topjohnwu.magisk" to "Magisk",
            "io.github.vvb2060.magisk" to "Magisk (Alpha)",
            "me.weishu.kernelsu" to "KernelSU",
            "me.bmax.apatch" to "APatch",
        )
        for ((pkg, name) in pkgs) if (isInstalled(pm, pkg)) return name
        if (File("/data/adb/ksu").exists()) return "KernelSU"
        if (File("/data/adb/magisk").exists() || File("/sbin/.magisk").exists()) return "Magisk"
        if (File("/data/adb/ap").exists()) return "APatch"
        return "Tespit edilemedi"
    }

    /** Installed Magisk/KernelSU modules, read from /data/adb/modules (needs root). */
    fun listModules(): List<String> = runCatching {
        runRoot("ls /data/adb/modules 2>/dev/null").lines().filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    /** Run an arbitrary command through `su`. Returns combined stdout/stderr. */
    fun runRoot(cmd: String): String = exec(arrayOf("su", "-c", cmd))

    private fun runUser(cmd: String): String = exec(arrayOf("sh", "-c", cmd))

    private fun exec(cmdline: Array<String>): String = runCatching {
        val p = ProcessBuilder(*cmdline).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor()
        out
    }.getOrDefault("")

    private fun isInstalled(pm: PackageManager, pkg: String): Boolean = runCatching {
        pm.getPackageInfo(pkg, 0); true
    }.getOrDefault(false)
}
