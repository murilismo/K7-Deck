package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CassetteSide
import com.example.model.DeckUiState
import com.example.model.PlaybackSource
import com.example.ui.components.AnalogSideSelectorSwitch
import com.example.ui.components.AnalogTransportDeck
import com.example.ui.components.AnalogVuMeterPanel
import com.example.ui.components.CassetteTapeView
import com.example.ui.components.DeckLibraryBottomSheet
import com.example.ui.components.WetObsidianPlatformBackground
import com.example.ui.theme.AmazonCyanBadge
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeckBorderSubtle
import com.example.ui.theme.DeckPanelSurface
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CassetteDeckScreen(
    state: DeckUiState,
    reelImpulseTrigger: Int,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectSide: (CassetteSide) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAmazonMusic: () -> Unit,
    onPickLocalAudio: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onToggleTapeHiss: (Boolean) -> Unit,
    onChangeTapeHissLevel: (Float) -> Unit,
    onDismissBanner: () -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    var sheetInitialTab by remember { mutableIntStateOf(0) }

    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val vuEnergy = ((state.vuState.leftLevel + state.vuState.rightLevel) * 0.5f).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Slightly damp obsidian studio surface with diffused dark-crimson light & micro-droplets
        WetObsidianPlatformBackground(
            vuEnergy = vuEnergy,
            isActive = state.isPlaying || state.isRewinding,
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val isExpanded = maxWidth >= 720.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DeckTopBar(
                            state = state,
                            onOpenAmazonSheet = {
                                sheetInitialTab = 0
                                showSheet = true
                            },
                            onOpenAudioSettings = {
                                sheetInitialTab = 2
                                showSheet = true
                            },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CassetteTapeView(
                            track = state.currentTrack,
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            progress = progress,
                            cassetteSide = state.cassetteSide,
                            vuEnergy = vuEnergy,
                            reelImpulseTrigger = reelImpulseTrigger,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TapeProgressBar(
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            progress = progress,
                            isRewinding = state.isRewinding,
                            enabled = state.currentTrack != null,
                            onSeekTo = onSeekTo,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        StatusBanner(state = state, onDismiss = onDismissBanner)
                        AnalogVuMeterPanel(
                            vuState = state.vuState,
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            hasAudioPermission = state.hasAudioPermission,
                            onRequestAudioPermission = onRequestAudioPermission,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        AnalogSideSelectorSwitch(
                            currentSide = state.cassetteSide,
                            onSelectSide = onSelectSide,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AnalogTransportDeck(
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            hasTrack = state.currentTrack != null || state.queue.isNotEmpty(),
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onLibrary = {
                                sheetInitialTab = if (state.queue.isNotEmpty()) 1 else 0
                                showSheet = true
                            },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DeckTopBar(
                            state = state,
                            onOpenAmazonSheet = {
                                sheetInitialTab = 0
                                showSheet = true
                            },
                            onOpenAudioSettings = {
                                sheetInitialTab = 2
                                showSheet = true
                            },
                        )
                        StatusBanner(state = state, onDismiss = onDismissBanner)
                        Spacer(modifier = Modifier.height(8.dp))
                        AnalogVuMeterPanel(
                            vuState = state.vuState,
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            hasAudioPermission = state.hasAudioPermission,
                            onRequestAudioPermission = onRequestAudioPermission,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Centerpiece chunky 3D isometric cassette tape over damp platform
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CassetteTapeView(
                            track = state.currentTrack,
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            progress = progress,
                            cassetteSide = state.cassetteSide,
                            vuEnergy = vuEnergy,
                            reelImpulseTrigger = reelImpulseTrigger,
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        TapeProgressBar(
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            progress = progress,
                            isRewinding = state.isRewinding,
                            enabled = state.currentTrack != null,
                            onSeekTo = onSeekTo,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Analog mechanical Side A/B sliding switch + Piano-key transport deck
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnalogSideSelectorSwitch(
                            currentSide = state.cassetteSide,
                            onSelectSide = onSelectSide,
                        )

                        AnalogTransportDeck(
                            isPlaying = state.isPlaying,
                            isRewinding = state.isRewinding,
                            hasTrack = state.currentTrack != null || state.queue.isNotEmpty(),
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onLibrary = {
                                sheetInitialTab = if (state.queue.isNotEmpty()) 1 else 0
                                showSheet = true
                            },
                        )
                    }
                }
            }
        }
    }

    if (showSheet) {
        DeckLibraryBottomSheet(
            state = state,
            initialTab = sheetInitialTab,
            onDismiss = { showSheet = false },
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenAmazonMusic = onOpenAmazonMusic,
            onPickLocalAudio = onPickLocalAudio,
            onSelectTrack = onSelectTrack,
            onToggleTapeHiss = onToggleTapeHiss,
            onChangeTapeHissLevel = onChangeTapeHissLevel,
        )
    }
}

@Composable
private fun DeckTopBar(
    state: DeckUiState,
    onOpenAmazonSheet: () -> Unit,
    onOpenAudioSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CrimsonGlow)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "K7 DECK",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = Color.White,
                )
            }
            Text(
                text = when (state.source) {
                    PlaybackSource.AMAZON_MUSIC ->
                        (state.currentTrack?.sourceAppName ?: "AMAZON MUSIC").uppercase()
                    PlaybackSource.LOCAL -> "FITA LOCAL • ANALOG"
                    PlaybackSource.NONE ->
                        if (state.isNotificationAccessGranted) "AGUARDANDO MÍDIA" else "MODO OFFLINE"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                color = Color(0xFF9CA3AF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Subtle Tape Hiss shortcut indicator
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (state.tapeHissEnabled) CrimsonDeep.copy(alpha = 0.35f) else DeckPanelSurface)
                    .border(
                        width = 1.dp,
                        color = if (state.tapeHissEnabled) CrimsonCore.copy(alpha = 0.5f) else DeckBorderSubtle,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = onOpenAudioSettings)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 9.dp, vertical = 7.dp)
                    .testTag("top_hiss_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Ajustes de ruído analógico",
                    tint = if (state.tapeHissEnabled) CrimsonGlow else Color(0xFF7B8292),
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "HISS",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.tapeHissEnabled) CrimsonGlow else Color(0xFF7B8292),
                )
            }

            // Amazon Music connection badge
            val badgeAccent = if (state.isNotificationAccessGranted) AmazonCyanBadge else CrimsonGlow
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeAccent.copy(alpha = 0.14f))
                    .border(1.dp, badgeAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAmazonSheet)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("top_amazon_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = stringResource(R.string.cd_amazon_connect),
                    tint = badgeAccent,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "AMAZON",
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeAccent,
                )
            }
        }
    }
}

