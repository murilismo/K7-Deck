package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CassetteSide
import com.example.model.CassetteTrack
import com.example.model.PlaybackSource
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders the REAL photorealistic 3D studio cassette assets (`img_cassette_side_a_3d.png` and
 * `img_cassette_side_b_3d.png`) tilted in a relaxed diagonal tabletop isometric perspective,
 * with live pixel-locked overlays for:
 * - Amazon Music / local album artwork sticker on Side A
 * - Spinning crimson sprocket hubs on BOTH sides (forward on play, fast reverse on rewind)
 * - Dynamic wound magnetic tape packs & transferring ribbon on Side B tied to track duration
 * - Smooth 180-degree 3D flip animation (never interrupting playback)
 */
@Composable
fun CassetteTapeView(
    track: CassetteTrack?,
    isPlaying: Boolean,
    isRewinding: Boolean,
    progress: Float,
    cassetteSide: CassetteSide,
    vuEnergy: Float,
    reelImpulseTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val isPreview = LocalInspectionMode.current

    val targetFlipDeg = if (cassetteSide == CassetteSide.SIDE_B) 180f else 0f
    val flipRotationY by animateFloatAsState(
        targetValue = targetFlipDeg,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "cassetteFlipY",
    )

    val flipFraction = (abs(flipRotationY - 90f) / 90f).coerceIn(0f, 1f)
    val liftFactor = 1f - flipFraction
    val dynamicScale = 1f + liftFactor * 0.08f
    val dynamicLiftY = (-liftFactor * 24f) * density

    var leftReelAngle by remember { mutableFloatStateOf(0f) }
    var rightReelAngle by remember { mutableFloatStateOf(28f) }
    var angularSpeed by remember { mutableFloatStateOf(0f) }
    var burstSpeed by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isRewinding, reelImpulseTrigger) {
        if (isRewinding) {
            burstSpeed = -700f
        } else if (reelImpulseTrigger != 0) {
            burstSpeed = if (reelImpulseTrigger > 0) 380f else -540f
        }

        if (!isPlaying && !isRewinding && abs(angularSpeed) <= 0.05f && abs(burstSpeed) <= 0.05f) {
            return@LaunchedEffect
        }

        var lastNanos = 0L
        while (isPlaying || isRewinding || abs(angularSpeed) > 0.05f || abs(burstSpeed) > 0.05f) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos

                val targetSpeed = when {
                    isRewinding -> -700f
                    isPlaying -> 78f
                    else -> 0f
                }
                val accel = if (isRewinding) 9.8f else if (isPlaying) 3.8f else 4.6f
                angularSpeed += (targetSpeed - angularSpeed) * (accel * dt).coerceAtMost(1f)
                burstSpeed *= (1f - 5.2f * dt).coerceIn(0f, 1f)

                val effective = angularSpeed + burstSpeed
                if (abs(effective) > 0.05f) {
                    val p = progress.coerceIn(0f, 1f)
                    val leftFactor = 0.85f + 0.45f * p
                    val rightFactor = 1.25f - 0.38f * p
                    leftReelAngle = (leftReelAngle + effective * leftFactor * dt) % 360f
                    rightReelAngle = (rightReelAngle + effective * rightFactor * dt) % 360f
                }
            }
        }
        angularSpeed = 0f
        burstSpeed = 0f
    }

    val showingBack = flipRotationY >= 90f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val glowPulse = if (isPlaying || isRewinding) (0.76f + vuEnergy.coerceIn(0f, 1f) * 0.42f) else 0.52f
    val cdText = stringResource(R.string.cd_cassette_deck)

    val previewSideA = if (isPreview) painterResource(R.drawable.img_cassette_side_a_3d) else null
    val previewSideB = if (isPreview) painterResource(R.drawable.img_cassette_side_b_3d) else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .aspectRatio(1.32f)
            .testTag("cassette_tape_view")
            .semantics { contentDescription = cdText },
        contentAlignment = Alignment.Center,
    ) {
        // Soft grounded contact shadow + diffused dark-crimson bounce on the wet obsidian table
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = 56f
                    rotationZ = -18f
                    scaleX = 1.02f + liftFactor * 0.14f
                    scaleY = 1.04f + liftFactor * 0.14f
                    translationY = 28f * density
                    cameraDistance = 18f * density
                }
        ) {
            val shadowAlpha = (1f - liftFactor * 0.38f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f * shadowAlpha),
                        Color.Black.copy(alpha = 0.34f * shadowAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.54f),
                    radius = size.width * 0.48f,
                ),
                topLeft = Offset(size.width * 0.04f, size.height * 0.12f),
                size = Size(size.width * 0.94f, size.height * 0.84f),
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonCore.copy(alpha = 0.24f * glowPulse * shadowAlpha),
                        CrimsonDeep.copy(alpha = 0.10f * glowPulse * shadowAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.28f, size.height * 0.62f),
                    radius = size.width * 0.40f,
                ),
                topLeft = Offset(size.width * -0.06f, size.height * 0.24f),
                size = Size(size.width * 0.72f, size.height * 0.70f),
            )
        }

        // Main chunky 3D real-render cassette tilted diagonally bottom-left -> top-right
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .aspectRatio(1.548f) // Exact ratio of trimmed 1000x647 real 3D renders
                .graphicsLayer {
                    rotationX = 32f
                    rotationZ = -17f
                    rotationY = flipRotationY
                    scaleX = dynamicScale
                    scaleY = dynamicScale
                    translationY = dynamicLiftY
                    cameraDistance = 24f * density
                },
        ) {
            // Subtle extruded chunky side-wall shadow layer behind the real PNG render for real 3D depth
            val thicknessPx = with(LocalDensity.current) { 14.dp.toPx() }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ox = -thicknessPx * 0.40f
                val oy = thicknessPx * 0.90f
                val cr = 14.dp.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF28181D).copy(alpha = 0.80f),
                            CrimsonDeep.copy(alpha = 0.50f * glowPulse),
                            Color(0xFF14151B).copy(alpha = 0.88f),
                        ),
                        start = Offset(ox, oy),
                        end = Offset(size.width, size.height + oy),
                    ),
                    topLeft = Offset(ox, oy),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(cr, cr),
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            CrimsonGlow.copy(alpha = 0.62f * glowPulse),
                            Color.White.copy(alpha = 0.14f),
                            CrimsonCore.copy(alpha = 0.40f * glowPulse),
                        ),
                        start = Offset(ox, oy + size.height * 0.25f),
                        end = Offset(size.width * 0.7f, size.height + oy),
                    ),
                    topLeft = Offset(ox, oy),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            if (!showingBack) {
                // REAL Side A Photorealistic Render (matte black front + transparent acrylic lower bridge)
                AsyncImage(
                    model = R.drawable.img_cassette_side_a_3d,
                    contentDescription = stringResource(R.string.cd_cassette_deck),
                    placeholder = previewSideA,
                    error = previewSideA,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )

                // Live Animated Tape Window & Spinning Sprockets aligned directly to real render holes!
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawSideALiveReelsAndTape(
                        progress = clampedProgress,
                        leftAngle = leftReelAngle,
                        rightAngle = rightReelAngle,
                        glowIntensity = glowPulse,
                    )
                }

                // Live Amazon Music / Local Album Cover Sticker seated precisely inside the recessed slot
                // (normalized bounds measured from 1000x647 render: left=0.080, top=0.088, w=0.840, h=0.216)
                Box(
                    modifier = Modifier
                        .offset(
                            x = maxWidth * 0.081f,
                            y = maxHeight * 0.089f,
                        )
                        .width(maxWidth * 0.838f)
                        .height(maxHeight * 0.214f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF15161B), Color(0xFF0E0F13))
                            )
                        )
                        .border(
                            width = 0.8.dp,
                            color = CrimsonGlow.copy(alpha = 0.28f * glowPulse),
                            shape = RoundedCornerShape(6.dp),
                        ),
                ) {
                    SideAStickerOverlay(
                        track = track,
                        isRewinding = isRewinding,
                        glowIntensity = glowPulse,
                    )
                }
            } else {
                // REAL Side B Photorealistic Render (entire crystal-clear smoked acrylic rear)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = -1f }, // un-mirror after 180-deg Y flip!
                ) {
                    // Dynamic live magnetic tape spools BEHIND the translucent glass render highlights
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawSideBLiveTapePacks(
                            progress = clampedProgress,
                            glowIntensity = glowPulse,
                        )
                    }

                    AsyncImage(
                        model = R.drawable.img_cassette_side_b_3d,
                        contentDescription = stringResource(R.string.cd_cassette_deck),
                        placeholder = previewSideB,
                        error = previewSideB,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.86f),
                    )

                    // Crisp rotating sprocket teeth & transferring tape ribbon ON TOP for razor-sharp motion
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawSideBLiveSprocketsAndRibbon(
                            progress = clampedProgress,
                            leftAngle = leftReelAngle,
                            rightAngle = rightReelAngle,
                            glowIntensity = glowPulse,
                        )
                    }

                    // Minimal etched acrylic marking along upper rear rim
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .align(Alignment.TopCenter)
                            .padding(top = this@BoxWithConstraints.maxHeight * 0.092f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "LADO B • CLEAR ACRYLIC",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD6DAE6).copy(alpha = 0.72f),
                        )
                        Text(
                            text = if (isRewinding) "◄◄ REW" else "CHROME II",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonGlow.copy(alpha = 0.88f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SideAStickerOverlay(
    track: CassetteTrack?,
    isRewinding: Boolean,
    glowIntensity: Float,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Subtle moody crimson racing hairline across upper edge of sticker
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            CrimsonDeep,
                            CrimsonGlow.copy(alpha = 0.88f * glowIntensity),
                            CrimsonDeep,
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Album Artwork slot inside sticker (real Amazon Music / local Bitmap!)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF06070A))
                    .border(0.8.dp, Color(0xFF333642), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    track?.artworkBitmap != null -> {
                        Image(
                            bitmap = track.artworkBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_album_cover),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    track?.localArtwork != null -> {
                        AsyncImage(
                            model = track.localArtwork,
                            contentDescription = stringResource(R.string.cd_album_cover),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = CrimsonGlow.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = when {
                        isRewinding -> "◄◄ REBOBINANDO"
                        track?.source == PlaybackSource.AMAZON_MUSIC ->
                            (track.sourceAppName ?: "AMAZON MUSIC").uppercase()
                        track?.source == PlaybackSource.LOCAL -> "FITA LOCAL • ANALOG"
                        else -> "DECK STANDBY"
                    },
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 6.5.sp,
                        lineHeight = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = CrimsonGlow.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track?.title ?: "Nenhuma música tocando",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = Color(0xFFF5F6F8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track?.artist ?: "Conecte o Amazon Music ou carregue faixas",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 8.sp,
                        lineHeight = 9.5.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = Color(0xFFA0A6B4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(CrimsonCore.copy(alpha = 0.88f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "A",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

private fun DrawScope.drawSideALiveReelsAndTape(
    progress: Float,
    leftAngle: Float,
    rightAngle: Float,
    glowIntensity: Float,
) {
    val leftCenter = Offset(size.width * 0.296f, size.height * 0.453f)
    val rightCenter = Offset(size.width * 0.704f, size.height * 0.453f)
    val hubR = size.height * 0.088f
    val accent = CrimsonGlow.copy(alpha = 0.86f * glowIntensity)

    // Subtle live tape-edge shift visible inside center viewing window (0.386..0.614, 0.365..0.542)
    val winPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(
                    left = size.width * 0.388f,
                    top = size.height * 0.368f,
                    right = size.width * 0.612f,
                    bottom = size.height * 0.540f,
                ),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
        )
    }

    drawContext.canvas.save()
    drawContext.canvas.clipPath(winPath)
    val minR = size.height * 0.095f
    val maxR = size.height * 0.275f
    val minSq = minR * minR
    val maxSq = maxR * maxR
    val leftR = sqrt(maxSq * (1f - progress) + minSq * progress)
    val rightR = sqrt(minSq * (1f - progress) + maxSq * progress)
    drawCircle(color = Color(0xFF3A1E15).copy(alpha = 0.85f), radius = leftR, center = leftCenter)
    drawCircle(color = Color(0xFF3A1E15).copy(alpha = 0.85f), radius = rightR, center = rightCenter)
    drawCircle(
        color = accent.copy(alpha = 0.25f),
        radius = leftR,
        center = leftCenter,
        style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
        color = accent.copy(alpha = 0.25f),
        radius = rightR,
        center = rightCenter,
        style = Stroke(width = 1.dp.toPx()),
    )
    drawContext.canvas.restore()

    // Crisp rotating sprocket teeth right over the real photographic hubs
    drawLiveSprocketTeeth(leftCenter, hubR, leftAngle, accent)
    drawLiveSprocketTeeth(rightCenter, hubR, rightAngle, accent)
}

private fun DrawScope.drawSideBLiveTapePacks(
    progress: Float,
    glowIntensity: Float,
) {
    val leftCenter = Offset(size.width * 0.296f, size.height * 0.454f)
    val rightCenter = Offset(size.width * 0.704f, size.height * 0.454f)
    val minR = size.height * 0.135f
    val maxR = size.height * 0.285f
    val minSq = minR * minR
    val maxSq = maxR * maxR
    val leftTapeR = sqrt(maxSq * (1f - progress) + minSq * progress)
    val rightTapeR = sqrt(minSq * (1f - progress) + maxSq * progress)

    // Deep smoked interior base so background droplets don't fight with spinning tape packs
    drawRoundRect(
        color = Color(0xFF0A080A).copy(alpha = 0.68f),
        topLeft = Offset(size.width * 0.03f, size.height * 0.03f),
        size = Size(size.width * 0.94f, size.height * 0.72f),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
    )

    // Physical wound magnetic oxide tape spools growing/shrinking across song duration
    for ((center, radius) in listOf(leftCenter to leftTapeR, rightCenter to rightTapeR)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3E2219),
                    Color(0xFF1A0E0A),
                    Color(0xFF4F2A1E),
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        var ringR = minR * 0.85f
        val step = 3.6.dp.toPx()
        while (ringR < radius - 1.dp.toPx()) {
            drawCircle(
                color = Color.Black.copy(alpha = 0.42f),
                radius = ringR,
                center = center,
                style = Stroke(width = 0.8.dp.toPx()),
            )
            ringR += step
        }
        drawCircle(
            color = CrimsonGlow.copy(alpha = 0.30f * glowIntensity),
            radius = radius,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawSideBLiveSprocketsAndRibbon(
    progress: Float,
    leftAngle: Float,
    rightAngle: Float,
    glowIntensity: Float,
) {
    val leftCenter = Offset(size.width * 0.296f, size.height * 0.454f)
    val rightCenter = Offset(size.width * 0.704f, size.height * 0.454f)
    val hubR = size.height * 0.095f
    val accent = CrimsonGlow.copy(alpha = 0.88f * glowIntensity)

    val minR = size.height * 0.135f
    val maxR = size.height * 0.285f
    val minSq = minR * minR
    val maxSq = maxR * maxR
    val leftTapeR = sqrt(maxSq * (1f - progress) + minSq * progress)
    val rightTapeR = sqrt(minSq * (1f - progress) + maxSq * progress)

    // Lower rollers on real Side B image (normalized ~0.104, 0.892 and 0.896, 0.892)
    val leftRoller = Offset(size.width * 0.104f, size.height * 0.892f)
    val rightRoller = Offset(size.width * 0.896f, size.height * 0.892f)

    // Active brown magnetic oxide ribbon transferring across spools -> guide rollers -> magnetic head
    val ribbonPath = Path().apply {
        moveTo(leftCenter.x - leftTapeR * 0.85f, leftCenter.y + leftTapeR * 0.48f)
        lineTo(leftRoller.x - 5.dp.toPx(), leftRoller.y)
        lineTo(size.width * 0.16f, size.height * 0.94f)
        lineTo(size.width * 0.84f, size.height * 0.94f)
        lineTo(rightRoller.x + 5.dp.toPx(), rightRoller.y)
        lineTo(rightCenter.x + rightTapeR * 0.85f, rightCenter.y + rightTapeR * 0.48f)
    }
    drawPath(
        path = ribbonPath,
        color = Color(0xFF6B3A26).copy(alpha = 0.82f),
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
    )

    // Direct upper indicator tape transfer line between left & right hubs
    drawLine(
        color = Color(0xFF7D452D).copy(alpha = 0.58f),
        start = Offset(leftCenter.x + hubR, leftCenter.y + hubR * 1.1f),
        end = Offset(rightCenter.x - hubR, rightCenter.y + hubR * 1.1f),
        strokeWidth = 2.dp.toPx(),
    )

    // Rotating crisp toothed sprocket hubs on top
    drawLiveSprocketTeeth(leftCenter, hubR, leftAngle, accent)
    drawLiveSprocketTeeth(rightCenter, hubR, rightAngle, accent)
}

private fun DrawScope.drawLiveSprocketTeeth(
    center: Offset,
    hubRadius: Float,
    angleDegrees: Float,
    accent: Color,
) {
    rotate(degrees = angleDegrees, pivot = center) {
        // 6 inner rotating drive teeth
        for (i in 0 until 6) {
            val theta = (i * 60.0) * (PI / 180.0)
            val innerR = hubRadius * 0.52f
            val outerR = hubRadius * 0.84f
            drawLine(
                color = if (i % 2 == 0) accent else Color(0xFFE4E7EE).copy(alpha = 0.72f),
                start = Offset(
                    center.x + (cos(theta) * innerR).toFloat(),
                    center.y + (sin(theta) * innerR).toFloat(),
                ),
                end = Offset(
                    center.x + (cos(theta) * outerR).toFloat(),
                    center.y + (sin(theta) * outerR).toFloat(),
                ),
                strokeWidth = hubRadius * 0.19f,
                cap = StrokeCap.Butt,
            )
        }

        // 3 radial alignment spokes so rotation speed & reverse rewind are unmistakably legible
        for (i in 0 until 3) {
            val theta = (i * 120.0) * (PI / 180.0)
            drawLine(
                color = accent,
                start = Offset(
                    center.x + (cos(theta) * hubRadius * 0.88f).toFloat(),
                    center.y + (sin(theta) * hubRadius * 0.88f).toFloat(),
                ),
                end = Offset(
                    center.x + (cos(theta) * hubRadius * 1.15f).toFloat(),
                    center.y + (sin(theta) * hubRadius * 1.15f).toFloat(),
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
