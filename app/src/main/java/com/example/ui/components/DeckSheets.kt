package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CassetteTrack
import com.example.model.DeckUiState
import com.example.ui.theme.AmazonCyanBadge
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeckBorderSubtle
import com.example.ui.theme.DeckChassisDark
import com.example.ui.theme.DeckPanelSurface
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckLibraryBottomSheet(
    state: DeckUiState,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAmazonMusic: () -> Unit,
    onPickLocalAudio: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onToggleTapeHiss: (Boolean) -> Unit,
    onChangeTapeHissLevel: (Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeckChassisDark,
        contentColor = Color(0xFFF3F4F6),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 620.dp)
                .padding(horizontal = 16.dp),
        ) {
            // Segmented dark analog tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF060609))
                    .border(1.dp, DeckBorderSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SheetTabButton(
                    title = "AMAZON",
                    selected = selectedTab == 0,
                    accent = AmazonCyanBadge,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_amazon"),
                )
                SheetTabButton(
                    title = "FITAS (${state.queue.size})",
                    selected = selectedTab == 1,
                    accent = CrimsonGlow,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_local"),
                )
                SheetTabButton(
                    title = "ÁUDIO",
                    selected = selectedTab == 2,
                    accent = CrimsonGlow,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_audio"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> AmazonMusicTabContent(
                    state = state,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenAmazonMusic = {
                        onOpenAmazonMusic()
                        onDismiss()
                    },
                )
                1 -> LocalQueueTabContent(
                    queue = state.queue,
                    currentIndex = state.currentIndex,
                    activeTapeLabel = state.activeTapeLabel,
                    onPickLocalAudio = {
                        onPickLocalAudio()
                        onDismiss()
                    },
                    onSelectTrack = {
                        onSelectTrack(it)
                        onDismiss()
                    },
                )
                2 -> TapeAudioSettingsTab(
                    tapeHissEnabled = state.tapeHissEnabled,
                    tapeHissLevel = state.tapeHissLevel,
                    onToggleTapeHiss = onToggleTapeHiss,
                    onChangeTapeHissLevel = onChangeTapeHissLevel,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun SheetTabButton(
    title: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.72f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            fontFamily = ChakraPetchFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) accent else Color(0xFF8B909E),
            maxLines = 1,
        )
    }
}

@Composable
private fun AmazonMusicTabContent(
    state: DeckUiState,
    onOpenNotificationSettings: () -> Unit,
    onOpenAmazonMusic: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DeckPanelSurface)
                .border(
                    width = 1.dp,
                    color = if (state.isNotificationAccessGranted) AmazonCyanBadge.copy(alpha = 0.55f) else DeckBorderSubtle,
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(16.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.isNotificationAccessGranted) AmazonCyanBadge else CrimsonGlow
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isNotificationAccessGranted) {
                            if (state.isAmazonMusicActive) "AMAZON MUSIC CONECTADO"
                            else "ESCUTA DE MÍDIA ATIVA"
                        } else {
                            "CONECTAR AMAZON MUSIC"
                        },
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isNotificationAccessGranted) AmazonCyanBadge else Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (state.isNotificationAccessGranted) {
                        "Basta dar play em qualquer música ou playlist no Amazon Music. O adesivo do Lado A importa a capa automaticamente e os botões analógicos controlam a reprodução em tempo real."
                    } else {
                        "Ative o acesso a notificações do Android para o K7 Deck ler a capa da faixa, título, artista e progresso do Amazon Music — sem login e sem chave de API."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB5BAC6),
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (!state.isNotificationAccessGranted) {
                    Button(
                        onClick = onOpenNotificationSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonCore,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enable_notification_access_button"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ATIVAR ACESSO À MÍDIA",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AmazonCyanBadge,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Permissão de sessão de mídia ativa",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = AmazonCyanBadge,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = onOpenAmazonMusic,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_amazon_music_button"),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ABRIR AMAZON MUSIC",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalQueueTabContent(
    queue: List<CassetteTrack>,
    currentIndex: Int,
    activeTapeLabel: String?,
    onPickLocalAudio: () -> Unit,
    onSelectTrack: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onPickLocalAudio,
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonCore,
                contentColor = Color.White,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pick_local_audio_button"),
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "CARREGAR ÁUDIOS LOCAIS (MP3 / FLAC)",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFF5D6270),
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Nenhuma fita local carregada.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF9CA3AF),
                    )
                }
            }
        } else {
            if (!activeTapeLabel.isNullOrBlank()) {
                Text(
                    text = activeTapeLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = CrimsonGlow,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(queue) { index, track ->
                    val active = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) CrimsonDeep.copy(alpha = 0.4f) else DeckPanelSurface)
                            .border(
                                width = 1.dp,
                                color = if (active) CrimsonGlow.copy(alpha = 0.65f) else DeckBorderSubtle,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectTrack(index) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = String.format("%02d", index + 1),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) CrimsonGlow else Color(0xFF6B7280),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (active) Color.White else Color(0xFFD5D9E2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF8F96A6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (active) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CrimsonGlow)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TapeAudioSettingsTab(
    tapeHissEnabled: Boolean,
    tapeHissLevel: Float,
    onToggleTapeHiss: (Boolean) -> Unit,
    onChangeTapeHissLevel: (Float) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DeckPanelSurface)
            .border(1.dp, DeckBorderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = CrimsonGlow,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "RUÍDO ANALÓGICO (TAPE HISS)",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color.White,
                        )
                        Text(
                            text = "Chiado quente sutil durante a reprodução",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF9CA3AF),
                        )
                    }
                }
                Switch(
                    checked = tapeHissEnabled,
                    onCheckedChange = onToggleTapeHiss,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CrimsonCore,
                        uncheckedTrackColor = Color(0xFF23252E),
                    ),
                    modifier = Modifier.testTag("tape_hiss_switch"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "INTENSIDADE DO CHIADO",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = Color(0xFF9CA3AF),
                )
                Text(
                    text = "${(tapeHissLevel * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tapeHissEnabled) CrimsonGlow else Color(0xFF6B7280),
                )
            }

            Slider(
                value = tapeHissLevel,
                onValueChange = onChangeTapeHissLevel,
                enabled = tapeHissEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = CrimsonGlow,
                    activeTrackColor = CrimsonCore,
                    inactiveTrackColor = Color(0xFF262832),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tape_hiss_slider"),
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "O botão PREV também executa o som e a animação mecânica de rebobinamento antes de voltar a faixa.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF7B8292),
            )
        }
    }
}
