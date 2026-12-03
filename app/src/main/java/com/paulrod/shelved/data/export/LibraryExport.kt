package com.paulrod.shelved.data.export

import android.content.Context
import android.net.Uri
import com.paulrod.shelved.data.sync.LibrarySnapshot
import com.paulrod.shelved.data.toStoredJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val EXPORT_FORMAT_VERSION = 1

/**
 * The backup file users save from Settings. Versioned so a future import can read old files.
 * Custom cover paths are left out because they only point at files on this device.
 */
internal fun libraryExportJson(snapshot: LibrarySnapshot, exportedAtEpochMillis: Long): String =
    JSONObject().apply {
        put("app", "Shelved")
        put("formatVersion", EXPORT_FORMAT_VERSION)
        put("exportedAtEpochMillis", exportedAtEpochMillis)
        put(
            "profile",
            JSONObject().apply {
                put("displayName", snapshot.profile.displayName)
                put("bio", snapshot.profile.bio)
                put("favoritePlatforms", JSONArray(snapshot.profile.favoritePlatforms.map { it.name }))
                put("favoriteGameIds", JSONArray(snapshot.profile.favoriteGameIds))
            },
        )
        put(
            "games",
            JSONArray().apply {
                snapshot.games.forEach { put(it.copy(customCoverImagePath = null).toStoredJson()) }
            },
        )
    }.toString(2)

interface LibraryFileWriter {
    suspend fun write(destination: Uri, contents: String)
}

class ContentResolverLibraryFileWriter(context: Context) : LibraryFileWriter {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun write(destination: Uri, contents: String) = withContext(Dispatchers.IO) {
        val stream = resolver.openOutputStream(destination, "wt") ?: error("Couldn't open $destination")
        stream.bufferedWriter().use { it.write(contents) }
    }
}
