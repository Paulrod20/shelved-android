package com.paulrod.shelved.data.export

import com.paulrod.shelved.data.model.Game
import com.paulrod.shelved.data.model.Platform
import com.paulrod.shelved.data.model.Profile
import com.paulrod.shelved.data.sync.LibrarySnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LibraryExportTest {
    private val snapshot = LibrarySnapshot(
        games = listOf(Game("igdb:1", "Hades", customCoverImagePath = "/data/covers/a.jpg", rating = 5)),
        profile = Profile(displayName = "Pat", favoritePlatforms = listOf(Platform.PC)),
    )

    @Test
    fun exportIncludesGamesProfileAndVersion() {
        val json = JSONObject(libraryExportJson(snapshot, exportedAtEpochMillis = 42L))

        assertEquals(1, json.getInt("formatVersion"))
        assertEquals(42L, json.getLong("exportedAtEpochMillis"))
        assertEquals("Pat", json.getJSONObject("profile").getString("displayName"))
        val game = json.getJSONArray("games").getJSONObject(0)
        assertEquals("Hades", game.getString("name"))
        assertEquals(5, game.getInt("rating"))
    }

    @Test
    fun exportLeavesOutDeviceOnlyCoverPaths() {
        val game = JSONObject(libraryExportJson(snapshot, 0L)).getJSONArray("games").getJSONObject(0)

        assertFalse(game.has("customCoverImagePath") && !game.isNull("customCoverImagePath"))
    }
}
