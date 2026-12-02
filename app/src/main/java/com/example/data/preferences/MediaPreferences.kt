package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AudioTrack
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent playback session storage (`media_prefs`).
 * Preserved with identical file name and keys so existing SONVA users keep their
 * last queue, track index, playback position, favorites, repeat, and shuffle state.
 */
object MediaPreferences {

  private const val PREF_NAME = "media_prefs"

  private const val KEY_QUEUE = "last_queue"
  private const val KEY_INDEX = "last_index"
  private const val KEY_POSITION = "last_position_ms"
  private const val KEY_FAVORITES = "favorites_ids"
  private const val KEY_REPEAT = "repeat_mode"
  private const val KEY_SHUFFLE = "shuffle_mode"

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

  fun saveQueue(context: Context, items: List<AudioTrack>) {
    val array = JSONArray()
    items.forEach { track ->
      val obj = JSONObject().apply {
        put("id", track.id)
        put("uri", track.uri)
        put("title", track.title)
        put("artist", track.artist)
        put("album", track.album)
        put("albumId", track.albumId)
        put("albumArtUri", track.albumArtUri)
        put("duration", track.durationMs)
        put("displayName", track.displayName)
        put("path", track.path ?: JSONObject.NULL)
        put("dateAdded", track.dateAddedSec)
        put("size", track.sizeBytes)
      }
      array.put(obj)
    }
    prefs(context).edit().putString(KEY_QUEUE, array.toString()).apply()
  }

  fun loadQueue(context: Context): List<AudioTrack> {
    val raw = prefs(context).getString(KEY_QUEUE, null) ?: return emptyList()
    val result = mutableListOf<AudioTrack>()
    runCatching {
      val array = JSONArray(raw)
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        result.add(
          AudioTrack(
            id = obj.optString("id", ""),
            uri = obj.optString("uri", ""),
            title = obj.optString("title", ""),
            artist = obj.optString("artist", ""),
            album = obj.optString("album", ""),
            albumId = obj.optString("albumId", ""),
            albumArtUri = obj.optString("albumArtUri", ""),
            durationMs = obj.optLong("duration", 0L),
            displayName = obj.optString("displayName", ""),
            path = if (obj.isNull("path")) null else obj.optString("path", "").ifBlank { null },
            dateAddedSec = obj.optLong("dateAdded", 0L),
            sizeBytes = obj.optLong("size", 0L),
          )
        )
      }
    }
    return result
  }

  fun saveIndex(context: Context, index: Int) {
    prefs(context).edit().putInt(KEY_INDEX, index).apply()
  }

  fun loadIndex(context: Context): Int = prefs(context).getInt(KEY_INDEX, 0)

  fun savePosition(context: Context, positionMs: Long) {
    prefs(context).edit().putLong(KEY_POSITION, positionMs).apply()
  }

  fun loadPosition(context: Context): Long = prefs(context).getLong(KEY_POSITION, 0L)

  fun saveFavorites(context: Context, ids: Set<String>) {
    prefs(context).edit().putStringSet(KEY_FAVORITES, ids.toSet()).apply()
  }

  fun loadFavorites(context: Context): MutableSet<String> {
    val stored = prefs(context).getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
    return stored.toMutableSet()
  }

  fun saveRepeatMode(context: Context, mode: Int) {
    prefs(context).edit().putInt(KEY_REPEAT, mode.coerceIn(0, 2)).apply()
  }

  fun loadRepeatMode(context: Context): Int = prefs(context).getInt(KEY_REPEAT, 0).coerceIn(0, 2)

  fun saveShuffleMode(context: Context, on: Boolean) {
    prefs(context).edit().putBoolean(KEY_SHUFFLE, on).apply()
  }

  fun loadShuffleMode(context: Context): Boolean = prefs(context).getBoolean(KEY_SHUFFLE, false)
}
