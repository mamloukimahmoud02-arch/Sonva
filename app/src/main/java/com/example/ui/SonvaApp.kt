package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.lyrics.LyricsParser
import com.example.data.model.AppLanguage
import com.example.ui.components.AppBackgroundLayer
import com.example.ui.navigation.ArtistDetailRoute
import com.example.ui.navigation.AudioCutterRoute
import com.example.ui.navigation.BackgroundEditorRoute
import com.example.ui.navigation.EditLyricsRoute
import com.example.ui.navigation.EqualizerRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LyricsRoute
import com.example.ui.navigation.MusicPlayerRoute
import com.example.ui.navigation.NotificationsSettingsRoute
import com.example.ui.navigation.PlaylistDetailRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.navigation.VideoPlayerRoute
import com.example.ui.navigation.WelcomeRoute
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.AudioCutterScreen
import com.example.ui.screens.BackgroundEditorScreen
import com.example.ui.screens.EditLyricsScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.SonvaTheme
import com.example.ui.viewmodel.SonvaLibraryViewModel
import com.example.ui.viewmodel.SonvaPlayerViewModel
import kotlinx.coroutines.launch

@Composable
fun SonvaApp(
  libraryVm: SonvaLibraryViewModel = viewModel(),
  playerVm: SonvaPlayerViewModel = viewModel(),
  startAtHomeForTests: Boolean = false,
) {
  val navController = rememberNavController()
  val scope = rememberCoroutineScope()

  val themeMode by libraryVm.themeMode.collectAsStateWithLifecycle()
  val language by libraryVm.language.collectAsStateWithLifecycle()
  val bgSettings by libraryVm.backgroundSettings.collectAsStateWithLifecycle()
  val userName by libraryVm.userName.collectAsStateWithLifecycle()
  val welcomeShown by libraryVm.welcomeShown.collectAsStateWithLifecycle()
  val allTracks by libraryVm.audioTracks.collectAsStateWithLifecycle()
  val filteredTracks by libraryVm.filteredSortedTracks.collectAsStateWithLifecycle()
  val artists by libraryVm.artistsGrouped.collectAsStateWithLifecycle()
  val customPlaylists by libraryVm.customPlaylists.collectAsStateWithLifecycle()
  val favoriteIds by libraryVm.favoriteIds.collectAsStateWithLifecycle()
  val videos by libraryVm.filteredVideos.collectAsStateWithLifecycle()
  val audioQuery by libraryVm.audioQuery.collectAsStateWithLifecycle()
  val videoQuery by libraryVm.videoQuery.collectAsStateWithLifecycle()
  val sortOrder by libraryVm.sortOrder.collectAsStateWithLifecycle()
  val hasPermission by libraryVm.hasMediaPermissions.collectAsStateWithLifecycle()
  val prepState by libraryVm.prepState.collectAsStateWithLifecycle()
  val notifSettings by libraryVm.notificationSettings.collectAsStateWithLifecycle()

  val playbackState by playerVm.playbackState.collectAsStateWithLifecycle()
  val visualizerFrame by playerVm.visualizerFrame.collectAsStateWithLifecycle()
  val visualizerNeedsMic by playerVm.visualizerNeedsMic.collectAsStateWithLifecycle()
  val videoState by playerVm.videoState.collectAsStateWithLifecycle()
  val eqState by playerVm.equalizerState.collectAsStateWithLifecycle()
  val lyricsState by playerVm.lyricsState.collectAsStateWithLifecycle()

  // Live preview overrides during Welcome flow before saving
  var previewLang by remember { mutableStateOf<AppLanguage?>(null) }
  var previewAccent by remember { mutableStateOf<Long?>(null) }

  val mediaPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) {
    libraryVm.refreshMediaPermissionStatus()
    libraryVm.scanAllMedia()
  }

  val requestMediaPermissions: () -> Unit = {
    val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.POST_NOTIFICATIONS,
      )
    } else {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    mediaPermLauncher.launch(perms)
  }

  val activeLanguage = previewLang ?: language
  val activeAccent = previewAccent ?: bgSettings.accentColorArgb

  SonvaTheme(
    themeMode = themeMode,
    accentColorArgb = activeAccent,
    language = activeLanguage,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      AppBackgroundLayer(
        themeMode = themeMode,
        backgroundSettings = bgSettings,
      )

      NavHost(
        navController = navController,
        startDestination = if (startAtHomeForTests) HomeRoute else SplashRoute,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
      ) {
        composable<SplashRoute> {
          SplashScreen(
            hasMediaPermission = hasPermission,
            welcomeShown = welcomeShown,
            prepState = prepState,
            onPermissionResult = {
              libraryVm.refreshMediaPermissionStatus()
              libraryVm.scanAllMedia()
            },
            onNavigateNext = { goToWelcome ->
              val dest: Any = if (goToWelcome) WelcomeRoute else HomeRoute
              navController.navigate(dest) {
                popUpTo<SplashRoute> { inclusive = true }
              }
            },
          )
        }

        composable<WelcomeRoute> {
          WelcomeScreen(
            initialLanguage = activeLanguage,
            initialName = userName,
            initialAccentArgb = activeAccent,
            prepState = prepState,
            hasMediaPermission = hasPermission,
            onRequestPermissions = requestMediaPermissions,
            onLanguagePreviewChange = { previewLang = it },
            onAccentPreviewChange = { previewAccent = it },
            onComplete = { name, chosenLang, chosenAccent ->
              scope.launch {
                libraryVm.prefs.setWelcomeCompleted(name, chosenLang, chosenAccent)
                previewLang = null
                previewAccent = null
                navController.navigate(HomeRoute) {
                  popUpTo<WelcomeRoute> { inclusive = true }
                }
              }
            },
          )
        }

        composable<HomeRoute> {
          HomeScreen(
            userName = userName,
            allTracks = allTracks,
            filteredTracks = filteredTracks,
            artists = artists,
            customPlaylists = customPlaylists,
            favoriteIds = favoriteIds,
            favoriteTracks = libraryVm.favoriteTracks(),
            mostPlayedTracks = libraryVm.mostPlayedTracks(),
            recentlyPlayedTracks = libraryVm.recentlyPlayedTracks(),
            videos = videos,
            audioQuery = audioQuery,
            videoQuery = videoQuery,
            sortOrder = sortOrder,
            hasMediaPermission = hasPermission,
            playbackState = playbackState,
            onGrantPermission = requestMediaPermissions,
            onAudioQueryChange = libraryVm::setAudioQuery,
            onVideoQueryChange = libraryVm::setVideoQuery,
            onSortOrderChange = libraryVm::setSortOrder,
            onMoveTrack = libraryVm::moveTrackInDefaultOrder,
            onPlayQueue = playerVm::playQueue,
            onShuffleAll = playerVm::playShuffled,
            onPlayNext = playerVm::playNext,
            onToggleFavorite = playerVm::toggleFavoriteById,
            onCreatePlaylist = libraryVm::createPlaylist,
            onRenamePlaylist = libraryVm::renamePlaylist,
            onDeletePlaylist = libraryVm::deletePlaylist,
            onAddTrackToPlaylist = libraryVm::addTrackToPlaylist,
            onOpenArtist = { artistName ->
              navController.navigate(ArtistDetailRoute(artistName))
            },
            onOpenPlaylist = { name, isSmart ->
              navController.navigate(PlaylistDetailRoute(name, isSmart))
            },
            onOpenVideo = { video ->
              navController.navigate(VideoPlayerRoute(video.id))
            },
            onOpenFullPlayer = { navController.navigate(MusicPlayerRoute) },
            onOpenLyrics = { id -> navController.navigate(LyricsRoute(id)) },
            onOpenEqualizer = { navController.navigate(EqualizerRoute) },
            onOpenCutter = { id -> navController.navigate(AudioCutterRoute(id)) },
            onOpenSettings = { navController.navigate(SettingsRoute) },
            onMiniPlayPause = playerVm::togglePlayPause,
            onMiniNext = playerVm::next,
            onMiniPrevious = playerVm::previous,
          )
        }

        composable<ArtistDetailRoute> { entry ->
          val route = entry.toRoute<ArtistDetailRoute>()
          val artistTracks = artists.firstOrNull { it.first == route.artistName }?.second.orEmpty()
          ArtistDetailScreen(
            artistName = route.artistName,
            tracks = artistTracks,
            favoriteIds = favoriteIds,
            customPlaylistNames = customPlaylists.map { it.name },
            playbackState = playbackState,
            onBack = { navController.popBackStack() },
            onPlayQueue = playerVm::playQueue,
            onShuffleAll = playerVm::playShuffled,
            onToggleFavorite = playerVm::toggleFavoriteById,
            onAddTrackToPlaylist = libraryVm::addTrackToPlaylist,
            onCreatePlaylist = libraryVm::createPlaylist,
            onOpenLyrics = { id -> navController.navigate(LyricsRoute(id)) },
            onOpenEqualizer = { navController.navigate(EqualizerRoute) },
            onOpenCutter = { id -> navController.navigate(AudioCutterRoute(id)) },
            onOpenPlayer = { navController.navigate(MusicPlayerRoute) },
            onMiniPlayPause = playerVm::togglePlayPause,
            onMiniNext = playerVm::next,
            onMiniPrevious = playerVm::previous,
            onPlayNext = playerVm::playNext,
          )
        }

        composable<PlaylistDetailRoute> { entry ->
          val route = entry.toRoute<PlaylistDetailRoute>()
          val listTracks = when {
            route.isSmart && route.playlistName == "smart_favorites" -> libraryVm.favoriteTracks()
            route.isSmart && route.playlistName == "smart_most_played" -> libraryVm.mostPlayedTracks()
            route.isSmart && route.playlistName == "smart_recently_played" -> libraryVm.recentlyPlayedTracks()
            else -> customPlaylists.firstOrNull { it.name == route.playlistName }?.tracks.orEmpty()
          }
          PlaylistDetailScreen(
            playlistKeyOrName = route.playlistName,
            isSmart = route.isSmart,
            tracks = listTracks,
            favoriteIds = favoriteIds,
            playbackState = playbackState,
            onBack = { navController.popBackStack() },
            onPlayQueue = playerVm::playQueue,
            onShuffleAll = playerVm::playShuffled,
            onToggleFavorite = playerVm::toggleFavoriteById,
            onRemoveFromPlaylist = { trackId ->
              libraryVm.removeTrackFromPlaylist(route.playlistName, trackId)
            },
            onOpenLyrics = { id -> navController.navigate(LyricsRoute(id)) },
            onOpenEqualizer = { navController.navigate(EqualizerRoute) },
            onOpenCutter = { id -> navController.navigate(AudioCutterRoute(id)) },
            onOpenPlayer = { navController.navigate(MusicPlayerRoute) },
            onMiniPlayPause = playerVm::togglePlayPause,
            onMiniNext = playerVm::next,
            onMiniPrevious = playerVm::previous,
            onPlayNext = playerVm::playNext,
          )
        }

        composable<MusicPlayerRoute> {
          MusicPlayerScreen(
            playbackState = playbackState,
            lyricsState = lyricsState,
            customPlaylistNames = customPlaylists.map { it.name },
            onClose = { navController.popBackStack() },
            onPlayPause = playerVm::togglePlayPause,
            onNext = playerVm::next,
            onPrevious = playerVm::previous,
            onSeekTo = playerVm::seekTo,
            onToggleFavorite = playerVm::toggleFavoriteCurrent,
            onToggleShuffle = playerVm::toggleShuffle,
            onCycleRepeat = playerVm::cycleRepeat,
            onJumpToQueueIndex = playerVm::jumpToQueueIndex,
            onAddTrackToPlaylist = libraryVm::addTrackToPlaylist,
            onCreatePlaylist = libraryVm::createPlaylist,
            onOpenLyrics = { id -> navController.navigate(LyricsRoute(id)) },
            onOpenEqualizer = { navController.navigate(EqualizerRoute) },
            onOpenCutter = { id -> navController.navigate(AudioCutterRoute(id)) },
          )
        }

        composable<LyricsRoute> { entry ->
          val route = entry.toRoute<LyricsRoute>()
          val track = if (route.trackId.isNotBlank()) {
            libraryVm.findTrackById(route.trackId) ?: playbackState.currentTrack
          } else {
            playbackState.currentTrack
          }
          if (track != null && lyricsState.trackId != track.id && !lyricsState.isLoading) {
            playerVm.loadLyricsForTrack(track, allowOnline = false)
          }
          LyricsScreen(
            track = track,
            playbackState = playbackState,
            lyricsState = lyricsState,
            onFetchOnline = { playerVm.loadLyricsForTrack(it, allowOnline = true) },
            onSeekTo = playerVm::seekTo,
            onOpenEdit = { id -> navController.navigate(EditLyricsRoute(id)) },
            onBack = { navController.popBackStack() },
            onPlayPause = playerVm::togglePlayPause,
            onNext = playerVm::next,
            onPrevious = playerVm::previous,
          )
        }

        composable<EditLyricsRoute> { entry ->
          val route = entry.toRoute<EditLyricsRoute>()
          val track = if (route.trackId.isNotBlank()) {
            libraryVm.findTrackById(route.trackId) ?: playbackState.currentTrack
          } else {
            playbackState.currentTrack
          }
          val initialRaw = if (track != null && lyricsState.trackId == track.id) {
            LyricsParser.formatToRawText(lyricsState.lines)
          } else ""
          EditLyricsScreen(
            track = track,
            initialRawText = initialRaw,
            onSave = playerVm::saveCustomLyrics,
            onClear = playerVm::clearCustomLyrics,
            onBack = { navController.popBackStack() },
          )
        }

        composable<EqualizerRoute> {
          EqualizerScreen(
            eqState = eqState,
            visualizerFrame = visualizerFrame,
            visualizerNeedsMic = visualizerNeedsMic,
            onSetVisualizerActive = playerVm::setVisualizerActive,
            onToggleEnabled = { enabled -> playerVm.updateEqualizer { it.copy(enabled = enabled) } },
            onSelectPreset = playerVm::selectEqPreset,
            onUpdateBand = playerVm::updateEqBand,
            onUpdateEffects = playerVm::updateEqualizer,
            onSaveCustomPreset = playerVm::saveCurrentAsCustomPreset,
            onReset = playerVm::resetEqualizer,
            onBack = { navController.popBackStack() },
          )
        }

        composable<AudioCutterRoute> { entry ->
          val route = entry.toRoute<AudioCutterRoute>()
          val track = if (route.trackId.isNotBlank()) {
            libraryVm.findTrackById(route.trackId) ?: playbackState.currentTrack
          } else {
            playbackState.currentTrack
          }
          AudioCutterScreen(
            track = track,
            onBack = { navController.popBackStack() },
          )
        }

        composable<VideoPlayerRoute> { entry ->
          val route = entry.toRoute<VideoPlayerRoute>()
          val video = libraryVm.findVideoById(route.videoId) ?: videoState.currentVideo
          VideoPlayerScreen(
            video = video,
            videoState = videoState,
            onStartVideo = playerVm::openVideo,
            onTogglePlayPause = playerVm::toggleVideoPlayPause,
            onSeekTo = playerVm::seekVideoTo,
            onSeekBy = playerVm::seekVideoBy,
            onSetSpeed = playerVm::setVideoSpeed,
            onToggleRepeat = playerVm::toggleVideoRepeat,
            onBack = {
              playerVm.stopVideoSession()
              navController.popBackStack()
            },
          )
        }

        composable<SettingsRoute> {
          SettingsScreen(
            userName = userName,
            language = language,
            themeMode = themeMode,
            accentColorArgb = bgSettings.accentColorArgb,
            onSetUserName = { name -> scope.launch { libraryVm.prefs.setUserName(name) } },
            onSetLanguage = { lang -> scope.launch { libraryVm.prefs.setLanguage(lang) } },
            onSetThemeMode = { mode -> scope.launch { libraryVm.prefs.setThemeMode(mode) } },
            onSelectAccentColor = { argb ->
              scope.launch {
                libraryVm.prefs.saveBackgroundSettings(
                  pickedImageUri = null,
                  keepExistingImage = bgSettings.imagePath != null,
                  opacity = bgSettings.opacity,
                  blur = bgSettings.blur,
                  accentColorArgb = argb,
                )
              }
            },
            onOpenBackgroundEditor = { navController.navigate(BackgroundEditorRoute) },
            onOpenNotificationSettings = { navController.navigate(NotificationsSettingsRoute) },
            onBack = { navController.popBackStack() },
          )
        }

        composable<BackgroundEditorRoute> {
          BackgroundEditorScreen(
            settings = bgSettings,
            onSave = { pickedUri, keepExisting, opacity, blur, accentArgb ->
              scope.launch {
                libraryVm.prefs.saveBackgroundSettings(
                  pickedImageUri = pickedUri,
                  keepExistingImage = keepExisting,
                  opacity = opacity,
                  blur = blur,
                  accentColorArgb = accentArgb,
                )
              }
            },
            onResetDefault = {
              scope.launch { libraryVm.prefs.removeBackgroundImage() }
            },
            onBack = { navController.popBackStack() },
          )
        }

        composable<NotificationsSettingsRoute> {
          NotificationsSettingsScreen(
            settings = notifSettings,
            onUpdate = { updated ->
              scope.launch { libraryVm.prefs.saveNotificationSettings(updated) }
            },
            onBack = { navController.popBackStack() },
          )
        }
      }
    }
  }
}
