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

/**
 * Top-level categories used for navigation. LIVE and ROOT have their own
 * screens; the rest render as static spec lists from DeviceInfoRepository.
 */
enum class SpecCategory(val route: String, val title: String) {
    DEVICE("device", "Cihaz"),
    SYSTEM("system", "Sistem"),
    SOC("soc", "İşlemci (SoC)"),
    GPU("gpu", "GPU"),
    MEMORY("memory", "Bellek"),
    DISPLAY("display", "Ekran"),
    BATTERY("battery", "Batarya"),
    CAMERA("camera", "Kamera"),
    SENSORS("sensors", "Sensörler"),
    FEATURES("features", "Özellikler"),
    LIVE("live", "Canlı"),
    ROOT("root", "Root");

    /** True when this category has a dedicated screen rather than a spec list. */
    val isCustomScreen: Boolean get() = this == LIVE || this == ROOT
}
