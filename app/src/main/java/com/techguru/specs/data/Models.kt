package com.techguru.specs.data

/** A single label/value pair shown in a spec list. */
data class SpecItem(
    val label: String,
    val value: String,
)

/** A titled group of spec items (renders as a card/section). */
data class SpecSection(
    val title: String,
    val items: List<SpecItem>,
)

/** Top-level spec categories, used for navigation. */
enum class SpecCategory(val route: String, val title: String) {
    OVERVIEW("overview", "Genel Bakış"),
    LIVE("live", "Canlı"),
    SOC("soc", "İşlemci (SoC)"),
    MEMORY("memory", "Bellek"),
    DISPLAY("display", "Ekran"),
    SENSORS("sensors", "Sensörler"),
    CAMERA("camera", "Kamera"),
    SYSTEM("system", "Sistem"),
}
