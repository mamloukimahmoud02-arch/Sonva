package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.lyrics.LyricsParser
import com.example.data.model.AudioTrack
import com.example.data.model.PlaybackSnapshot
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.GlassCard
import com.example.ui.components.formatDurationMs
import com.example.ui.components.shareAudioTrack
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.viewmodel.LyricsUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerScreen(
  playbackState: PlaybackSnapshot,
  lyricsState: LyricsUiState,
  customPlaylistNames: List<String>,
  onClose: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleFavorite: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onJumpToQueueIndex: (Int) -> Unit,
  onAddTrackToPlaylist: (String, String) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onOpenLyrics: (String) -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenCutter: (String) -> Unit,
) {
  val track = playbackState.currentTrack
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary
  val context = LocalContext.current

  var showQueueSheet by remember { mutableStateOf(false) }
  var showAddToPlaylist by remember { mutableStateOf(false) }

  if (track != null && showAddToPlaylist) {
    AddToPlaylistDialog(
      playlistNames = customPlaylistNames,
      onDismiss = { showAddToPlaylist = false },
      onSelectPlaylist = { pl -> onAddTrackToPlaylist(pl, track.id) },
      onCreateNewPlaylist = { name ->
        onCreatePlaylist(name)
        onAddTrackToPlaylist(name, track.id)
      },
    )
  }

  if (showQueueSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQueueSheet = false },
      containerColor = Color(0xFF0A0B10),
      contentColor = Color.White,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 26.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.queueSheetTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = "${playbackState.queue.size} ${strings.songCountLabel}",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.72f),
          )
        }

        LazyColumn(
          modifier = Modifier.height(400.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          itemsIndexed(playbackState.queue) { idx, qTrack ->
            val isCur = idx == playbackState.currentIndex
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isCur) accent.copy(alpha = 0.16f) else Color.Transparent)
                .clickable {
                  onJumpToQueueIndex(idx)
                  showQueueSheet = false
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("queue_item_$idx"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AlbumArtImage(artUri = qTrack.albumArtUri, size = 50.dp, cornerRadius = 12.dp)
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = qTrack.displayTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isCur) accent else Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = qTrack.displayArtist,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.65f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }

  val activeLyricPair = remember(lyricsState.lines, playbackState.positionMs) {
    val lines = lyricsState.lines
    if (lines.isEmpty()) {
      null to null
    } else {
      val idx = LyricsParser.findActiveLineIndex(lines, playbackState.positionMs)
      if (idx in lines.indices) {
        lines[idx].text to lines.getOrNull(idx + 1)?.text
      } else {
        lines.firstOrNull()?.text to lines.getOrNull(1)?.text
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF141312))
      .pointerInput(Unit) {
        detectVerticalDragGestures { _, dragAmount ->
          if (dragAmount < -28f) showQueueSheet = true
        }
      },
  ) {
    val artModel: Any? = remember(track?.albumArtUri) {
      val clean = track?.albumArtUri?.trim().orEmpty()
      when {
        clean.isEmpty() -> null
        clean.startsWith("/") -> File(clean)
        else -> Uri.parse(clean)
      }
    }
    if (artModel != null) {
      SubcomposeAsyncImage(
        model = artModel,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .blur(42.dp),
      )
    } else {
      Image(
        painter = painterResource(R.drawable.sonva_background),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .blur(32.dp),
      )
    }

    // Deep charcoal moody gradient matching original MusicPlayer screenshot
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0xFF1E1D1B).copy(alpha = 0.72f),
              Color(0xFF181716).copy(alpha = 0.84f),
              Color(0xFF0E0D0C).copy(alpha = 0.94f),
            )
          )
        )
    )

    if (track == null) {
      Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(strings.noTracksFound, color = Color.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
        }
      }
      return@Box
    }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
      val isWideLandscape = maxWidth >= 640.dp || maxWidth > maxHeight

      if (!isWideLandscape) {
        // PORTRAIT FULL PLAYER (matching Screenshots 10 & 11)
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          PlayerTopBar(
            isFavorite = playbackState.isFavorite,
            accent = accent,
            onClose = onClose,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = { showAddToPlaylist = true },
          )

          Spacer(Modifier.weight(0.35f))

          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 18.dp,
            modifier = Modifier.size(290.dp),
          ) {
            AlbumArtImage(
              artUri = track.albumArtUri,
              size = 290.dp,
              cornerRadius = 24.dp,
            )
          }

          Spacer(Modifier.height(22.dp))

          Text(
            text = track.displayTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
              .fillMaxWidth()
              .basicMarquee(),
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = track.displayArtist,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Spacer(Modifier.height(14.dp))

          PlayerInlineSeekRow(
            positionMs = playbackState.positionMs,
            durationMs = playbackState.durationMs,
            accent = accent,
            onSeekTo = onSeekTo,
          )

          Spacer(Modifier.height(14.dp))

          // 2-line centered synced lyrics preview directly beneath the slider
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onOpenLyrics(track.id) }
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .testTag("player_lyric_preview_pill"),
          ) {
            val firstLine = activeLyricPair.first
            val secondLine = activeLyricPair.second
            if (!firstLine.isNullOrBlank()) {
              Text(
                text = firstLine,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!secondLine.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                  text = secondLine,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.54f),
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            } else {
              Text(
                text = strings.lyrics,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.45f),
                textAlign = TextAlign.Center,
              )
            }
          }

          Spacer(Modifier.weight(0.55f))

          PlayerTransportControls(
            playing = playbackState.playing,
            shuffleMode = playbackState.shuffleMode,
            repeatMode = playbackState.repeatMode,
            accent = accent,
            onToggleShuffle = onToggleShuffle,
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onCycleRepeat = onCycleRepeat,
          )

          Spacer(Modifier.height(16.dp))

          // Clean 3-icon Bottom Dock (Queue | Equalizer | Audio Cutter)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DockIcon(
              icon = Icons.AutoMirrored.Rounded.QueueMusic,
              cd = stringResource(R.string.cd_queue),
              tag = "player_queue_button",
              tint = Color.White.copy(alpha = 0.72f),
              onClick = { showQueueSheet = true },
            )
            DockIcon(
              icon = Icons.Rounded.GraphicEq,
              cd = stringResource(R.string.cd_equalizer),
              tag = "player_eq_button",
              tint = Color.White.copy(alpha = 0.88f),
              onClick = onOpenEqualizer,
            )
            DockIcon(
              icon = Icons.Rounded.ContentCut,
              cd = stringResource(R.string.cd_cutter),
              tag = "player_cutter_button",
              tint = Color.White.copy(alpha = 0.72f),
              onClick = { onOpenCutter(track.id) },
            )
          }
        }
      } else {
        // LANDSCAPE / TABLET TWO-PANE PLAYER WITH SIGNATURE CURVED QUEUE + FULL FEATURES
        Column(modifier = Modifier.fillMaxSize()) {
          PlayerTopBar(
            isFavorite = playbackState.isFavorite,
            accent = accent,
            onClose = onClose,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = { showAddToPlaylist = true },
          )

          Row(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight(),
              verticalArrangement = Arrangement.SpaceEvenly,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                AlbumArtImage(
                  artUri = track.albumArtUri,
                  size = 112.dp,
                  cornerRadius = 22.dp,
                  modifier = Modifier.border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = track.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                  )
                  Text(
                    text = track.displayArtist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (!activeLyricPair.first.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = activeLyricPair.first.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      color = accent,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.clickable { onOpenLyrics(track.id) },
                    )
                  }
                }
              }

              PlayerInlineSeekRow(
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                accent = accent,
                onSeekTo = onSeekTo,
              )

              PlayerTransportControls(
                playing = playbackState.playing,
                shuffleMode = playbackState.shuffleMode,
                repeatMode = playbackState.repeatMode,
                accent = accent,
                onToggleShuffle = onToggleShuffle,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onCycleRepeat = onCycleRepeat,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                DockIcon(Icons.Rounded.GraphicEq, stringResource(R.string.cd_equalizer), "player_eq_button", accent, onOpenEqualizer)
                DockIcon(Icons.Rounded.ContentCut, stringResource(R.string.cd_cutter), "player_cutter_button", Color.White, { onOpenCutter(track.id) })
                DockIcon(Icons.Rounded.Lyrics, stringResource(R.string.cd_lyrics), "player_lyrics_dock_button", Color.White, { onOpenLyrics(track.id) })
                DockIcon(Icons.Rounded.Share, strings.shareTrack, "player_share_dock_button", Color.White, { shareAudioTrack(context, track) })
              }
            }

            // Right Pane: Signature Curved Orbital Queue Arc
            Box(
              modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                  color = accent.copy(alpha = 0.25f),
                  startAngle = 110f,
                  sweepAngle = 140f,
                  useCenter = false,
                  topLeft = Offset(0f, 12f),
                  size = size.copy(height = size.height - 24f),
                  style = Stroke(width = 4f, cap = StrokeCap.Round),
                )
              }

              Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp)) {
                Text(
                  text = strings.queueSheetTitle,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  modifier = Modifier.padding(bottom = 8.dp),
                )
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(bottom = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  itemsIndexed(playbackState.queue) { idx, qTrack ->
                    val isCur = idx == playbackState.currentIndex
                    val curveIndent = when (kotlin.math.abs(idx - playbackState.currentIndex)) {
                      0 -> 0.dp
                      1 -> 10.dp
                      else -> 18.dp
                    }
                    GlassCard(
                      fillColor = if (isCur) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
                      borderColor = if (isCur) accent else Color.White.copy(alpha = 0.16f),
                      onClick = { onJumpToQueueIndex(idx) },
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = curveIndent),
                    ) {
                      Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        AlbumArtImage(artUri = qTrack.albumArtUri, size = 40.dp, cornerRadius = 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = qTrack.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCur) accent else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = qTrack.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerTopBar(
  isFavorite: Boolean,
  accent: Color,
  onClose: () -> Unit,
  onToggleFavorite: () -> Unit,
  onAddToPlaylist: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    IconButton(
      onClick = onClose,
      modifier = Modifier
        .size(48.dp)
        .testTag("player_close_button"),
    ) {
      Icon(
        Icons.Rounded.KeyboardArrowDown,
        contentDescription = stringResource(R.string.cd_back),
        tint = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.size(30.dp),
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier
          .size(48.dp)
          .testTag("player_favorite_button"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = stringResource(R.string.cd_favorite),
          tint = if (isFavorite) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.78f),
          modifier = Modifier.size(26.dp),
        )
      }
      IconButton(
        onClick = onAddToPlaylist,
        modifier = Modifier
          .size(48.dp)
          .testTag("player_playlist_add_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
          contentDescription = stringResource(R.string.cd_add_to_playlist),
          tint = Color.White.copy(alpha = 0.78f),
          modifier = Modifier.size(26.dp),
        )
      }
    }
  }
}

@Composable
private fun PlayerInlineSeekRow(
  positionMs: Long,
  durationMs: Long,
  accent: Color,
  onSeekTo: (Long) -> Unit,
) {
  val dur = durationMs.coerceAtLeast(1L)
  val pos = positionMs.coerceIn(0L, dur)
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = formatDurationMs(pos),
      style = MaterialTheme.typography.labelMedium,
      color = Color.White.copy(alpha = 0.78f),
    )
    Slider(
      value = pos.toFloat() / dur.toFloat(),
      onValueChange = { frac -> onSeekTo((frac * dur).toLong()) },
      colors = SliderDefaults.colors(
        thumbColor = accent,
        activeTrackColor = accent,
        inactiveTrackColor = Color.White.copy(alpha = 0.22f),
      ),
      modifier = Modifier
        .weight(1f)
        .padding(horizontal = 8.dp)
        .testTag("player_seek_slider"),
    )
    Text(
      text = formatDurationMs(dur),
      style = MaterialTheme.typography.labelMedium,
      color = Color.White.copy(alpha = 0.78f),
    )
  }
}

