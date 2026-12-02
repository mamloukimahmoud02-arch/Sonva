package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.MediaStoreRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AudioTrack
import com.example.data.model.BackgroundSettings
import com.example.data.model.LibraryPreparationState
import com.example.data.model.NotificationSettings
import com.example.data.model.PlaylistSummary
import com.example.data.model.SonvaThemeMode
import com.example.data.model.TrackSortOrder
import com.example.data.model.VideoItem
import com.example.data.preferences.UserPreferencesRepository
import com.example.playback.MediaEngineHolder
import com.example.playback.NewAudioMonitorScheduler
import com.example.playback.NewAudioNotificationHelper
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class SonvaLibraryViewModel(application: Application) : AndroidViewModel(application) {

  private val ctx = application.applicationContext
  val prefs = UserPreferencesRepository.getInstance(ctx)

  private val _audioTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
  val audioTracks: StateFlow<List<AudioTrack>> = _audioTracks.asStateFlow()

  private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
  val videos: StateFlow<List<VideoItem>> = _videos.asStateFlow()

  private val _prepState = MutableStateFlow(LibraryPreparationState(isPreparing = true))
  val prepState: StateFlow<LibraryPreparationState> = _prepState.asStateFlow()

  private val _hasMediaPermissions = MutableStateFlow(
    MediaStoreRepository.hasAudioPermission(ctx)
  )
  val hasMediaPermissions: StateFlow<Boolean> = _hasMediaPermissions.asStateFlow()

  private val _audioQuery = MutableStateFlow("")
  val audioQuery: StateFlow<String> = _audioQuery.asStateFlow()

  private val _videoQuery = MutableStateFlow("")
  val videoQuery: StateFlow<String> = _videoQuery.asStateFlow()

  private val _sortOrder = MutableStateFlow(TrackSortOrder.DEFAULT)
  val sortOrder: StateFlow<TrackSortOrder> = _sortOrder.asStateFlow()

  val welcomeShown = prefs.welcomeShownFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, false)

  val userName = prefs.userNameFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, "")

  val language = prefs.languageFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.AR)

  val themeMode = prefs.themeModeFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, SonvaThemeMode.COLORFUL)

  val backgroundSettings = prefs.backgroundSettingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, BackgroundSettings())

  val notificationSettings = prefs.notificationSettingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationSettings())

  val favoriteIds = prefs.favoriteIdsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

  val playCounts = prefs.playCountsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val lastPlayedAt = prefs.lastPlayedAtFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val customPlaylistsMap = prefs.customPlaylistsMapFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val filteredSortedTracks: StateFlow<List<AudioTrack>> = combine(
    _audioTracks,
    _audioQuery,
    _sortOrder,
    prefs.allTracksCustomOrderFlow,
  ) { tracks, query, sort, savedOrder ->
    filterAndSortTracks(tracks, query, sort, savedOrder)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val filteredVideos: StateFlow<List<VideoItem>> = combine(_videos, _videoQuery) { list, q ->
    val clean = q.trim().lowercase()
    if (clean.isEmpty()) list
    else list.filter {
      it.displayTitle.lowercase().contains(clean) || it.bucketName.lowercase().contains(clean)
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val artistsGrouped: StateFlow<List<Pair<String, List<AudioTrack>>>> = combine(_audioTracks) { arr ->
    val list = arr[0]
    list.groupBy { it.displayArtist }
      .toList()
      .sortedByDescending { it.second.size }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val customPlaylists: StateFlow<List<PlaylistSummary>> = combine(
    _audioTracks,
    customPlaylistsMap,
  ) { tracks, map ->
    val byId = tracks.associateBy { it.id }
    map.entries.map { (name, ids) ->
      PlaylistSummary(
        name = name,
        tracks = ids.mapNotNull { byId[it] },
        isSmart = false,
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      prefs.ensureMigrated()
      MediaEngineHolder.ensureServiceStarted(ctx)
      val cachedAudio = MediaStoreRepository.loadCachedAudio(ctx)
      val cachedVideos = MediaStoreRepository.loadCachedVideos(ctx)
      if (cachedAudio.isNotEmpty()) _audioTracks.value = cachedAudio
      if (cachedVideos.isNotEmpty()) _videos.value = cachedVideos
      refreshMediaPermissionStatus()
      if (_hasMediaPermissions.value) {
        scanAllMedia()
      } else {
        _prepState.value = LibraryPreparationState(
          isPreparing = false,
          audioCount = cachedAudio.size,
          videoCount = cachedVideos.size,
        )
      }
    }

    viewModelScope.launch {
      MediaStoreRepository.observeMediaChanges(ctx)
        .debounce(700L)
        .collect {
          if (MediaStoreRepository.hasAudioPermission(ctx)) {
            scanAllMedia()
          }
        }
    }

    viewModelScope.launch {
      prefs.notificationSettingsFlow.collect { settings ->
        NewAudioMonitorScheduler.syncSchedule(ctx, settings.enabled)
      }
    }
  }

  fun refreshMediaPermissionStatus() {
    val granted = MediaStoreRepository.hasAudioPermission(ctx)
    _hasMediaPermissions.value = granted
  }

  fun scanAllMedia() {
    viewModelScope.launch {
      _hasMediaPermissions.value = MediaStoreRepository.hasAudioPermission(ctx)
      if (!_hasMediaPermissions.value) {
        _prepState.value = _prepState.value.copy(isPreparing = false)
        return@launch
      }
      _prepState.value = _prepState.value.copy(isPreparing = true)
      val scannedAudio = MediaStoreRepository.scanAudio(ctx)
      val scannedVideos = if (MediaStoreRepository.hasVideoPermission(ctx)) {
        MediaStoreRepository.scanVideos(ctx)
      } else emptyList()

      _audioTracks.value = scannedAudio
      _videos.value = scannedVideos
      _prepState.value = LibraryPreparationState(
        isPreparing = false,
        audioCount = scannedAudio.size,
        videoCount = scannedVideos.size,
      )
      NewAudioNotificationHelper.syncAndNotifyIfNeeded(ctx, scannedAudio)
    }
  }

  fun setAudioQuery(query: String) {
    _audioQuery.value = query
  }

  fun setVideoQuery(query: String) {
    _videoQuery.value = query
  }

  fun setSortOrder(order: TrackSortOrder) {
    _sortOrder.value = order
  }

  fun moveTrackInDefaultOrder(fromIndex: Int, toIndex: Int) {
    val current = filteredSortedTracks.value.toMutableList()
    if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
    val item = current.removeAt(fromIndex)
    current.add(toIndex, item)
    viewModelScope.launch {
      prefs.saveAllTracksOrder(current.map { it.id })
    }
  }

  fun findTrackById(trackId: String): AudioTrack? {
    return _audioTracks.value.firstOrNull { it.id == trackId }
      ?: MediaEngineHolder.playbackState.value.queue.firstOrNull { it.id == trackId }
  }

  fun findVideoById(videoId: String): VideoItem? = _videos.value.firstOrNull { it.id == videoId }

  fun favoriteTracks(): List<AudioTrack> {
    val favs = favoriteIds.value
    return _audioTracks.value.filter { favs.contains(it.id) }
  }

  fun mostPlayedTracks(): List<AudioTrack> {
    val counts = playCounts.value
    return _audioTracks.value
      .filter { (counts[it.id] ?: 0) > 0 }
      .sortedByDescending { counts[it.id] ?: 0 }
  }

  fun recentlyPlayedTracks(): List<AudioTrack> {
    val recent = lastPlayedAt.value
    return _audioTracks.value
      .filter { (recent[it.id] ?: 0L) > 0L }
      .sortedByDescending { recent[it.id] ?: 0L }
  }

  fun createPlaylist(name: String) {
    viewModelScope.launch { prefs.createPlaylist(name) }
  }

  fun renamePlaylist(oldName: String, newName: String) {
    viewModelScope.launch { prefs.renamePlaylist(oldName, newName) }
  }

  fun deletePlaylist(name: String) {
    viewModelScope.launch { prefs.deletePlaylist(name) }
  }

  fun addTrackToPlaylist(playlistName: String, trackId: String) {
    viewModelScope.launch { prefs.addTracksToPlaylist(playlistName, listOf(trackId)) }
  }

  fun removeTrackFromPlaylist(playlistName: String, trackId: String) {
    val current = customPlaylistsMap.value[playlistName].orEmpty().filterNot { it == trackId }
    viewModelScope.launch { prefs.updatePlaylistTracks(playlistName, current) }
  }

  companion object {
    fun filterAndSortTracks(
      tracks: List<AudioTrack>,
      query: String,
      sort: TrackSortOrder,
      savedOrder: List<String>,
    ): List<AudioTrack> {
      val cleanQuery = query.trim().lowercase()
      val filtered = if (cleanQuery.isEmpty()) {
        tracks
      } else {
        tracks.filter {
          it.displayTitle.lowercase().contains(cleanQuery) ||
            it.displayArtist.lowercase().contains(cleanQuery) ||
            it.album.lowercase().contains(cleanQuery)
        }
      }
      return when (sort) {
        TrackSortOrder.TITLE -> filtered.sortedBy { it.displayTitle.lowercase() }
        TrackSortOrder.ARTIST -> filtered.sortedBy { it.displayArtist.lowercase() }
        TrackSortOrder.DEFAULT -> {
          if (savedOrder.isEmpty()) filtered
          else {
            val rank = savedOrder.withIndex().associate { it.value to it.index }
            filtered.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
          }
        }
      }
    }
  }
}
