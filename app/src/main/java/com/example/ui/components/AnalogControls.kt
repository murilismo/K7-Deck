package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CassetteSide
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonGlow

/**
 * Chunky brushed-gunmetal analog sliding selector switch for flipping between LADO A and LADO B,
 * styled to match the physical matte-black hi-fi console keys approved in the storyboard.
 */
@Composable
fun AnalogSideSelectorSwitch(
    currentSide: CassetteSide,
    onSelectSide: (CassetteSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isSideB = currentSide == CassetteSide.SIDE_B
    val slideBias by animateFloatAsState(
        targetValue = if (isSideB) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sideSwitchKnob",
    )

    val labelAColor by animateColorAsState(
        targetValue = if (!isSideB) Color(0xFFF3F4F6) else Color(0xFF6B707D),
        animationSpec = tween(220),
        label = "labelAColor",
    )
    val labelBColor by animateColorAsState(
        targetValue = if (isSideB) Color(0xFFF3F4F6) else Color(0xFF6B707D),
        animationSpec = tween(220),
        label = "labelBColor",
    )

    val cdSwitch = stringResource(R.string.cd_side_switch)

    // Brushed recessed hardware bezel housing with corner micro-screws
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF20222A), Color(0xFF0C0D11), Color(0xFF07080B))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF424654), Color(0xFF1A1B22))
                ),
                shape = RoundedCornerShape(12.dp),
            )
            .semantics { contentDescription = cdSwitch },
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = 2.dp.toPx()
            val mx = 7.dp.toPx()
            for (pos in listOf(Offset(mx, mx), Offset(size.width - mx, mx), Offset(mx, size.height - mx), Offset(size.width - mx, size.height - mx))) {
                drawCircle(color = Color(0xFF060709), radius = r * 1.4f, center = pos)
                drawCircle(color = Color(0xFF4E5364), radius = r, center = pos)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // LADO A label + recessed LED jewel
            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectSide(CassetteSide.SIDE_A)
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("side_a_button"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "LADO A",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = labelAColor,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (!isSideB) CrimsonGlow else Color(0xFF28191D))
                )
            }

            // Deep recessed mechanical sliding channel with knurled dark-metal thumb cap
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF040406))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF101116), Color(0xFF343844))
                        ),
                        shape = RoundedCornerShape(7.dp),
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectSide(if (isSideB) CassetteSide.SIDE_A else CassetteSide.SIDE_B)
                    }
                    .padding(3.dp)
                    .testTag("side_toggle_switch"),
            ) {
                val thumbWidth = maxWidth * 0.46f
                val travel = maxWidth - thumbWidth
                Box(
                    modifier = Modifier
                        .offset(x = travel * slideBias)
                        .width(thumbWidth)
                        .fillMaxHeight()
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CrimsonCore.copy(alpha = 0.40f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.85f),
                                    radius = size.width * 0.8f,
                                ),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF3B3F4D), Color(0xFF1F212B), Color(0xFF121318))
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF626779), CrimsonCore.copy(alpha = 0.72f))
                            ),
                            shape = RoundedCornerShape(5.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(15.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color(0xFF0A0B0F))
                            )
                        }
                    }
                }
            }

            // LADO B label + recessed LED jewel
            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectSide(CassetteSide.SIDE_B)
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("side_b_button"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "LADO B",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = labelBColor,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isSideB) CrimsonGlow else Color(0xFF28191D))
                )
            }
        }
    }
}

/**
 * Heavy matte-black mechanical piano-key transport deck matching the approved dark storyboard:
 * chamfered dark gunmetal housing, recessed key wells, vertical travel on press, and glowing
 * thin dark-crimson LED slits along the lower key bevel.
 */
