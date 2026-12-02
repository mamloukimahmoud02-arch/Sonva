package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AppLanguage
import com.example.data.model.AudioTrack
import com.example.data.model.LibraryPreparationState
import com.example.data.model.SonvaThemeMode
import com.example.data.model.TrackSortOrder
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.SonvaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SonvaUiRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `welcome onboarding captures language, display name, and finishes`() {
    var completedName = ""
    var completedLang = AppLanguage.AR

    composeRule.setContent {
      SonvaTheme(language = AppLanguage.EN) {
        WelcomeScreen(
          initialLanguage = AppLanguage.EN,
          initialName = "",
          initialAccentArgb = 0xFFFF9D2EL,
          prepState = LibraryPreparationState(audioCount = 12, videoCount = 4),
          onLanguagePreviewChange = {},
          onAccentPreviewChange = {},
          onComplete = { name, lang, _ ->
            completedName = name
            completedLang = lang
          },
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("welcome_lang_en").performScrollTo().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("welcome_name_input").performScrollTo().performTextInput("Tariq")
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("welcome_grant_permission_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("welcome_next_button").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals("Tariq", completedName)
    assertEquals(AppLanguage.EN, completedLang)
  }

  @Test
  fun `music library filters tracks and creates playlist via dialog`() {
    val sampleTracks = listOf(
      AudioTrack(id = "1", uri = "u1", title = "Desert Dawn", artist = "Layla", album = "", durationMs = 180_000L),
      AudioTrack(id = "2", uri = "u2", title = "Neon Pulse", artist = "Zayd", album = "", durationMs = 200_000L),
    )
    var createdPlaylistName = ""

    composeRule.setContent {
      var query by androidx.compose.runtime.remember { mutableStateOf("") }
      val visible = sampleTracks.filter {
        query.isBlank() || it.displayTitle.contains(query, ignoreCase = true)
      }
      SonvaTheme(language = AppLanguage.EN) {
        MusicLibraryScreen(
          tracks = visible,
          allTracksCount = sampleTracks.size,
          artists = emptyList(),
          customPlaylists = emptyList(),
          favoriteIds = emptySet(),
          favoriteTracks = emptyList(),
          mostPlayedTracks = emptyList(),
          recentlyPlayedTracks = emptyList(),
          currentPlayingTrackId = null,
          isPlaying = false,
          query = query,
          sortOrder = TrackSortOrder.DEFAULT,
          hasMediaPermission = true,
          onGrantPermission = {},
          onQueryChange = { query = it },
          onSortOrderChange = {},
          onMoveTrack = { _, _ -> },
          onPlayTrack = { _, _ -> },
          onShuffleAll = {},
          onToggleFavorite = {},
          onCreatePlaylist = { createdPlaylistName = it },
          onRenamePlaylist = { _, _ -> },
          onDeletePlaylist = {},
          onAddTrackToPlaylist = { _, _ -> },
          onOpenArtist = {},
          onOpenPlaylist = { _, _ -> },
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("track_card_1").assertIsDisplayed()
    composeRule.onNodeWithTag("track_card_2").assertIsDisplayed()

    composeRule.onNodeWithTag("audio_search_input").performTextInput("Neon")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("track_card_2").assertIsDisplayed()
    composeRule.onNodeWithTag("track_card_1").assertDoesNotExist()

    composeRule.onNodeWithTag("tab_playlists").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("create_playlist_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("playlist_name_input").performTextInput("Late Drive")
    composeRule.onNodeWithTag("playlist_dialog_confirm").performClick()
    composeRule.waitForIdle()

    assertEquals("Late Drive", createdPlaylistName)
  }

  @Test
  fun `settings screen switches language dynamically between Arabic and English`() {
    composeRule.setContent {
      var lang by androidx.compose.runtime.remember { mutableStateOf(AppLanguage.AR) }
      var theme by androidx.compose.runtime.remember { mutableStateOf(SonvaThemeMode.COLORFUL) }
      SonvaTheme(themeMode = theme, language = lang) {
        SettingsScreen(
          userName = "Mazen",
          language = lang,
          themeMode = theme,
          onSetUserName = {},
          onSetLanguage = { lang = it },
          onSetThemeMode = { theme = it },
          onOpenBackgroundEditor = {},
          onOpenNotificationSettings = {},
          onBack = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("الإعدادات").assertIsDisplayed()

    composeRule.onNodeWithTag("settings_lang_en").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Settings").assertIsDisplayed()
  }

  @Test
  fun `home screen uses four top tabs including videos without bottom navigation bar`() {
    val sampleTrack = AudioTrack(id = "1", uri = "u1", title = "Desert Dawn", artist = "Layla", album = "", durationMs = 180_000L)
    val sampleVideo = com.example.data.model.VideoItem(
      id = "v1",
      uri = "vu1",
      title = "Live Session",
      displayName = "live_session.mp4",
      durationMs = 95_000L,
      width = 1920,
      height = 1080,
    )

    composeRule.setContent {
      SonvaTheme(language = AppLanguage.EN) {
        com.example.ui.screens.HomeScreen(
          userName = "Mahmoud",
          allTracks = listOf(sampleTrack),
          filteredTracks = listOf(sampleTrack),
          artists = listOf("Layla" to listOf(sampleTrack)),
          customPlaylists = emptyList(),
          favoriteIds = emptySet(),
          favoriteTracks = emptyList(),
          mostPlayedTracks = emptyList(),
          recentlyPlayedTracks = emptyList(),
          videos = listOf(sampleVideo),
          audioQuery = "",
          videoQuery = "",
          sortOrder = TrackSortOrder.DEFAULT,
          hasMediaPermission = true,
          playbackState = com.example.data.model.PlaybackSnapshot(),
          onGrantPermission = {},
          onAudioQueryChange = {},
          onVideoQueryChange = {},
          onSortOrderChange = {},
          onMoveTrack = { _, _ -> },
          onPlayQueue = { _, _ -> },
          onShuffleAll = {},
          onToggleFavorite = {},
          onCreatePlaylist = {},
          onRenamePlaylist = { _, _ -> },
          onDeletePlaylist = {},
          onAddTrackToPlaylist = { _, _ -> },
          onOpenArtist = {},
          onOpenPlaylist = { _, _ -> },
          onOpenVideo = {},
          onOpenFullPlayer = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onOpenSettings = {},
          onMiniPlayPause = {},
          onMiniNext = {},
          onMiniPrevious = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_all_tracks").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_artists").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_playlists").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_videos").assertIsDisplayed()
    composeRule.onNodeWithTag("nav_bar_music").assertDoesNotExist()
    composeRule.onNodeWithTag("nav_bar_videos").assertDoesNotExist()

    composeRule.onNodeWithTag("track_card_1").assertIsDisplayed()

    composeRule.onNodeWithTag("tab_videos").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("video_card_v1").assertIsDisplayed()
  }

  @Test
  fun `lyrics screen renders track header tabs, synced line, and playback dock`() {
    val track = AudioTrack(
      id = "t1",
      uri = "u1",
      title = "Sunset Lover",
      artist = "Petit Biscuit",
      album = "Presence",
      durationMs = 237_000L,
    )
    val lyricsState = com.example.ui.viewmodel.LyricsUiState(
      trackId = "t1",
      lines = listOf(
        com.example.data.model.LyricLine(0L, "I can't help myself"),
        com.example.data.model.LyricLine(5_000L, "When I think about you"),
      ),
      sourceType = com.example.data.lyrics.LyricsSourceType.CUSTOM,
    )
    var playPauseClicked = false

    composeRule.setContent {
      SonvaTheme(language = AppLanguage.EN) {
        com.example.ui.screens.LyricsScreen(
          track = track,
          playbackState = com.example.data.model.PlaybackSnapshot(
            playing = true,
            positionMs = 6_000L,
            durationMs = 237_000L,
            currentTrack = track,
          ),
          lyricsState = lyricsState,
          onFetchOnline = {},
          onSeekTo = {},
          onOpenEdit = {},
          onBack = {},
          onPlayPause = { playPauseClicked = true },
          onNext = {},
          onPrevious = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("Song Lyrics").assertIsDisplayed()
    composeRule.onNodeWithText("Sunset Lover").assertIsDisplayed()
    composeRule.onNodeWithTag("lyrics_tab_text").assertIsDisplayed()
    composeRule.onNodeWithTag("lyrics_tab_details").assertIsDisplayed()
    composeRule.onNodeWithTag("lyrics_translate_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("lyrics_share_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("lyrics_play_pause_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(true, playPauseClicked)

    composeRule.onNodeWithTag("lyrics_tab_details").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Presence").performScrollTo().assertIsDisplayed()
  }
}
