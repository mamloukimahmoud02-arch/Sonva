package com.example.playback

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.data.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class VideoPlaybackSnapshot(
  val currentVideo: VideoItem? = null,
  val playing: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val bufferedPositionMs: Long = 0L,
  val speed: Float = 1.0f,
  val repeatOne: Boolean = false,
  val isEnded: Boolean = false,
)

/**
 * Dedicated Media3 ExoPlayer holder for video playback, coordinated with VideoPlaybackService
 * so video sessions integrate properly with MediaSession and background audio pausing.
 */
object VideoPlaybackEngine {

  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile var player: ExoPlayer? = null
    private set
  @Volatile var mediaSession: MediaSession? = null
    private set

  private var currentVideoItem: VideoItem? = null
  private var currentSpeed = 1.0f
  private var repeatOne = false

  private val _state = MutableStateFlow(VideoPlaybackSnapshot())
  val state: StateFlow<VideoPlaybackSnapshot> = _state.asStateFlow()

  private val ticker = object : Runnable {
    override fun run() {
      emitState()
      if (player?.isPlaying == true) {
        mainHandler.postDelayed(this, 250L)
      }
    }
  }

  fun ensureServiceStarted(context: Context) {
    if (player != null) return
    val ctx = context.applicationContext
    val intent = Intent(ctx, VideoPlaybackService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      ctx.startForegroundService(intent)
    } else {
      ctx.startService(intent)
    }
  }

  fun attach(exoPlayer: ExoPlayer, session: MediaSession) {
    player = exoPlayer
    mediaSession = session
    exoPlayer.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    exoPlayer.setPlaybackSpeed(currentSpeed)

    exoPlayer.addListener(object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
          MediaEngineHolder.pause()
          mainHandler.removeCallbacks(ticker)
          mainHandler.post(ticker)
        }
        emitState()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        emitState()
      }
    })
    emitState()
  }

  fun openAndPlay(context: Context, video: VideoItem) {
    ensureServiceStarted(context)
    currentVideoItem = video
    MediaEngineHolder.pause()

    val assign = { p: ExoPlayer ->
      val uri = video.path?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
        Uri.fromFile(File(it))
      } ?: Uri.parse(video.uri)
      val mediaItem = MediaItem.Builder()
        .setMediaId(video.id)
        .setUri(uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(video.displayTitle).build())
        .build()
      p.setMediaItem(mediaItem)
      p.setPlaybackSpeed(currentSpeed)
      p.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
      p.prepare()
      p.playWhenReady = true
      emitState()
    }

    val existing = player
    if (existing != null) {
      assign(existing)
    } else {
      // Wait briefly for VideoPlaybackService.onCreate() to attach ExoPlayer
      mainHandler.postDelayed({
        player?.let(assign)
      }, 150L)
    }
  }

  fun togglePlayPause() {
    val p = player ?: return
    if (p.isPlaying) {
      p.pause()
    } else {
      if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
      MediaEngineHolder.pause()
      p.play()
    }
    emitState()
  }

  fun pauseIfPlaying() {
    if (player?.isPlaying == true) {
      player?.pause()
      emitState()
    }
  }

  fun seekTo(positionMs: Long) {
    player?.seekTo(positionMs.coerceAtLeast(0L))
    emitState()
  }

  fun seekBy(deltaMs: Long) {
    val p = player ?: return
    val dur = p.duration.coerceAtLeast(0L)
    val target = (p.currentPosition + deltaMs).coerceIn(0L, if (dur > 0L) dur else Long.MAX_VALUE)
    p.seekTo(target)
    emitState()
  }

  fun setSpeed(speed: Float) {
    currentSpeed = speed.coerceIn(0.5f, 2.0f)
    player?.setPlaybackSpeed(currentSpeed)
    emitState()
  }

  fun toggleRepeatOne() {
    repeatOne = !repeatOne
    player?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    emitState()
  }

  fun stopAndReleaseSession(context: Context) {
    mainHandler.removeCallbacks(ticker)
    player?.pause()
    currentVideoItem = null
    emitState()
    context.stopService(Intent(context, VideoPlaybackService::class.java))
  }

  fun detach() {
    mainHandler.removeCallbacks(ticker)
    player = null
    mediaSession = null
  }

  fun emitState() {
    val p = player
    val duration = (p?.duration ?: 0L).let { if (it < 0L) (currentVideoItem?.durationMs ?: 0L) else it }
    _state.value = VideoPlaybackSnapshot(
      currentVideo = currentVideoItem,
      playing = p?.isPlaying ?: false,
      positionMs = (p?.currentPosition ?: 0L).coerceAtLeast(0L),
      durationMs = duration.coerceAtLeast(0L),
      bufferedPositionMs = (p?.bufferedPosition ?: 0L).coerceAtLeast(0L),
      speed = currentSpeed,
      repeatOne = repeatOne,
      isEnded = p?.playbackState == Player.STATE_ENDED,
    )
  }
}