@Composable
fun AnalogTransportDeck(
    isPlaying: Boolean,
    isRewinding: Boolean,
    hasTrack: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF22242D), Color(0xFF0C0D12), Color(0xFF060609))
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF454A59), Color(0xFF181A21))
                ),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 9.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnalogPianoKey(
                icon = Icons.Rounded.FastRewind,
                label = "PREV",
                contentDescription = stringResource(R.string.cd_previous),
                isLatched = isRewinding,
                enabled = hasTrack,
                onClick = onPrevious,
                modifier = Modifier
                    .weight(1f)
                    .testTag("previous_button"),
            )

            AnalogPianoKey(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = if (isPlaying) "PAUSE" else "PLAY",
                contentDescription = stringResource(R.string.cd_play_pause),
                isLatched = isPlaying,
                enabled = hasTrack,
                isPrimary = true,
                onClick = onPlayPause,
                modifier = Modifier
                    .weight(1.38f)
                    .testTag("play_pause_button"),
            )

            AnalogPianoKey(
                icon = Icons.Rounded.FastForward,
                label = "NEXT",
                contentDescription = stringResource(R.string.cd_next),
                isLatched = false,
                enabled = hasTrack,
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .testTag("next_button"),
            )

            AnalogPianoKey(
                icon = Icons.Rounded.LibraryMusic,
                label = "LIBRARY",
                contentDescription = stringResource(R.string.cd_library),
                isLatched = false,
                enabled = true,
                onClick = onLibrary,
                modifier = Modifier
                    .weight(1.05f)
                    .testTag("eject_button"),
            )
        }
    }
}

@Composable
private fun AnalogPianoKey(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    isLatched: Boolean,
    enabled: Boolean,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val depressed = isPressed || isLatched
    val keyTravel by animateDpAsState(
        targetValue = if (depressed) 4.dp else 0.dp,
        animationSpec = tween(85),
        label = "pianoKeyTravel",
    )

    val ledGlowAlpha = when {
        !enabled -> 0.0f
        isPressed -> 0.65f
        isLatched -> 0.50f
        isPrimary -> 0.30f
        else -> 0.16f
    }

    // Recessed dark mechanical key well
    Box(
        modifier = modifier
            .height(78.dp)
            .minimumInteractiveComponentSize()
            .drawBehind {
                if (enabled && (depressed || isPrimary)) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CrimsonGlow.copy(alpha = ledGlowAlpha),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.88f),
                            radius = size.width * 0.72f,
                        ),
                        topLeft = Offset(-4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width + 8.dp.toPx(), size.height + 6.dp.toPx()),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                }
            }
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF030305))
            .border(1.dp, Color(0xFF1A1C24), RoundedCornerShape(9.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = CrimsonGlow),
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            )
            .padding(start = 1.5.dp, end = 1.5.dp, top = 1.dp, bottom = 4.dp),
    ) {
        // Sculpted chamfered matte-black piano keycap
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .offset(y = keyTravel)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (depressed) {
                            listOf(Color(0xFF171820), Color(0xFF1E2029), Color(0xFF101116))
                        } else {
                            listOf(Color(0xFF313441), Color(0xFF1D1F28), Color(0xFF121319))
                        }
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = if (depressed || isPrimary) {
                            listOf(Color(0xFF555A6B), CrimsonGlow.copy(alpha = 0.65f))
                        } else {
                            listOf(Color(0xFF4B5060), Color(0xFF20222C))
                        }
                    ),
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Subtle top specular chamfer hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = if (depressed) 0.08f else 0.18f))
            )

            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    if (depressed || isPrimary) CrimsonGlow else Color(0xFFE3E6EE)
                } else {
                    Color(0xFF474B5A)
                },
                modifier = Modifier.size(if (isPrimary) 27.dp else 22.dp),
            )

            Text(
                text = label,
                fontFamily = ChakraPetchFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = if (enabled) {
                    if (depressed || isPrimary) Color(0xFFF6D5DA) else Color(0xFFA0A6B6)
                } else {
                    Color(0xFF474B5A)
                },
                maxLines = 1,
            )

            // Recessed thin crimson LED slit bar along bottom lip of key
            Box(
                modifier = Modifier
                    .width(if (isPrimary) 38.dp else 24.dp)
                    .height(3.2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (!enabled) Color(0xFF23252E)
                        else if (depressed || isPrimary) CrimsonGlow
                        else CrimsonCore.copy(alpha = 0.42f)
                    )
            )
        }
    }
}
