package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.CassetteSide
import com.example.model.CassetteTrack
import com.example.model.DeckUiState
import com.example.model.PlaybackSource
import com.example.ui.CassetteDeckScreen
import com.example.ui.theme.K7DeckTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("K7 Deck", context.getString(R.string.app_name))
    }

    @Test
    fun `3d crimson deck renders sticker side switch rewind and play controls`() {
        var playClicked = false
        var rewindClicked = false
        var selectedSide: CassetteSide = CassetteSide.SIDE_A

        val track = CassetteTrack(
            id = "amz_1",
            uri = "media://com.amazon.mp3",
            title = "Nightcall",
            artist = "Kavinsky",
            album = "OutRun",
            durationMs = 258_000L,
            source = PlaybackSource.AMAZON_MUSIC,
            sourceAppName = "Amazon Music",
        )

        composeRule.setContent {
            K7DeckTheme {
                CassetteDeckScreen(
                    state = DeckUiState(
                        currentTrack = track,
                        isPlaying = false,
                        isRewinding = false,
                        positionMs = 90_000L,
                        durationMs = 258_000L,
                        source = PlaybackSource.AMAZON_MUSIC,
                        cassetteSide = CassetteSide.SIDE_A,
                        isNotificationAccessGranted = true,
                        isAmazonMusicActive = true,
                    ),
                    reelImpulseTrigger = 0,
                    onPlayPause = { playClicked = true },
                    onPrevious = { rewindClicked = true },
                    onNext = {},
                    onSeekTo = {},
                    onSelectSide = { selectedSide = it },
                    onOpenNotificationSettings = {},
                    onOpenAmazonMusic = {},
                    onPickLocalAudio = {},
                    onSelectTrack = {},
                    onRequestAudioPermission = {},
                    onToggleTapeHiss = {},
                    onChangeTapeHissLevel = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithTag("cassette_tape_view").assertIsDisplayed()
        composeRule.onNodeWithTag("analog_vu_meter").assertIsDisplayed()
        composeRule.onNodeWithText("Nightcall").assertIsDisplayed()
        composeRule.onNodeWithTag("side_b_button").performScrollTo().performClick()
        assertEquals(CassetteSide.SIDE_B, selectedSide)
        composeRule.onNodeWithTag("previous_button").performScrollTo().performClick()
        assertTrue(rewindClicked)
        composeRule.onNodeWithTag("play_pause_button").performScrollTo().performClick()
        assertTrue(playClicked)
    }
}
