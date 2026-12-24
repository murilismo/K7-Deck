package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.K7MediaListenerService
import com.example.ui.CassetteDeckScreen
import com.example.ui.DeckViewModel
import com.example.ui.theme.K7DeckTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val reelImpulse by viewModel.reelImpulseTrigger.collectAsStateWithLifecycle()

            val audioPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.loadLocalAudioUris(uris)
                }
            }

            val audioPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                viewModel.onAudioPermissionResult(granted)
            }

            LaunchedEffect(Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onAudioPermissionResult(granted)
            }

            K7DeckTheme {
                CassetteDeckScreen(
                    state = state,
                    reelImpulseTrigger = reelImpulse,
                    onPlayPause = viewModel::togglePlayPause,
                    onPrevious = viewModel::skipPreviousWithRewind,
                    onNext = viewModel::skipNext,
                    onSeekTo = viewModel::seekTo,
                    onSelectSide = viewModel::selectSide,
                    onOpenNotificationSettings = { openNotificationAccessSettings() },
                    onOpenAmazonMusic = { openAmazonMusicApp() },
                    onPickLocalAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    onSelectTrack = viewModel::playTrackAtIndex,
                    onRequestAudioPermission = {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onToggleTapeHiss = viewModel::setTapeHissEnabled,
                    onChangeTapeHissLevel = viewModel::setTapeHissLevel,
                    onDismissBanner = viewModel::clearMessages,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForegroundChanged(true)
    }

    override fun onStop() {
        viewModel.onForegroundChanged(false)
        super.onStop()
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        runCatching { startActivity(intent) }
    }

    private fun openAmazonMusicApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage(K7MediaListenerService.AMAZON_MUSIC_PACKAGE)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://music.amazon.com"))
            runCatching { startActivity(webIntent) }
        }
    }
}
