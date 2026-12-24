package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VuMeterState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeckBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VuWarmPeak
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnalogVuMeterPanel(
    vuState: VuMeterState,
    isPlaying: Boolean,
    isRewinding: Boolean,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = isPlaying || isRewinding
    val leftAnimated by animateFloatAsState(
        targetValue = if (active) vuState.leftLevel else 0f,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "vuLeft",
    )
    val rightAnimated by animateFloatAsState(
        targetValue = if (active) vuState.rightLevel else 0f,
        animationSpec = spring(
            dampingRatio = 0.46f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "vuRight",
    )

    val cdVu = stringResource(R.string.cd_vu_meter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF14151B), Color(0xFF0A0A0E))
                )
            )
            .border(1.dp, DeckBorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag("analog_vu_meter")
            .semantics { contentDescription = cdVu },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.5.dp)
                        .clip(CircleShape)
                        .background(if (active) CrimsonGlow else Color(0xFF393C47))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRewinding) "VU • REWIND MOTOR" else "ANALOG VU • dB",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFFAEB4C2),
                )
            }

            if (!hasAudioPermission) {
                Text(
                    text = "ATIVAR SENSOR",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonGlow,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CrimsonDeep.copy(alpha = 0.35f))
                        .border(1.dp, CrimsonCore.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onRequestAudioPermission)
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("enable_vu_sensor_button"),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (vuState.sensorLive) "AUDIO SYNC" else "PEAK",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = if (vuState.isOverload) VuWarmPeak else CrimsonGlow.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (vuState.isOverload && active) VuWarmPeak else Color(0xFF2E1117)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SingleCrimsonVuDial(
                channelLabel = "L",
                level = leftAnimated,
                peakLevel = vuState.peakLeft,
                active = active,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
            )
            SingleCrimsonVuDial(
                channelLabel = "R",
                level = rightAnimated,
                peakLevel = vuState.peakRight,
                active = active,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SingleCrimsonVuDial(
    channelLabel: String,
    level: Float,
    peakLevel: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF0A090C))
            .border(1.dp, Color(0xFF262731), RoundedCornerShape(9.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCrimsonVuFace(
                channelLabel = channelLabel,
                level = level.coerceIn(0f, 1f),
                peakLevel = peakLevel.coerceIn(0f, 1f),
                active = active,
            )
        }
    }
}

