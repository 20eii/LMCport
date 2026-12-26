package com.lmcport.app

import android.content.Intent
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        var previewSource by remember { mutableStateOf<Bitmap?>(null) }
        var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                lifecycleScope.launch {
                    val decoded = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }
                    previewSource?.takeIf { it !== previewBitmap }?.recycle()
                    previewSource = decoded
                }
            }
        }
        LaunchedEffect(previewSource, config) {
            val source = previewSource ?: return@LaunchedEffect
            val rendered = withContext(Dispatchers.Default) {
                val maxDimension = 1280
                val scale = minOf(1f, maxDimension.toFloat() / maxOf(source.width, source.height))
                val width = (source.width * scale).toInt().coerceAtLeast(1)
                val height = (source.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (width == source.width && height == source.height) source
                    else Bitmap.createScaledBitmap(source, width, height, true)
                try {
                    GpuFilterRenderer.render(scaled, width, height, cameraFilterMatrix(config))
                } finally {
                    if (scaled !== source && !scaled.isRecycled) scaled.recycle()
                }
            }
            val previous = previewBitmap
            previewBitmap = rendered
            if (previous != null && previous !== previewSource && !previous.isRecycled) previous.recycle()
        }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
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
                Text("Preview foto", style = MaterialTheme.typography.titleMedium, color = Color.White)
                OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                    Text("PILIH FOTO")
                }
                previewBitmap?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Pratinjau filter LMCport",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                    )
                    OutlinedButton(onClick = {
                        val snapshot = bitmap.copy(Bitmap.Config.ARGB_8888, false)
                        lifecycleScope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                runCatching {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                    val values = ContentValues().apply {
                                        put(MediaStore.Images.Media.DISPLAY_NAME, "LMCport_$stamp.jpg")
                                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LMCport")
                                        put(MediaStore.Images.Media.IS_PENDING, 1)
                                    }
                                    val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                        ?: error("Tidak bisa membuat file foto")
                                    try {
                                        contentResolver.openOutputStream(uri)?.use { output ->
                                            check(snapshot.compress(Bitmap.CompressFormat.JPEG, 95, output)) {
                                                "Gagal menyimpan hasil filter"
                                            }
                                        } ?: error("Tidak bisa membuka file foto")
                                        val completed = ContentValues().apply {
                                            put(MediaStore.Images.Media.IS_PENDING, 0)
                                        }
                                        contentResolver.update(uri, completed, null, null)
                                        uri
                                    } catch (error: Throwable) {
                                        contentResolver.delete(uri, null, null)
                                        throw error
                                    }
                                }
                            }
                            snapshot.recycle()
                            saved.onSuccess {
                                Toast.makeText(this@MainActivity, "Foto tersimpan di Pictures/LMCport", Toast.LENGTH_LONG).show()
                            }.onFailure {
                                Toast.makeText(this@MainActivity, it.message ?: "Gagal menyimpan foto", Toast.LENGTH_LONG).show()
                            }
                        }
                    }) {
                        Text("SIMPAN HASIL FILTER")
                    }
                } ?: Text("Pilih foto untuk melihat hasil filter.", color = Color(0xFF8D9BB0))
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
                LmcStudioDashboard(config = config, onChange = { config = it })
                Text("Note: import menyimpan XML asli dan snapshot parameter tanpa menganggap seluruh parameter proprietary bisa diterapkan.", color = Color(0xFF8D9BB0), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
