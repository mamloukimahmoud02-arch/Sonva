package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R

class VideoPlaybackService : MediaSessionService() {

  companion object {
    const val CHANNEL_ID = "sonva_video_playback_v1"
    const val NOTIFICATION_ID = 1002
  }

  private lateinit var player: ExoPlayer
  private var mediaSession: MediaSession? = null

  override fun onCreate() {
    super.onCreate()
    createChannel()

    val audioAttrs = AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
      .build()

    player = ExoPlayer.Builder(this)
      .setAudioAttributes(audioAttrs, true)
      .setHandleAudioBecomingNoisy(true)
      .build()

    val openIntent = PendingIntent.getActivity(
      this,
      20,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    mediaSession = MediaSession.Builder(this, player)
      .setSessionActivity(openIntent)
      .build()
      .also { session ->
        VideoPlaybackEngine.attach(player, session)
      }

    val notif = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(getString(R.string.app_name))
      .setContentText("Video Playback")
      .setContentIntent(openIntent)
      .setOngoing(false)
      .build()
    startForeground(NOTIFICATION_ID, notif)
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

  override fun onDestroy() {
    VideoPlaybackEngine.detach()
    mediaSession?.release()
    mediaSession = null
    player.release()
    super.onDestroy()
  }

  private fun createChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val ch = NotificationChannel(
        CHANNEL_ID,
        "Sonva Video Playback",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        setShowBadge(false)
      }
      val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      mgr.createNotificationChannel(ch)
    }
  }
}
