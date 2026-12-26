package com.lmcport.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { LmcXmlArchive.cleanupIncompleteArchives(java.io.File(filesDir, "lmcport_lmc_imports")) }
        }
        setContent { LmcportApp() }
    }

    @Composable
    private fun LmcportApp() {
        var result by remember { mutableStateOf<LmcImportResult?>(null) }
        var error by remember { mutableStateOf<String?>(null) }
        var selected by remember { mutableStateOf("ORIGINAL") }
        var config by remember { mutableStateOf(CameraFilterConfig()) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                lifecycleScope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val archive = LmcXmlArchive.import(this@MainActivity, uri)
                            val mapping = LmcFilterImportMapper.map(archive.parameters)
                            LmcImportResult(
                                mapping.config, archive.parameters.size, mapping.recognized, mapping.skipped,
                                LmcParameterMapper.summarize(archive.parameters),
                                LmcParameterMapper.encodingDiagnostics(archive.parameters),
                                LmcParameterMapper.cameraProfileDiagnostics(archive.parameters),
                                archive.originalFile, archive.archiveFile
                            )
                        }
                    }.onSuccess { result = it; config = it.config; error = null }
                        .onFailure { error = it.message ?: "Import XML gagal" }
                }
            }
        }

        MaterialTheme(colorScheme = darkColorScheme(
            primary = Color(0xFF72D6FF), background = Color(0xFF080D16), surface = Color(0xFF121B2A)
        )) {
            Column(
                Modifier.fillMaxSize().background(Color(0xFF080D16)).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("LMCport", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text("LMC XML • FILTER ENGINE • PROFILE INSPECTOR", style = MaterialTheme.typography.labelMedium, color = Color(0xFF72D6FF))
                Text("Import file XML", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Button(onClick = { picker.launch(arrayOf("text/xml", "application/xml", "text/plain", "*/*")) }) {
                    Text("PILIH FILE XML")
                }
                error?.let { Text(it, color = Color(0xFFFF7185)) }
                result?.let { data ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF121B2A))) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("IMPORT BERHASIL", color = Color(0xFF72D6FF), style = MaterialTheme.typography.titleMedium)
                            Text(data.originalFile, color = Color.White)
                            Text("Parameter: ${data.totalParameters}  •  Terpetakan: ${data.recognized}  •  Belum dipetakan: ${data.skipped}", color = Color.White)
                            Text(data.categorySummary, color = Color(0xFFB7C4D8))
                            Text(data.profileDiagnostics, color = Color(0xFFB7C4D8))
                            Text(data.encodingDiagnostics, color = Color(0xFFB7C4D8))
                        }
                    }
                }
                Text("Filter preset", style = MaterialTheme.typography.titleMedium, color = Color.White)
                studioPreviewPresetConfigs.forEach { (name, preset) ->
                    OutlinedButton(
                        onClick = { selected = name; config = preset },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (selected == name) Color(0xFF72D6FF) else Color.White)
                    ) { Text(name) }
                }
                Text("Konfigurasi aktif: ${config.preset}", color = Color.White)
                Text("Intensity: ${"%.2f".format(config.intensity)}", color = Color(0xFFB7C4D8))
                Slider(value = config.intensity, onValueChange = { config = config.copy(intensity = it) }, valueRange = 0f..1f)
                Text("Contrast: ${"%.2f".format(config.contrast)}", color = Color(0xFFB7C4D8))
                Slider(value = config.contrast, onValueChange = { config = config.copy(contrast = it) }, valueRange = .5f..1.8f)
                Text("Saturation: ${"%.2f".format(config.saturation)}", color = Color(0xFFB7C4D8))
                Slider(value = config.saturation, onValueChange = { config = config.copy(saturation = it) }, valueRange = 0f..2f)
                Text("Note: import menyimpan XML asli dan snapshot parameter tanpa menganggap seluruh parameter proprietary bisa diterapkan.", color = Color(0xFF8D9BB0), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
