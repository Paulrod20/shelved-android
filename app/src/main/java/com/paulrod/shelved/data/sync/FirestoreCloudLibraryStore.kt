package com.paulrod.shelved.data.sync

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import com.paulrod.shelved.data.model.Game
import com.paulrod.shelved.data.model.Platform
import com.paulrod.shelved.data.model.Profile
import kotlinx.coroutines.tasks.await

class FirestoreCloudLibraryStore(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : CloudLibraryStore, CloudLibraryEraser {
    override suspend fun load(userId: String): LibrarySnapshot? {
        val user = userDocument(userId).get().await()
        val gameDocuments = user.reference.collection(GAMES_COLLECTION).get().await().documents
        if (!user.exists() && gameDocuments.isEmpty()) return null

        val games = gameDocuments.mapNotNull { document ->
                document.data?.toCloudGame(document.id)
            }
        val gameOrder = user.get(GAME_ORDER_FIELD) as? List<*>
        val orderById = gameOrder.orEmpty().mapIndexedNotNull { index, id ->
            (id as? String)?.let { it to index }
        }.toMap()

        return LibrarySnapshot(
            games = games.sortedBy { orderById[it.id] ?: Int.MAX_VALUE },
            profile = user.get(PROFILE_FIELD).asStringMap()?.toProfile() ?: Profile(),
        )
    }

    override suspend fun apply(userId: String, changes: LibraryChanges) {
        if (changes.isEmpty) return

        val user = userDocument(userId)
        val operations = buildList<(WriteBatch) -> Unit> {
            if (changes.profile != null || changes.gameOrder != null) {
                add { batch ->
                    val userUpdates = buildMap<String, Any> {
                        put(SCHEMA_VERSION_FIELD, SCHEMA_VERSION)
                        put(UPDATED_AT_FIELD, FieldValue.serverTimestamp())
                        changes.profile?.let { put(PROFILE_FIELD, it.toCloudMap()) }
                        changes.gameOrder?.let { put(GAME_ORDER_FIELD, it) }
                    }
                    batch.set(
                        user,
                        userUpdates,
                        SetOptions.merge(),
                    )
                }
            }
            changes.gamesToUpsert.forEach { game ->
                add { batch ->
                    batch.set(
                        user.collection(GAMES_COLLECTION).document(game.id),
                        game.toCloudMap() + (UPDATED_AT_FIELD to FieldValue.serverTimestamp()),
                    )
                }
            }
            changes.gameIdsToDelete.forEach { gameId ->
                add { batch -> batch.delete(user.collection(GAMES_COLLECTION).document(gameId)) }
            }
        }

        operations.chunked(MAX_BATCH_OPERATIONS).forEach { operationsInBatch ->
            firestore.runBatch { batch -> operationsInBatch.forEach { it(batch) } }.await()
        }
    }

    override suspend fun deleteLibrary(userId: String) {
        val user = userDocument(userId)
        // Firestore doesn't delete subcollections with their parent, so remove each game first.
        val games = user.collection(GAMES_COLLECTION).get().await().documents
        games.chunked(MAX_BATCH_OPERATIONS).forEach { chunk ->
            firestore.runBatch { batch -> chunk.forEach { batch.delete(it.reference) } }.await()
        }
        user.delete().await()
    }

    private fun userDocument(userId: String) =
        firestore.collection(USERS_COLLECTION).document(userId)

    private fun Profile.toCloudMap(): Map<String, Any> = mapOf(
        "displayName" to displayName,
        "bio" to bio,
        "favoritePlatforms" to favoritePlatforms.map(Platform::name),
        "favoriteGameIds" to favoriteGameIds,
        "visibility" to PRIVATE_VISIBILITY,
    )

    private fun Map<String, Any?>.toProfile() = Profile(
        displayName = string("displayName").orEmpty(),
        bio = string("bio").orEmpty(),
        favoritePlatforms = stringList("favoritePlatforms")
            .mapNotNull { stored -> runCatching { Platform.valueOf(stored) }.getOrNull() }
            .distinct(),
        favoriteGameIds = stringList("favoriteGameIds").distinct(),
    )

    private fun Any?.asStringMap(): Map<String, Any?>? =
        (this as? Map<*, *>)?.entries?.associate { (key, value) -> key.toString() to value }

    private fun Map<String, Any?>.string(key: String) = this[key] as? String
    private fun Map<String, Any?>.stringList(key: String) =
        (this[key] as? List<*>)?.mapNotNull { it as? String }.orEmpty()

    private companion object {
        const val USERS_COLLECTION = "users"
        const val GAMES_COLLECTION = "games"
        const val PROFILE_FIELD = "profile"
        const val GAME_ORDER_FIELD = "gameOrder"
        const val SCHEMA_VERSION_FIELD = "schemaVersion"
        const val UPDATED_AT_FIELD = "updatedAt"
        const val PRIVATE_VISIBILITY = "private"
        const val SCHEMA_VERSION = 2L
        const val MAX_BATCH_OPERATIONS = 450
    }
}
