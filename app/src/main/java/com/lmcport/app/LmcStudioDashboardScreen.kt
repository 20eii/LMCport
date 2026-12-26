package com.lmcport.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun LmcStudioDashboard(
    config: CameraFilterConfig,
    onChange: (CameraFilterConfig) -> Unit
) {
    val accent = Color(0xFF72D6FF)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121B2A))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("LMC STUDIO", color = accent, style = MaterialTheme.typography.titleLarge)
            Text("Pilih preset lalu sesuaikan karakter gambar.", color = Color(0xFFB7C4D8))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                studioPreviewPresetConfigs.forEach { (name, preset) ->
                    FilterChip(
                        selected = config.preset == preset.preset && config.intensity == preset.intensity,
                        onClick = { onChange(preset) },
                        label = { Text(name) }
                    )
                }
            }
            StudioSlider("INTENSITY", config.intensity, 0f..1f) {
                onChange(config.copy(intensity = it))
            }
            StudioSlider("WARMTH", config.warmth, -.35f.. .35f) {
                onChange(config.copy(warmth = it))
            }
            StudioSlider("TINT", config.tint, -.3f.. .3f) {
                onChange(config.copy(tint = it))
            }
            StudioSlider("CONTRAST", config.contrast, .5f..1.8f) {
                onChange(config.copy(contrast = it))
            }
            StudioSlider("SATURATION", config.saturation, 0f..2f) {
                onChange(config.copy(saturation = it))
            }
            Text("Preset aktif: ${config.preset}", color = accent)
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFB7C4D8), style = MaterialTheme.typography.labelMedium)
            Text(String.format(Locale.US, "%.2f", value), color = Color.White)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}
