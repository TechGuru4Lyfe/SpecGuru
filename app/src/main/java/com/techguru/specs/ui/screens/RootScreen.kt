package com.techguru.specs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.techguru.specs.data.RootManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RootScreen(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var status by remember { mutableStateOf<RootManager.Status?>(null) }
    var modules by remember { mutableStateOf<List<String>>(emptyList()) }
    var output by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf<Pair<String, String>?>(null) } // label to command

    fun refresh() = scope.launch {
        status = withContext(Dispatchers.IO) { RootManager.status(context) }
        modules = withContext(Dispatchers.IO) { RootManager.listModules() }
    }

    fun run(cmd: String) = scope.launch {
        output = withContext(Dispatchers.IO) { RootManager.runRoot(cmd) }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { refresh() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val s = status
        val granted = s?.granted == true

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (granted) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (granted) "Root erişimi verildi ✓" else "Root erişimi yok",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (s != null) {
                    Text("Çözüm: ${s.solution}", Modifier.padding(top = 6.dp))
                    Text("su ikilisi: ${if (s.suBinaryPresent) "var" else "yok"}")
                    Text("SELinux: ${s.selinux}")
                }
            }
        }

        if (!granted) {
            Button(onClick = { run("id"); refresh() }, modifier = Modifier.fillMaxWidth()) {
                Text("Root izni iste (su)")
            }
        }

        Text("Araçlar", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { run("id") }) { Text("id") }
            OutlinedButton(onClick = { run("getprop | head -n 40") }) { Text("getprop") }
            OutlinedButton(onClick = { run("mount | head -n 40") }) { Text("mount") }
            OutlinedButton(onClick = { confirm = "Yeniden başlat" to "svc power reboot" }) { Text("Reboot") }
            OutlinedButton(onClick = { confirm = "Recovery'e gir" to "reboot recovery" }) { Text("Recovery") }
            OutlinedButton(onClick = { confirm = "Bootloader'a gir" to "reboot bootloader" }) { Text("Bootloader") }
        }

        if (modules.isNotEmpty()) {
            Text("Modüller (${modules.size})", style = MaterialTheme.typography.titleMedium)
            Card { Column(Modifier.padding(16.dp)) { modules.forEach { Text("• $it") } } }
        }

        if (output.isNotEmpty()) {
            Text("Çıktı", style = MaterialTheme.typography.titleMedium)
            Card {
                Text(
                    output,
                    modifier = Modifier.padding(16.dp),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Text(
            "Bu sekme root'u YÖNETİR, kendiliğinden root VERMEZ. Cihazın zaten " +
                "root'lu olması gerekir (bootloader açık + Magisk/KernelSU kurulu). " +
                "İçinde exploit veya bootloader atlatma yoktur.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    confirm?.let { (label, cmd) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(label) },
            text = { Text("Bu işlemi çalıştırmak istediğine emin misin?\n\nsu -c $cmd") },
            confirmButton = {
                TextButton(onClick = { run(cmd); confirm = null }) { Text("Çalıştır") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("İptal") } },
        )
    }
}
