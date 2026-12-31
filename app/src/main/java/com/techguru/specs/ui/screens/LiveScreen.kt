package com.techguru.specs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techguru.specs.data.LiveMonitor
import com.techguru.specs.data.LiveStats

@Composable
fun LiveScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val monitor = remember { LiveMonitor(context.applicationContext) }
    val stats: LiveStats? by monitor.stream()
        .collectAsStateWithLifecycle(initialValue = null)

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val s = stats ?: return@LazyColumn

        item {
            MetricCard("RAM") {
                Text(
                    "%.1f / %.1f GB".format(
                        s.usedRamBytes / 1e9, s.totalRamBytes / 1e9,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
                LinearProgressIndicator(
                    progress = { s.ramUsedFraction },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }

        item {
            MetricCard("Batarya") {
                Text("Seviye: ${s.batteryPercent}%")
                Text("Sıcaklık: %.1f °C".format(s.batteryTempC))
                Text("Voltaj: ${s.batteryVoltageMv} mV")
            }
        }

        item {
            MetricCard("Çalışma süresi") {
                Text(LiveMonitor.formatUptime(s.uptimeMillis))
            }
        }

        items(s.coreFrequenciesKhz.withIndex().toList()) { (core, khz) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("CPU $core")
                    Text(
                        text = khz?.let { "%.0f MHz".format(it / 1000f) } ?: "uyku / gizli",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Column(Modifier.padding(top = 8.dp)) { content() }
        }
    }
}