@Composable
private fun PlayerTransportControls(
  playing: Boolean,
  shuffleMode: Boolean,
  repeatMode: Int,
  accent: Color,
  onToggleShuffle: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onCycleRepeat: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onToggleShuffle,
      modifier = Modifier.size(48.dp).testTag("player_shuffle_button"),
    ) {
      Icon(
        Icons.Rounded.Shuffle,
        contentDescription = stringResource(R.string.cd_shuffle),
        tint = if (shuffleMode) accent else Color.White.copy(alpha = 0.7f),
      )
    }
    IconButton(
      onClick = onPrevious,
      modifier = Modifier.size(54.dp).testTag("player_prev_button"),
    ) {
      Icon(
        Icons.Rounded.SkipPrevious,
        contentDescription = stringResource(R.string.cd_previous),
        tint = Color.White,
        modifier = Modifier.size(34.dp),
      )
    }
    Box(
      modifier = Modifier
        .size(68.dp)
        .clip(CircleShape)
        .background(accent)
        .clickable(onClick = onPlayPause)
        .testTag("player_play_pause_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = stringResource(R.string.cd_play_pause),
        tint = Color(0xFF0A0D14),
        modifier = Modifier.size(34.dp),
      )
    }
    IconButton(
      onClick = onNext,
      modifier = Modifier.size(54.dp).testTag("player_next_button"),
    ) {
      Icon(
        Icons.Rounded.SkipNext,
        contentDescription = stringResource(R.string.cd_next),
        tint = Color.White,
        modifier = Modifier.size(34.dp),
      )
    }
    IconButton(
      onClick = onCycleRepeat,
      modifier = Modifier.size(48.dp).testTag("player_repeat_button"),
    ) {
      Icon(
        imageVector = if (repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
        contentDescription = stringResource(R.string.cd_repeat),
        tint = if (repeatMode > 0) accent else Color.White.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun DockIcon(
  icon: ImageVector,
  cd: String,
  tag: String,
  tint: Color,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier.size(52.dp).testTag(tag),
  ) {
    Icon(icon, contentDescription = cd, tint = tint, modifier = Modifier.size(26.dp))
  }
}
