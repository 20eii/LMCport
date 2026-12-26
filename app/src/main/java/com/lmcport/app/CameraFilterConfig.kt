package com.lmcport.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

/** Portable filter model extracted from eMARK. Values remain conservative and bounded. */
data class CameraFilterConfig(
    val preset: String = "ORIGINAL",
    val intensity: Float = 1f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val redGain: Float = 1f,
    val greenGain: Float = 1f,
    val blueGain: Float = 1f,
    val colorRr: Float = 1f, val colorRg: Float = 0f, val colorRb: Float = 0f,
    val colorGr: Float = 0f, val colorGg: Float = 1f, val colorGb: Float = 0f,
    val colorBr: Float = 0f, val colorBg: Float = 0f, val colorBb: Float = 1f
) {
    val isOriginal: Boolean get() = intensity <= 0.0001f ||
        (preset == "ORIGINAL" && warmth == 0f && tint == 0f && contrast == 1f &&
            saturation == 1f && redGain == 1f && greenGain == 1f && blueGain == 1f &&
            colorRr == 1f && colorRg == 0f && colorRb == 0f &&
            colorGr == 0f && colorGg == 1f && colorGb == 0f &&
            colorBr == 0f && colorBg == 0f && colorBb == 1f)
}

data class LmcImportResult(
    val config: CameraFilterConfig,
    val totalParameters: Int,
    val recognized: Int,
    val skipped: Int,
    val categorySummary: String,
    val encodingDiagnostics: String,
    val profileDiagnostics: String,
    val originalFile: String,
    val archiveFile: String
)

val studioPreviewPresetConfigs = listOf(
    "VIVID NIGHT" to CameraFilterConfig(preset = "VIVID", intensity = .82f, warmth = .02f, contrast = 1.18f, saturation = 1.45f),
    "CINEMATIC" to CameraFilterConfig(preset = "FILM", intensity = .72f, warmth = .04f, contrast = 1.22f, saturation = .82f),
    "NEON POP" to CameraFilterConfig(preset = "VIVID", intensity = 1f, warmth = -.02f, contrast = 1.32f, saturation = 1.8f),
    "WARM FILM" to CameraFilterConfig(preset = "WARM", intensity = .78f, warmth = .18f, contrast = 1.08f, saturation = 1.2f),
    "MONO X" to CameraFilterConfig(preset = "MONO", intensity = .9f, contrast = 1.25f, saturation = 0f)
)

fun cameraFilterMatrix(c: CameraFilterConfig): ColorMatrix {
    val p = when (c.preset) {
        "VIVID" -> floatArrayOf(.02f, 1.12f, 1.28f)
        "WARM" -> floatArrayOf(.16f, 1.02f, 1.08f)
        "COOL" -> floatArrayOf(-.12f, 1.02f, 1.06f)
        "MONO" -> floatArrayOf(0f, 1f, 0f)
        "FILM" -> floatArrayOf(.04f, .94f, .88f)
        else -> floatArrayOf(0f, 1f, 1f)
    }
    val strength = c.intensity.coerceIn(0f, 1f)
    val warmth = (p[0] + c.warmth).coerceIn(-.35f, .35f) * strength
    val contrastTarget = (p[1] * c.contrast).coerceIn(.5f, 1.8f)
    val contrast = 1f + (contrastTarget - 1f) * strength
    val saturationTarget = (p[2] * c.saturation).coerceIn(0f, 2f)
    val saturation = 1f + (saturationTarget - 1f) * strength
    val matrix = ColorMatrix().apply { setSaturation(saturation) }
    matrix.postConcat(ColorMatrix(floatArrayOf(
        1f + warmth,0f,0f,0f,0f, 0f,1f,0f,0f,0f,
        0f,0f,1f-warmth,0f,0f, 0f,0f,0f,1f,0f
    )))
    matrix.postConcat(ColorMatrix(floatArrayOf(
        contrast,0f,0f,0f,128f*(1f-contrast), 0f,contrast,0f,0f,128f*(1f-contrast),
        0f,0f,contrast,0f,128f*(1f-contrast), 0f,0f,0f,1f,0f
    )))
    val tint = c.tint.coerceIn(-.3f,.3f) * strength
    matrix.postConcat(ColorMatrix(floatArrayOf(
        1f+tint,0f,0f,0f,0f, 0f,1f-tint*.35f,0f,0f,
        0f,0f,0f,1f-tint,0f,0f, 0f,0f,0f,1f,0f
    )))
    val rg = 1f + (c.redGain.coerceIn(.5f,1.5f)-1f)*strength
    val gg = 1f + (c.greenGain.coerceIn(.5f,1.5f)-1f)*strength
    val bg = 1f + (c.blueGain.coerceIn(.5f,1.5f)-1f)*strength
    matrix.postConcat(ColorMatrix(floatArrayOf(
        rg,0f,0f,0f,0f, 0f,gg,0f,0f,0f, 0f,0f,bg,0f,0f, 0f,0f,0f,1f,0f
    )))
    // Apply only the explicitly imported MAIN RGB matrix; defaults are identity.
    matrix.postConcat(ColorMatrix(floatArrayOf(
        c.colorRr.coerceIn(-4f, 4f), c.colorRg.coerceIn(-4f, 4f), c.colorRb.coerceIn(-4f, 4f), 0f, 0f,
        c.colorGr.coerceIn(-4f, 4f), c.colorGg.coerceIn(-4f, 4f), c.colorGb.coerceIn(-4f, 4f), 0f, 0f,
        c.colorBr.coerceIn(-4f, 4f), c.colorBg.coerceIn(-4f, 4f), c.colorBb.coerceIn(-4f, 4f), 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )))
    return matrix
}

fun applyCameraFilterBitmap(source: Bitmap, config: CameraFilterConfig): Bitmap {
    if (config.isOriginal) return source
    return Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888).also { output ->
        Canvas(output).drawBitmap(source, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cameraFilterMatrix(config))
        })
    }
}
