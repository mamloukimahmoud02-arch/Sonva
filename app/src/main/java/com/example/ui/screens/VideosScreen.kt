package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.VideoItem
import com.example.ui.components.GlassCard
import com.example.ui.components.formatDurationMs
import com.example.ui.components.shareVideoItem
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import java.io.File

@Composable
fun VideosScreen(
  videos: List<VideoItem>,
  query: String,
  hasPermission: Boolean,
  onGrantPermission: () -> Unit,
  onQueryChange: (String) -> Unit,
  onVideoClick: (VideoItem) -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val context = LocalContext.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 12.dp),
  ) {
    OutlinedTextField(
      value = query,
      onValueChange = onQueryChange,
      singleLine = true,
      leadingIcon = {
        Icon(Icons.Rounded.Search, contentDescription = strings.searchVideosHint, tint = glass.textSecondary)
      },
      trailingIcon = {
        if (query.isNotEmpty()) {
          IconButton(onClick = { onQueryChange("") }) {
            Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = glass.textSecondary)
          }
        }
      },
      placeholder = { Text(strings.searchVideosHint, color = glass.textMuted) },
      shape = RoundedCornerShape(18.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (glass.isLight) Color.White.copy(alpha = 0.55f) else Color(0xFF1F2238).copy(alpha = 0.80f),
        unfocusedContainerColor = if (glass.isLight) Color.White.copy(alpha = 0.45f) else Color(0xFF1F2238).copy(alpha = 0.72f),
        focusedBorderColor = accent,
        unfocusedBorderColor = glass.cardBorder,
        focusedTextColor = glass.textPrimary,
        unfocusedTextColor = glass.textPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("video_search_input"),
    )

    Spacer(Modifier.height(10.dp))

    if (!hasPermission && videos.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(strings.permissionNeededTitle, style = MaterialTheme.typography.titleMedium, color = glass.textPrimary)
            Spacer(Modifier.height(6.dp))
            Text(strings.permissionNeededBody, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = onGrantPermission,
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier.height(48.dp).testTag("video_grant_permission_btn"),
            ) {
              Text(strings.grantPermission)
            }
          }
        }
      }
      return
    }

    if (videos.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(strings.noVideosFound, style = MaterialTheme.typography.bodyLarge, color = glass.textSecondary)
      }
      return
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(videos, key = { it.id }) { video ->
        VideoCard(
          video = video,
          onClick = { onVideoClick(video) },
          onShare = { shareVideoItem(context, video.uri, video.displayTitle, video.path) },
        )
      }
    }
  }
}

@Composable
fun VideoCard(
  video: VideoItem,
  onClick: () -> Unit,
  onShare: () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val thumbModel: Any? = video.thumbnailUri.takeIf { it.isNotBlank() }?.let { raw ->
    val uri = Uri.parse(raw)
    if (uri.scheme == "file") File(uri.path.orEmpty()) else uri
  }

  GlassCard(
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("video_card_${video.id}"),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(width = 118.dp, height = 74.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
      ) {
        if (thumbModel != null) {
          SubcomposeAsyncImage(
            model = thumbModel,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            Icons.Rounded.Videocam,
            contentDescription = stringResource(R.string.cd_video_thumbnail),
            tint = glass.textSecondary,
          )
        }

        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.65f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }

        Surface(
          shape = RoundedCornerShape(6.dp),
          color = Color.Black.copy(alpha = 0.72f),
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(5.dp),
        ) {
          Text(
            text = formatDurationMs(video.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = video.displayTitle,
          style = MaterialTheme.typography.titleSmall,
          color = glass.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (video.resolutionLabel.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = accent.copy(alpha = 0.22f),
            ) {
              Text(
                text = video.resolutionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (video.bucketName.isNotBlank()) {
            Text(
              text = video.bucketName,
              style = MaterialTheme.typography.bodySmall,
              color = glass.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      IconButton(
        onClick = onShare,
        modifier = Modifier
          .size(48.dp)
          .testTag("video_share_${video.id}"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, tint = glass.textSecondary)
      }
    }
  }
}
