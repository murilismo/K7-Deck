package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonGlow

/**
 * Mounts the real photorealistic wet matte-obsidian studio backdrop image (`img_wet_obsidian_bg`)
 * with delicate scattered water droplets and adds a subtle live VU-reactive crimson breath overlay.
 */
@Composable
fun WetObsidianPlatformBackground(
    vuEnergy: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_wet_obsidian_bg)
    } else {
        null
    }

    val pulseAlpha = if (isActive) {
        (0.05f + vuEnergy.coerceIn(0f, 1f) * 0.14f)
    } else {
        0.02f
    }

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_wet_obsidian_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle dark upper vignette + live diffused crimson breathing over the damp surface
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF030305).copy(alpha = 0.65f),
                        0.32f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.00f to Color(0xFF020204).copy(alpha = 0.72f),
                    )
                )
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonGlow.copy(alpha = pulseAlpha),
                        CrimsonCore.copy(alpha = pulseAlpha * 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.46f, size.height * 0.52f),
                    radius = size.width * 0.62f,
                )
            )
        }
    }
}