private fun DrawScope.drawCrimsonVuFace(
    channelLabel: String,
    level: Float,
    peakLevel: Float,
    active: Boolean,
) {
    val w = size.width
    val h = size.height

    // Moody diffused dark-crimson incandescent bottom glow inside VU glass
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                CrimsonGlow.copy(alpha = if (active) 0.28f else 0.10f),
                CrimsonDeep.copy(alpha = if (active) 0.18f else 0.08f),
                Color(0xFF09080A),
            ),
            center = Offset(w * 0.5f, h * 0.96f),
            radius = w * 0.72f,
        )
    )

    val pivot = Offset(w * 0.5f, h * 1.16f)
    val arcRadius = h * 0.88f
    val startSweepDeg = -134f
    val totalSweepDeg = 88f
    val zeroDbSplit = 0.72f

    // Main muted crimson-ivory arc
    drawArc(
        color = Color(0xFFE0B4BC).copy(alpha = 0.75f),
        startAngle = startSweepDeg,
        sweepAngle = totalSweepDeg * zeroDbSplit,
        useCenter = false,
        topLeft = Offset(pivot.x - arcRadius, pivot.y - arcRadius),
        size = Size(arcRadius * 2, arcRadius * 2),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
    )

    // Hot crimson peak zone (0 dB to +3 dB)
    drawArc(
        color = CrimsonGlow,
        startAngle = startSweepDeg + totalSweepDeg * zeroDbSplit,
        sweepAngle = totalSweepDeg * (1f - zeroDbSplit),
        useCenter = false,
        topLeft = Offset(pivot.x - arcRadius, pivot.y - arcRadius),
        size = Size(arcRadius * 2, arcRadius * 2),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )

    val marks = listOf(
        0.00f to "-20",
        0.22f to "-10",
        0.44f to "-5",
        0.60f to "-3",
        0.72f to "0",
        1.00f to "+3",
    )

    val textPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = 8.sp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.MONOSPACE
    }

    for ((pos, label) in marks) {
        val deg = startSweepDeg + totalSweepDeg * pos
        val rad = deg * (PI / 180.0)
        val innerR = arcRadius - 5.dp.toPx()
        val outerR = arcRadius + 4.dp.toPx()
        val isRed = pos >= zeroDbSplit

        drawLine(
            color = if (isRed) CrimsonGlow else Color(0xFFD9BFC4),
            start = Offset(
                pivot.x + (cos(rad) * innerR).toFloat(),
                pivot.y + (sin(rad) * innerR).toFloat(),
            ),
            end = Offset(
                pivot.x + (cos(rad) * outerR).toFloat(),
                pivot.y + (sin(rad) * outerR).toFloat(),
            ),
            strokeWidth = if (pos == zeroDbSplit) 1.7.dp.toPx() else 1.dp.toPx(),
        )

        val labelR = arcRadius - 12.dp.toPx()
        textPaint.color = if (isRed) {
            android.graphics.Color.parseColor("#FF3352")
        } else {
            android.graphics.Color.parseColor("#C7AAB0")
        }
        drawContext.canvas.nativeCanvas.drawText(
            label,
            pivot.x + (cos(rad) * labelR).toFloat(),
            pivot.y + (sin(rad) * labelR).toFloat() + 3.dp.toPx(),
            textPaint,
        )
    }

    textPaint.color = android.graphics.Color.parseColor("#D9B8BF")
    textPaint.textSize = 9.5.sp.toPx()
    drawContext.canvas.nativeCanvas.drawText(
        "VU $channelLabel",
        w * 0.5f,
        h * 0.76f,
        textPaint,
    )

    if (peakLevel > 0.05f && active) {
        val peakDeg = startSweepDeg + totalSweepDeg * peakLevel
        val peakRad = peakDeg * (PI / 180.0)
        drawCircle(
            color = VuWarmPeak,
            radius = 2.dp.toPx(),
            center = Offset(
                pivot.x + (cos(peakRad) * (arcRadius + 5.dp.toPx())).toFloat(),
                pivot.y + (sin(peakRad) * (arcRadius + 5.dp.toPx())).toFloat(),
            ),
        )
    }

    val needleDeg = startSweepDeg + totalSweepDeg * level
    val needleRad = needleDeg * (PI / 180.0)
    val needleLen = arcRadius + 6.dp.toPx()
    val needleTip = Offset(
        pivot.x + (cos(needleRad) * needleLen).toFloat(),
        pivot.y + (sin(needleRad) * needleLen).toFloat(),
    )

    drawLine(
        color = Color.Black.copy(alpha = 0.65f),
        start = Offset(pivot.x + 2.dp.toPx(), pivot.y + 2.dp.toPx()),
        end = Offset(needleTip.x + 2.dp.toPx(), needleTip.y + 2.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round,
    )

    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF9CA3AF), CrimsonGlow),
            start = pivot,
            end = needleTip,
        ),
        start = pivot,
        end = needleTip,
        strokeWidth = 1.9.dp.toPx(),
        cap = StrokeCap.Round,
    )

    drawCircle(color = Color(0xFF1E1D23), radius = 11.dp.toPx(), center = Offset(w * 0.5f, h * 0.99f))
    drawCircle(
        color = Color(0xFF42363A),
        radius = 11.dp.toPx(),
        center = Offset(w * 0.5f, h * 0.99f),
        style = Stroke(width = 1.dp.toPx()),
    )
}