@Composable
private fun TapeProgressBar(
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    isRewinding: Boolean,
    enabled: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isDragging) dragProgress else progress

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .padding(horizontal = 6.dp),
    ) {
        Slider(
            value = displayProgress,
            onValueChange = { value ->
                isDragging = true
                dragProgress = value
            },
            onValueChangeFinished = {
                isDragging = false
                onSeekTo((dragProgress * durationMs.coerceAtLeast(1L)).toLong())
            },
            enabled = enabled && !isRewinding,
            colors = SliderDefaults.colors(
                thumbColor = CrimsonGlow,
                activeTrackColor = CrimsonCore,
                inactiveTrackColor = Color(0xFF1E1F27),
                disabledThumbColor = Color(0xFF454957),
                disabledActiveTrackColor = Color(0xFF2B1B20),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .testTag("tape_progress_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val currentDisplayMs = if (isDragging) (dragProgress * durationMs).toLong() else positionMs
            Text(
                text = formatTime(currentDisplayMs),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = if (enabled) CrimsonGlow else Color(0xFF6B7280),
            )
            Text(
                text = if (isRewinding) "◄◄ REBOBINANDO" else "FITA ${(displayProgress * 100).toInt()}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                color = if (isRewinding) CrimsonGlow else Color(0xFF7D8496),
            )
            Text(
                text = formatTime(durationMs),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.5.sp,
                color = Color(0xFF9CA3AF),
            )
        }
    }
}

@Composable
private fun StatusBanner(
    state: DeckUiState,
    onDismiss: () -> Unit,
) {
    if (state.isLoadingTracks) {
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            color = CrimsonGlow,
            trackColor = Color(0xFF1A1518),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp)),
        )
    }

    val bannerText = state.errorMessage ?: state.statusMessage
    AnimatedVisibility(visible = !bannerText.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CrimsonDeep.copy(alpha = 0.42f))
                .border(1.dp, CrimsonGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = bannerText.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Fechar aviso",
                    tint = Color(0xFFD1D5DB),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return String.format("%02d:%02d", minutes, seconds)
}
