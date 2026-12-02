package com.example.playback

import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.data.model.AudioTrack
import com.example.data.model.EqualizerState
import com.example.data.model.PlaybackSnapshot
import com.example.data.preferences.MediaPreferences
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Central audio engine coordinator holding the Media3 ExoPlayer, MediaSession, Equalizer,
 * BassBoost, Virtualizer, Visualizer FFT engine, and reactive playback state.
 */
object MediaEngineHolder {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile var appContext: Context? = null
    private set
  @Volatile var player: ExoPlayer? = null
    private set
  @Volatile var mediaSession: MediaSession? = null
    private set

  private var equalizer: Equalizer? = null
  private var bassBoost: BassBoost? = null
  private var virtualizer: Virtualizer? = null
  val visualizerEngine = AndroidVisualizerEngine()

  private var currentEqState = EqualizerState()
  private var queueItems: List<AudioTrack> = emptyList()
  private var favoriteIds: MutableSet<String> = mutableSetOf()
  private var repeatMode: Int = 0
  private var shuffleMode: Boolean = false
  private var lastRecordedPlayTrackId: String? = null

  private var onNotificationUpdate: (() -> Unit)? = null

  private val _playbackState = MutableStateFlow(PlaybackSnapshot())
  val playbackState: StateFlow<PlaybackSnapshot> = _playbackState.asStateFlow()

  fun ensureServiceStarted(context: Context) {
    val ctx = context.applicationContext
    appContext = ctx
    if (player != null) return
    val intent = Intent(ctx, PlaybackService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      ctx.startForegroundService(intent)
    } else {
      ctx.startService(intent)
    }
  }

