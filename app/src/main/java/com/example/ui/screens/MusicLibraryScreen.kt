package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioTrack
import com.example.data.model.PlaylistSummary
import com.example.data.model.TrackSortOrder
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.GlassCard
import com.example.ui.components.PlaylistNameDialog
import com.example.ui.components.SongActionsBottomSheet
import com.example.ui.components.formatDurationMs
import com.example.ui.components.shareAudioTrack
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass

@Composable
fun MusicLibraryScreen(
  tracks: List<AudioTrack>,
  allTracksCount: Int,
  artists: List<Pair<String, List<AudioTrack>>>,
  customPlaylists: List<PlaylistSummary>,
  favoriteIds: Set<String>,
  favoriteTracks: List<AudioTrack>,
  mostPlayedTracks: List<AudioTrack>,
  recentlyPlayedTracks: List<AudioTrack>,
  currentPlayingTrackId: String?,
  isPlaying: Boolean,
  query: String,
  sortOrder: TrackSortOrder,
  hasMediaPermission: Boolean,
  onGrantPermission: () -> Unit,
  onQueryChange: (String) -> Unit,
  onSortOrderChange: (TrackSortOrder) -> Unit,
  onMoveTrack: (Int, Int) -> Unit,
  onPlayTrack: (List<AudioTrack>, Int) -> Unit,
  onShuffleAll: (List<AudioTrack>) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onRenamePlaylist: (String, String) -> Unit,
  onDeletePlaylist: (String) -> Unit,
  onAddTrackToPlaylist: (String, String) -> Unit,
  onOpenArtist: (String) -> Unit,
  onOpenPlaylist: (String, Boolean) -> Unit,
  onOpenLyrics: (String) -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenCutter: (String) -> Unit,
  selectedSubTab: Int? = null,
  onPlayNext: (AudioTrack) -> Unit = {},
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val context = LocalContext.current

  var internalSubTab by rememberSaveable { mutableIntStateOf(0) }
  val activeSubTab = selectedSubTab ?: internalSubTab

  var reorderMode by remember { mutableStateOf(false) }
  var showSortMenu by remember { mutableStateOf(false) }

  var actionTrack by remember { mutableStateOf<AudioTrack?>(null) }
  var actionTrackIndex by remember { mutableIntStateOf(0) }
  var addPlaylistTrack by remember { mutableStateOf<AudioTrack?>(null) }
  var showCreatePlaylist by remember { mutableStateOf(false) }
  var renamingPlaylist by remember { mutableStateOf<String?>(null) }

  actionTrack?.let { selected ->
    SongActionsBottomSheet(
      track = selected,
      isFavorite = favoriteIds.contains(selected.id),
      onDismiss = { actionTrack = null },
      onPlayNow = {
        val idx = tracks.indexOfFirst { it.id == selected.id }.takeIf { it >= 0 } ?: actionTrackIndex
        if (tracks.isNotEmpty()) onPlayTrack(tracks, idx) else onPlayTrack(listOf(selected), 0)
      },
      onPlayNext = { onPlayNext(selected) },
      onToggleFavorite = { onToggleFavorite(selected.id) },
      onAddToPlaylist = { addPlaylistTrack = selected },
      onOpenLyrics = { onOpenLyrics(selected.id) },
      onOpenEqualizer = onOpenEqualizer,
      onOpenCutter = { onOpenCutter(selected.id) },
      onShare = { shareAudioTrack(context, selected) },
    )
  }

  addPlaylistTrack?.let { selected ->
    AddToPlaylistDialog(
      playlistNames = customPlaylists.map { it.name },
      playlistCounts = customPlaylists.associate { it.name to it.tracks.size },
      onDismiss = { addPlaylistTrack = null },
      onSelectPlaylist = { plName -> onAddTrackToPlaylist(plName, selected.id) },
      onCreateNewPlaylist = { newName ->
        onCreatePlaylist(newName)
        onAddTrackToPlaylist(newName, selected.id)
      },
    )
  }

  if (showCreatePlaylist) {
    PlaylistNameDialog(
      title = strings.createPlaylist,
      initialValue = "",
      onDismiss = { showCreatePlaylist = false },
      onConfirm = { name ->
        showCreatePlaylist = false
        onCreatePlaylist(name)
      },
    )
  }

  renamingPlaylist?.let { oldName ->
    PlaylistNameDialog(
      title = strings.renamePlaylist,
      initialValue = oldName,
      onDismiss = { renamingPlaylist = null },
      onConfirm = { newName ->
        renamingPlaylist = null
        onRenamePlaylist(oldName, newName)
      },
    )
  }

  val actionPillFill = if (glass.isLight) Color.White.copy(alpha = 0.60f) else Color(0xFF1F2238).copy(alpha = 0.86f)

  Column(modifier = Modifier.fillMaxSize()) {
    // Only render internal 3-tab capsule bar when standalone (not hosted inside HomeScreen's 4-tab bar)
    if (selectedSubTab == null) {
      Surface(
        shape = RoundedCornerShape(50),
        color = glass.cardFill,
        border = BorderStroke(1.dp, glass.cardBorder),
        tonalElevation = 0.dp,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 6.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(
            Triple(0, strings.allTracks, "tab_all_tracks"),
            Triple(1, strings.artists, "tab_artists"),
            Triple(2, strings.playlists, "tab_playlists"),
          ).forEach { (idx, label, tag) ->
            val selected = activeSubTab == idx
            Box(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) accent else Color.Transparent)
                .clickable { internalSubTab = idx; reorderMode = false }
                .padding(horizontal = 6.dp, vertical = 8.dp)
                .testTag(tag),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else glass.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }
    }

    if (!hasMediaPermission && allTracksCount == 0) {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = strings.permissionNeededTitle,
              style = MaterialTheme.typography.titleMedium,
              color = glass.textPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = strings.permissionNeededBody,
              style = MaterialTheme.typography.bodySmall,
              color = glass.textSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = onGrantPermission,
              colors = ButtonDefaults.buttonColors(containerColor = accent),
              modifier = Modifier.height(48.dp).testTag("library_grant_permission_btn"),
            ) {
              Text(strings.grantPermission)
            }
          }
        }
      }
      return
    }

    when (activeSubTab) {
      0 -> {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
          OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            leadingIcon = {
              Icon(Icons.Rounded.Search, contentDescription = strings.searchHint, tint = glass.textSecondary)
            },
            trailingIcon = {
              if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = glass.textSecondary)
                }
              }
            },
            placeholder = { Text(strings.searchHint, color = glass.textMuted) },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = actionPillFill,
              unfocusedContainerColor = actionPillFill,
              focusedBorderColor = accent,
              unfocusedBorderColor = glass.cardBorder,
              focusedTextColor = glass.textPrimary,
              unfocusedTextColor = glass.textPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("audio_search_input"),
          )

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GlassCard(
              shape = RoundedCornerShape(14.dp),
              fillColor = actionPillFill,
              borderColor = glass.cardBorder,
              onClick = { if (tracks.isNotEmpty()) onPlayTrack(tracks, 0) },
              modifier = Modifier.weight(1f).testTag("play_all_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.playAll,
                  style = MaterialTheme.typography.labelLarge,
                  color = accent,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }

            GlassCard(
              shape = RoundedCornerShape(14.dp),
              fillColor = actionPillFill,
              borderColor = glass.cardBorder,
              onClick = { if (tracks.isNotEmpty()) onShuffleAll(tracks) },
              modifier = Modifier.weight(1f).testTag("shuffle_all_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.shuffleAll,
                  style = MaterialTheme.typography.labelLarge,
                  color = accent,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }

            Box {
              IconButton(
                onClick = { showSortMenu = true },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("sort_menu_button"),
              ) {
                Icon(Icons.Rounded.Sort, contentDescription = strings.sortTitle, tint = glass.textPrimary)
              }
              DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false },
              ) {
                DropdownMenuItem(
                  text = { Text(strings.sortDefault) },
                  onClick = { onSortOrderChange(TrackSortOrder.DEFAULT); showSortMenu = false },
                )
                DropdownMenuItem(
                  text = { Text(strings.sortTitle) },
                  onClick = { onSortOrderChange(TrackSortOrder.TITLE); reorderMode = false; showSortMenu = false },
                )
                DropdownMenuItem(
                  text = { Text(strings.sortArtist) },
                  onClick = { onSortOrderChange(TrackSortOrder.ARTIST); reorderMode = false; showSortMenu = false },
                )
              }
            }
          }
        }

        if (tracks.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.noTracksFound, style = MaterialTheme.typography.bodyLarge, color = glass.textSecondary)
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
              TrackRowCard(
                track = track,
                isCurrent = track.id == currentPlayingTrackId,
                isPlaying = isPlaying,
                reorderMode = reorderMode && sortOrder == TrackSortOrder.DEFAULT && query.isBlank(),
                canReorder = sortOrder == TrackSortOrder.DEFAULT && query.isBlank(),
                canMoveUp = index > 0,
                canMoveDown = index < tracks.lastIndex,
                onClick = { onPlayTrack(tracks, index) },
                onMoreClick = {
                  actionTrackIndex = index
                  actionTrack = track
                },
                onToggleReorder = { reorderMode = !reorderMode },
                onMoveUp = { onMoveTrack(index, index - 1) },
                onMoveDown = { onMoveTrack(index, index + 1) },
              )
            }
          }
        }
      }

      1 -> {
        // Artists tab matching original screenshot
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(artists, key = { it.first }) { (artistName, artistTracks) ->
            GlassCard(
              shape = RoundedCornerShape(22.dp),
              onClick = { onOpenArtist(artistName) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("artist_card_$artistName"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val sampleArt = artistTracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri
                if (sampleArt != null) {
                  AlbumArtImage(artUri = sampleArt, size = 82.dp, cornerRadius = 16.dp)
                } else {
                  Box(
                    modifier = Modifier
                      .size(82.dp)
                      .clip(RoundedCornerShape(16.dp))
                      .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Person, contentDescription = artistName, tint = accent, modifier = Modifier.size(34.dp))
                  }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = artistName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = strings.artistRoleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = "${artistTracks.size} ${strings.songCountLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted,
                  )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                      .background(accent)
                      .clickable { if (artistTracks.isNotEmpty()) onPlayTrack(artistTracks, 0) }
                      .testTag("artist_play_$artistName"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = strings.playAll,
                      tint = Color.White,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                  IconButton(
                    onClick = { onOpenArtist(artistName) },
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.MoreVert,
                      contentDescription = artistName,
                      tint = glass.textSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      else -> {
        // Playlists tab matching original screenshot
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            GlassCard(
              shape = RoundedCornerShape(22.dp),
              borderColor = accent.copy(alpha = 0.55f),
              onClick = { showCreatePlaylist = true },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("create_playlist_button"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.22f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    Icons.Rounded.Add,
                    contentDescription = strings.createPlaylist,
                    tint = accent,
                    modifier = Modifier.size(30.dp),
                  )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.createPlaylist,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = strings.createPlaylistSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = glass.textSecondary,
                )
              }
            }
          }

          item {
            PlaylistFeatureCard(
              title = strings.recentlyPlayedPlaylist,
              subtitle = strings.smartPlaylistSubtitle,
              count = recentlyPlayedTracks.size,
              coverArtUri = recentlyPlayedTracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri,
              fallbackIcon = Icons.Rounded.History,
              testTag = "smart_playlist_recent",
              onOpen = { onOpenPlaylist("smart_recently_played", true) },
              onPlay = {
                if (recentlyPlayedTracks.isNotEmpty()) onPlayTrack(recentlyPlayedTracks, 0)
                else onOpenPlaylist("smart_recently_played", true)
              },
            )
          }

          item {
            PlaylistFeatureCard(
              title = strings.favoritesPlaylist,
              subtitle = strings.favPlaylistSubtitle,
              count = favoriteTracks.size,
              coverArtUri = favoriteTracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri,
              fallbackIcon = Icons.Rounded.Favorite,
              testTag = "smart_playlist_favorites",
              onOpen = { onOpenPlaylist("smart_favorites", true) },
              onPlay = {
                if (favoriteTracks.isNotEmpty()) onPlayTrack(favoriteTracks, 0)
                else onOpenPlaylist("smart_favorites", true)
              },
            )
          }

          item {
            PlaylistFeatureCard(
              title = strings.mostPlayedPlaylist,
              subtitle = strings.smartPlaylistSubtitle,
              count = mostPlayedTracks.size,
              coverArtUri = mostPlayedTracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri,
              fallbackIcon = Icons.Rounded.Whatshot,
              testTag = "smart_playlist_most_played",
              onOpen = { onOpenPlaylist("smart_most_played", true) },
              onPlay = {
                if (mostPlayedTracks.isNotEmpty()) onPlayTrack(mostPlayedTracks, 0)
                else onOpenPlaylist("smart_most_played", true)
              },
            )
          }

          items(customPlaylists, key = { it.name }) { playlist ->
            var showPlMenu by remember { mutableStateOf(false) }
            PlaylistFeatureCard(
              title = playlist.name,
              subtitle = null,
              count = playlist.tracks.size,
              coverArtUri = playlist.tracks.firstOrNull { it.albumArtUri.isNotBlank() }?.albumArtUri,
              fallbackIcon = Icons.Rounded.QueueMusic,
              testTag = "custom_playlist_${playlist.name}",
              onOpen = { onOpenPlaylist(playlist.name, false) },
              onPlay = {
                if (playlist.tracks.isNotEmpty()) onPlayTrack(playlist.tracks, 0)
                else onOpenPlaylist(playlist.name, false)
              },
              onMoreClick = { showPlMenu = true },
              moreMenu = {
                DropdownMenu(expanded = showPlMenu, onDismissRequest = { showPlMenu = false }) {
                  DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                    text = { Text(strings.renamePlaylist) },
                    onClick = { showPlMenu = false; renamingPlaylist = playlist.name },
                  )
                  DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    text = { Text(strings.deletePlaylist) },
                    onClick = { showPlMenu = false; onDeletePlaylist(playlist.name) },
                  )
                }
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PlaylistFeatureCard(
  title: String,
  subtitle: String?,
  count: Int,
  coverArtUri: String?,
  fallbackIcon: ImageVector,
  testTag: String,
  onOpen: () -> Unit,
  onPlay: () -> Unit,
  onMoreClick: () -> Unit = onOpen,
  moreMenu: (@Composable () -> Unit)? = null,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val strings = LocalSonvaStrings.current

  GlassCard(
    shape = RoundedCornerShape(22.dp),
    onClick = onOpen,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (coverArtUri != null) {
        AlbumArtImage(artUri = coverArtUri, size = 82.dp, cornerRadius = 16.dp)
      } else {
        Box(
          modifier = Modifier
            .size(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(fallbackIcon, contentDescription = title, tint = accent, modifier = Modifier.size(34.dp))
        }
      }
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = glass.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Spacer(Modifier.height(3.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = glass.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.height(3.dp))
        Text(
          text = "$count ${strings.songCountLabel}",
          style = MaterialTheme.typography.bodySmall,
          color = glass.textMuted,
        )
      }
      Spacer(Modifier.width(8.dp))
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent)
            .clickable(onClick = onPlay),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = strings.playAll, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Box {
          IconButton(
            onClick = onMoreClick,
            modifier = Modifier.size(40.dp),
          ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = title, tint = glass.textSecondary)
          }
          moreMenu?.invoke()
        }
      }
    }
  }
}

@Composable
fun TrackRowCard(
  track: AudioTrack,
  isCurrent: Boolean,
  isPlaying: Boolean,
  onClick: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  reorderMode: Boolean = false,
  canReorder: Boolean = true,
  canMoveUp: Boolean = false,
  canMoveDown: Boolean = false,
  onToggleReorder: () -> Unit = {},
  onMoveUp: () -> Unit = {},
  onMoveDown: () -> Unit = {},
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val strings = LocalSonvaStrings.current

  GlassCard(
    shape = RoundedCornerShape(18.dp),
    onClick = onClick,
    fillColor = if (isCurrent) accent.copy(alpha = 0.16f) else glass.cardFill,
    borderColor = if (isCurrent) accent.copy(alpha = 0.75f) else glass.cardBorder,
    modifier = modifier
      .fillMaxWidth()
      .testTag("track_card_${track.id}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        AlbumArtImage(artUri = track.albumArtUri, size = 54.dp, cornerRadius = 12.dp)
        if (isCurrent) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = 0.90f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.displayTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (isCurrent) accent else glass.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatDurationMs(track.durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = glass.textMuted,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = track.displayArtist,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (reorderMode) {
        IconButton(
          onClick = onMoveUp,
          enabled = canMoveUp,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            Icons.Rounded.ArrowUpward,
            contentDescription = null,
            tint = if (canMoveUp) accent else glass.textMuted,
          )
        }
        IconButton(
          onClick = onMoveDown,
          enabled = canMoveDown,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            Icons.Rounded.ArrowDownward,
            contentDescription = null,
            tint = if (canMoveDown) accent else glass.textMuted,
          )
        }
        IconButton(
          onClick = onToggleReorder,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(Icons.Rounded.DragIndicator, contentDescription = strings.reorderMode, tint = accent)
        }
      } else {
        if (canReorder) {
          IconButton(
            onClick = onToggleReorder,
            modifier = Modifier
              .size(40.dp)
              .testTag("track_reorder_${track.id}"),
          ) {
            Icon(
              Icons.Rounded.DragIndicator,
              contentDescription = strings.reorderMode,
              tint = glass.textMuted,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        IconButton(
          onClick = onMoreClick,
          modifier = Modifier
            .size(44.dp)
            .testTag("track_more_${track.id}"),
        ) {
          Icon(
            Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_queue),
            tint = glass.textSecondary,
          )
        }
      }
    }
  }
}
