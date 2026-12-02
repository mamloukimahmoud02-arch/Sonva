package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.lyrics.LyricsParser
import com.example.data.model.AudioTrack
import com.example.data.model.PlaybackSnapshot
import com.example.ui.components.GlassAppBar
import com.example.ui.components.GlassCard
import com.example.ui.components.formatDurationMs
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.viewmodel.LyricsUiState
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LyricsScreen(
  track: AudioTrack?,
  playbackState: PlaybackSnapshot,
  lyricsState: LyricsUiState,
  onFetchOnline: (AudioTrack) -> Unit,
  onSeekTo: (Long) -> Unit,
  onOpenEdit: (String) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val context = LocalContext.current

  var activeTab by remember { mutableIntStateOf(0) } // 0 = Lyrics, 1 = Track Info
  val listState = rememberLazyListState()

  val activeLineIdx = remember(lyricsState.lines, playbackState.positionMs, track?.id, playbackState.currentTrackId) {
    if (track != null && track.id == playbackState.currentTrackId) {
      LyricsParser.findActiveLineIndex(lyricsState.lines, playbackState.positionMs)
    } else -1
  }

  LaunchedEffect(activeLineIdx) {
    if (activeLineIdx >= 0 && activeTab == 0) {
      listState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
    }
  }

  val infinite = rememberInfiniteTransition(label = "lyric_wave")
  val wavePhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
    label = "wave",
  )

  Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070A12))) {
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
        modifier = Modifier.fillMaxSize().blur(28.dp),
      )
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
      GlassAppBar(
        title = track?.displayTitle ?: strings.lyrics,
        subtitle = track?.displayArtist,
        showBack = true,
        onBackClick = onBack,
        actions = {
          if (track != null) {
            IconButton(
              onClick = { onOpenEdit(track.id) },
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .testTag("lyrics_edit_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = strings.editLyrics, tint = Color.White)
            }
          }
        },
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = activeTab == 0,
          onClick = { activeTab = 0 },
          label = { Text(strings.lyrics) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.25f),
            selectedLabelColor = Color.White,
            containerColor = Color.White.copy(alpha = 0.10f),
            labelColor = Color.White.copy(alpha = 0.72f),
          ),
          modifier = Modifier.testTag("lyrics_tab_text"),
        )
        FilterChip(
          selected = activeTab == 1,
          onClick = { activeTab = 1 },
          label = { Text(strings.trackDetails) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.25f),
            selectedLabelColor = Color.White,
            containerColor = Color.White.copy(alpha = 0.10f),
            labelColor = Color.White.copy(alpha = 0.72f),
          ),
          modifier = Modifier.testTag("lyrics_tab_details"),
        )
      }

      if (track == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(strings.noTracksFound, color = Color.White)
        }
        return@Column
      }

      if (activeTab == 1) {
        Column(
          modifier = Modifier
            .weight(1f)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DetailInfoCard(strings.artistLabel, track.displayArtist)
          DetailInfoCard(strings.albumLabel, track.album.ifBlank { "-" })
          DetailInfoCard(strings.durationLabel, formatDurationMs(track.durationMs))
          DetailInfoCard(strings.sizeLabel, "${(track.sizeBytes / (1024.0 * 1024.0)).let { "%.2f".format(it) }} MB")
          DetailInfoCard(strings.folderLabel, track.path ?: track.uri)
        }
        return@Column
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (lyricsState.isLoading) {
          CircularProgressIndicator(
            color = accent,
            modifier = Modifier.align(Alignment.Center),
          )
        } else if (lyricsState.lines.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = strings.noLyricsFound,
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Button(
              onClick = { onFetchOnline(track) },
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier.height(48.dp).testTag("fetch_online_lyrics_btn"),
            ) {
              Icon(Icons.Rounded.CloudDownload, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(strings.searchOnlineLyrics, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = {
                  val q = Uri.encode("${track.displayTitle} ${track.displayArtist} lyrics")
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q"))
                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  )
                },
                modifier = Modifier.height(48.dp).testTag("lyrics_google_btn"),
              ) {
                Image(painterResource(R.drawable.ic_google), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.searchGoogle, color = Color.White)
              }
              OutlinedButton(
                onClick = {
                  val q = Uri.encode("${track.displayTitle} ${track.displayArtist}")
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://genius.com/search?q=$q"))
                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  )
                },
                modifier = Modifier.height(48.dp).testTag("lyrics_genius_btn"),
              ) {
                Image(painterResource(R.drawable.ic_genius), contentDescription = null, modifier = Modifier.size(18.dp).clip(CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(strings.searchGenius, color = Color.White)
              }
            }
          }
        } else {
          Row(modifier = Modifier.fillMaxSize()) {
            // Side synced pulse bar wave
            if (playbackState.playing) {
              Canvas(
                modifier = Modifier
                  .width(18.dp)
                  .fillMaxHeight()
                  .padding(vertical = 32.dp, horizontal = 4.dp),
              ) {
                val count = 18
                val step = size.height / count
                for (i in 0 until count) {
                  val amp = (0.3f + 0.7f * ((sin(((wavePhase + i * 28f) * PI / 180.0)).toFloat() + 1f) / 2f))
                  val len = size.width * amp
                  drawLine(
                    color = accent.copy(alpha = 0.65f),
                    start = Offset(0f, i * step),
                    end = Offset(len, i * step),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round,
                  )
                }
              }
            }

            LazyColumn(
              state = listState,
              modifier = Modifier.weight(1f).fillMaxHeight(),
              contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              itemsIndexed(lyricsState.lines) { idx, line ->
                val isActive = idx == activeLineIdx
                Text(
                  text = line.text,
                  style = if (isActive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                  fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                  color = if (isActive) accent else Color.White.copy(alpha = 0.76f),
                  textAlign = TextAlign.Center,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = line.isSynced) {
                      if (line.isSynced) onSeekTo(line.timeMs)
                    }
                    .padding(vertical = 4.dp, horizontal = 8.dp),
                )
              }
            }
          }
        }
      }

      if (lyricsState.lines.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onFetchOnline(track) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("lyrics_refresh_online_btn"),
          ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.searchOnlineLyrics, color = Color.White, maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              val allText = lyricsState.lines.joinToString("\n") { it.text }.take(1800)
              val targetLang = if (strings.isArabic) "ar" else "en"
              val url = "https://translate.google.com/?sl=auto&tl=$targetLang&text=${Uri.encode(allText)}"
              context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
            },
            modifier = Modifier.weight(1f).height(48.dp).testTag("lyrics_translate_btn"),
          ) {
            Icon(Icons.Rounded.Translate, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.translateLyrics, color = Color.White, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun DetailInfoCard(label: String, value: String) {
  GlassCard(fillColor = Color.White.copy(alpha = 0.10f), borderColor = Color.White.copy(alpha = 0.18f), modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
      Spacer(Modifier.height(4.dp))
      Text(value, style = MaterialTheme.typography.bodyLarge, color = Color.White)
    }
  }
}

@Composable
fun EditLyricsScreen(
  track: AudioTrack?,
  initialRawText: String,
  onSave: (AudioTrack, String) -> Unit,
  onClear: (AudioTrack) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  var text by remember(track?.id, initialRawText) { mutableStateOf(initialRawText) }

  Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
    GlassAppBar(
      title = strings.editLyrics,
      subtitle = track?.displayTitle,
      showBack = true,
      onBackClick = onBack,
      actions = {
        if (track != null) {
          IconButton(
            onClick = {
              onClear(track)
              onBack()
            },
            modifier = Modifier.size(48.dp).testTag("edit_lyrics_clear_btn"),
          ) {
            Icon(Icons.Rounded.Delete, contentDescription = strings.clearLyrics, tint = glass.textPrimary)
          }
        }
      },
    )

    if (track == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(strings.noTracksFound, color = glass.textPrimary)
      }
      return
    }

    Column(modifier = Modifier.weight(1f).padding(16.dp)) {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("[00:12.50] ... / Plain text") },
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = glass.cardFill,
          unfocusedContainerColor = glass.cardFill,
          focusedTextColor = glass.textPrimary,
          unfocusedTextColor = glass.textPrimary,
          focusedBorderColor = accent,
          unfocusedBorderColor = glass.cardBorder,
        ),
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("edit_lyrics_field"),
      )

      Spacer(Modifier.height(14.dp))

      Button(
        onClick = {
          onSave(track, text)
          onBack()
        },
        colors = ButtonDefaults.buttonColors(containerColor = accent),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("edit_lyrics_save_btn"),
      ) {
        Text(strings.save, fontWeight = FontWeight.Bold)
      }
    }
  }
}