  fun attach(
    context: Context,
    exoPlayer: ExoPlayer,
    session: MediaSession,
    notificationUpdater: () -> Unit,
  ) {
    val ctx = context.applicationContext
    appContext = ctx
    player = exoPlayer
    mediaSession = session
    onNotificationUpdate = notificationUpdater

    favoriteIds = MediaPreferences.loadFavorites(ctx)
    repeatMode = MediaPreferences.loadRepeatMode(ctx)
    shuffleMode = MediaPreferences.loadShuffleMode(ctx)
    applyModesToPlayer(exoPlayer)

    scope.launch {
      val repo = UserPreferencesRepository.getInstance(ctx)
      repo.ensureMigrated()
      val eq = repo.equalizerStateFlow.first()
      val dsFavs = repo.favoriteIdsFlow.first()
      if (dsFavs.isNotEmpty()) {
        favoriteIds = dsFavs.toMutableSet()
        MediaPreferences.saveFavorites(ctx, favoriteIds)
      } else if (favoriteIds.isNotEmpty()) {
        repo.syncFavorites(favoriteIds)
      }
      mainHandler.post {
        currentEqState = eq
        attachAudioEffects(exoPlayer.audioSessionId)
        emitPlaybackState()
      }
    }

    exoPlayer.addListener(object : Player.Listener {
      override fun onAudioSessionIdChanged(audioSessionId: Int) {
        attachAudioEffects(audioSessionId)
      }

      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
          VideoPlaybackEngine.pauseIfPlaying()
          val current = currentTrackOrNull()
          if (current != null && current.id != lastRecordedPlayTrackId) {
            lastRecordedPlayTrackId = current.id
            scope.launch {
              UserPreferencesRepository.getInstance(ctx).recordTrackPlayed(current.id)
            }
          }
        } else {
          persistPlaybackProgress()
        }
        emitPlaybackState()
        onNotificationUpdate?.invoke()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        persistPlaybackProgress()
        val current = currentTrackOrNull()
        if (current != null && exoPlayer.isPlaying && current.id != lastRecordedPlayTrackId) {
          lastRecordedPlayTrackId = current.id
          scope.launch {
            UserPreferencesRepository.getInstance(ctx).recordTrackPlayed(current.id)
          }
        }
        emitPlaybackState()
        onNotificationUpdate?.invoke()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        emitPlaybackState()
        onNotificationUpdate?.invoke()
      }
    })

    restoreLastSession(ctx)
    emitPlaybackState()
  }

  fun releaseAudioEffects() {
    visualizerEngine.release()
    runCatching { equalizer?.release() }
    runCatching { bassBoost?.release() }
    runCatching { virtualizer?.release() }
    equalizer = null
    bassBoost = null
    virtualizer = null
  }

  fun setVisualizerActive(active: Boolean) {
    visualizerEngine.setActive(active)
    if (active) {
      val sid = player?.audioSessionId ?: 0
      if (sid != 0) visualizerEngine.attach(sid)
    }
  }

  fun applyEqualizerState(state: EqualizerState, persist: Boolean = true) {
    currentEqState = state
    player?.volume = if (state.enabled) state.masterVolume.coerceIn(0f, 1f) else 1f
    equalizer?.let { applyEqualizerBands(it, state) }
    applyBassBoost(state)
    applyVirtualizer(state)

    if (persist) {
      appContext?.let { ctx ->
        scope.launch {
          UserPreferencesRepository.getInstance(ctx).saveEqualizerState(state)
        }
      }
    }
  }

  private fun attachAudioEffects(audioSessionId: Int) {
    if (audioSessionId == 0) return
    runCatching { equalizer?.release() }
    runCatching { bassBoost?.release() }
    runCatching { virtualizer?.release() }

    runCatching {
      equalizer = Equalizer(0, audioSessionId).apply {
        enabled = currentEqState.enabled
        applyEqualizerBands(this, currentEqState)
      }
    }

    runCatching {
      bassBoost = BassBoost(0, audioSessionId).apply {
        enabled = currentEqState.enabled
      }
      applyBassBoost(currentEqState)
    }

    runCatching {
      virtualizer = Virtualizer(0, audioSessionId).apply {
        enabled = currentEqState.enabled && currentEqState.virtualizerEnabled
      }
      applyVirtualizer(currentEqState)
    }

    player?.volume = if (currentEqState.enabled) currentEqState.masterVolume.coerceIn(0f, 1f) else 1f
    visualizerEngine.attach(audioSessionId)
  }

  private fun applyBassBoost(state: EqualizerState) {
    val boost = bassBoost ?: return
    runCatching {
      boost.enabled = state.enabled && state.bassDb > 0.1f
      val strength = ((state.bassDb.coerceIn(0f, 10f) / 10f) * 1000f)
        .roundToInt()
        .coerceIn(0, 1000)
        .toShort()
      if (boost.strengthSupported) boost.setStrength(strength)
    }
  }

  private fun applyVirtualizer(state: EqualizerState) {
    val virt = virtualizer ?: return
    runCatching {
      virt.enabled = state.enabled && state.virtualizerEnabled
      val strength = ((state.virtualBass.coerceIn(0f, 10f) / 10f) * 1000f)
        .roundToInt()
        .coerceIn(0, 1000)
        .toShort()
      if (virt.strengthSupported) virt.setStrength(strength)
    }
  }

  private fun applyEqualizerBands(eq: Equalizer, state: EqualizerState) {
    runCatching {
      eq.enabled = state.enabled
      val minMb = eq.bandLevelRange[0].toFloat()
      val maxMb = eq.bandLevelRange[1].toFloat()
      val nativeCount = eq.numberOfBands.toInt()
      if (nativeCount <= 0) return@runCatching

      val nativeCenterFreqs = IntArray(nativeCount) { idx -> eq.getCenterFreq(idx.toShort()) / 1000 }
      val mappedBands = mapUiBandsToNativeBands(
        uiBandsDb = state.bandsDb,
        bassDb = state.bassDb,
        trebleDb = state.trebleDb,
        nativeCenterFreqsHz = nativeCenterFreqs,
      )
      mappedBands.forEachIndexed { nativeIdx, db ->
        val levelMb = (db * 100f).coerceIn(minMb, maxMb).roundToInt().toShort()
        eq.setBandLevel(nativeIdx.toShort(), levelMb)
      }
    }
  }

  /**
   * Pure mapping function converting SONVA's 10 UI bands (32Hz–16kHz) + bass/treble tilt into
   * the device's N hardware Equalizer bands using nearest logarithmic center frequency aggregation.
   */
  fun mapUiBandsToNativeBands(
    uiBandsDb: List<Float>,
    bassDb: Float,
    trebleDb: Float,
    nativeCenterFreqsHz: IntArray,
  ): List<Float> = EqualizerState.mapUiBandsToNativeBands(
    uiBandsDb = uiBandsDb,
    bassDb = bassDb,
    trebleDb = trebleDb,
    nativeCenterFreqsHz = nativeCenterFreqsHz,
  )

  fun loadQueue(
    tracks: List<AudioTrack>,
    startIndex: Int,
    startPositionMs: Long = 0L,
    autoPlay: Boolean = true,
  ) {
    val p = player ?: return
    val ctx = appContext ?: return
    queueItems = tracks.toList()
    val safeIndex = if (tracks.isEmpty()) 0 else startIndex.coerceIn(0, tracks.lastIndex)

    val mediaItems = tracks.map { track ->
      val uri = buildTrackUri(track)
      MediaItem.Builder()
        .setMediaId(track.id)
        .setUri(uri)
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(track.displayTitle)
            .setArtist(track.displayArtist)
            .setAlbumTitle(track.album)
            .build()
        )
        .build()
    }

    p.setMediaItems(mediaItems, safeIndex, startPositionMs.coerceAtLeast(0L))
    p.prepare()
    p.playWhenReady = autoPlay

    MediaPreferences.saveQueue(ctx, queueItems)
    MediaPreferences.saveIndex(ctx, safeIndex)
    MediaPreferences.savePosition(ctx, startPositionMs.coerceAtLeast(0L))

    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun restoreLastSession(context: Context) {
    val p = player ?: return
    if (p.mediaItemCount > 0) return
    val savedQueue = MediaPreferences.loadQueue(context)
    if (savedQueue.isEmpty()) return
    val savedIndex = MediaPreferences.loadIndex(context).coerceIn(0, savedQueue.lastIndex)
    val savedPos = MediaPreferences.loadPosition(context).coerceAtLeast(0L)
    loadQueue(savedQueue, savedIndex, savedPos, autoPlay = false)
  }

  fun playNext(track: AudioTrack) {
    val p = player ?: return
    val ctx = appContext ?: return
    if (queueItems.isEmpty() || p.mediaItemCount == 0) {
      loadQueue(listOf(track), 0, 0L, autoPlay = true)
      return
    }
    val insertIndex = (p.currentMediaItemIndex + 1).coerceIn(0, queueItems.size)
    val updated = queueItems.toMutableList().also { it.add(insertIndex, track) }
    queueItems = updated

    val uri = buildTrackUri(track)
    val mediaItem = MediaItem.Builder()
      .setMediaId(track.id)
      .setUri(uri)
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(track.displayTitle)
          .setArtist(track.displayArtist)
          .setAlbumTitle(track.album)
          .build()
      )
      .build()
    p.addMediaItem(insertIndex, mediaItem)
    MediaPreferences.saveQueue(ctx, queueItems)
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun togglePlayPause() {
    val p = player ?: return
    if (p.isPlaying) {
      p.pause()
    } else {
      VideoPlaybackEngine.pauseIfPlaying()
      p.play()
    }
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun play() {
    val p = player ?: return
    VideoPlaybackEngine.pauseIfPlaying()
    p.play()
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun pause() {
    player?.pause()
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun next() {
    val p = player ?: return
    if (p.hasNextMediaItem()) p.seekToNextMediaItem()
    else if (p.mediaItemCount > 0) p.seekTo(0, 0L)
    p.play()
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun previous() {
    val p = player ?: return
    if (p.currentPosition > 3000L) {
      p.seekTo(0L)
    } else if (p.hasPreviousMediaItem()) {
      p.seekToPreviousMediaItem()
    } else if (p.mediaItemCount > 0) {
      p.seekTo(p.mediaItemCount - 1, 0L)
    }
    p.play()
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun seekTo(positionMs: Long) {
    val p = player ?: return
    p.seekTo(positionMs.coerceAtLeast(0L))
    persistPlaybackProgress()
    emitPlaybackState()
  }

  fun cycleRepeatMode(): Int {
    val next = (repeatMode + 1) % 3
    setRepeatMode(next)
    return next
  }

  fun setRepeatMode(mode: Int) {
    repeatMode = mode.coerceIn(0, 2)
    player?.let(::applyModesToPlayer)
    appContext?.let { MediaPreferences.saveRepeatMode(it, repeatMode) }
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  fun toggleShuffleMode(): Boolean {
    setShuffleMode(!shuffleMode)
    return shuffleMode
  }

  fun setShuffleMode(on: Boolean) {
    shuffleMode = on
    player?.let(::applyModesToPlayer)
    appContext?.let { MediaPreferences.saveShuffleMode(it, shuffleMode) }
    emitPlaybackState()
    onNotificationUpdate?.invoke()
  }

  private fun applyModesToPlayer(p: ExoPlayer) {
    p.repeatMode = when (repeatMode) {
      1 -> Player.REPEAT_MODE_ONE
      2 -> Player.REPEAT_MODE_ALL
      else -> Player.REPEAT_MODE_OFF
    }
    p.shuffleModeEnabled = shuffleMode
  }

  fun toggleFavoriteForCurrent(): Boolean {
    val id = currentTrackOrNull()?.id ?: return false
    return toggleFavoriteById(id)
  }

  fun toggleFavoriteById(id: String): Boolean {
    if (id.isBlank()) return false
    val nowFav = if (favoriteIds.contains(id)) {
      favoriteIds.remove(id)
      false
    } else {
      favoriteIds.add(id)
      true
    }
    appContext?.let { ctx ->
      val snapshotFavs = favoriteIds.toSet()
      MediaPreferences.saveFavorites(ctx, snapshotFavs)
      scope.launch {
        UserPreferencesRepository.getInstance(ctx).syncFavorites(snapshotFavs)
      }
    }
    emitPlaybackState()
    onNotificationUpdate?.invoke()
    return nowFav
  }

  fun persistPlaybackProgress() {
    val ctx = appContext ?: return
    val p = player ?: return
    MediaPreferences.saveIndex(ctx, p.currentMediaItemIndex.coerceAtLeast(0))
    MediaPreferences.savePosition(ctx, p.currentPosition.coerceAtLeast(0L))
  }

  fun currentTrackOrNull(): AudioTrack? {
    val idx = player?.currentMediaItemIndex ?: -1
    return if (idx in queueItems.indices) queueItems[idx] else null
  }

  fun emitPlaybackState() {
    val p = player
    val idx = p?.currentMediaItemIndex ?: -1
    val current = if (idx in queueItems.indices) queueItems[idx] else null
    val duration = (p?.duration ?: 0L).let { if (it < 0L) (current?.durationMs ?: 0L) else it }
    _playbackState.value = PlaybackSnapshot(
      playing = p?.isPlaying ?: false,
      positionMs = (p?.currentPosition ?: 0L).coerceAtLeast(0L),
      durationMs = duration.coerceAtLeast(0L),
      bufferedPositionMs = (p?.bufferedPosition ?: 0L).coerceAtLeast(0L),
      currentIndex = idx,
      currentTrack = current,
      repeatMode = repeatMode,
      shuffleMode = shuffleMode,
      isFavorite = current != null && favoriteIds.contains(current.id),
      favoriteIds = favoriteIds.toSet(),
      queue = queueItems,
    )
  }

  private fun buildTrackUri(track: AudioTrack): Uri {
    val path = track.path
    return if (!path.isNullOrBlank() && File(path).exists()) {
      Uri.fromFile(File(path))
    } else {
      Uri.parse(track.uri)
    }
  }
}
