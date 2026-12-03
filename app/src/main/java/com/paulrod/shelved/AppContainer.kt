package com.paulrod.shelved

import android.content.Context
import android.util.Log
import com.paulrod.shelved.data.ActiveLibraryRepository
import com.paulrod.shelved.data.CloudflareGameCatalog
import com.paulrod.shelved.data.GameCatalog
import com.paulrod.shelved.data.InMemoryLibraryRepository
import com.paulrod.shelved.data.account.AccountDeleter
import com.paulrod.shelved.data.ShelvedRepository
import com.paulrod.shelved.data.auth.AuthRepository
import com.paulrod.shelved.data.auth.GoogleSignInClient
import com.paulrod.shelved.data.cover.GameCoverImageStore
import com.paulrod.shelved.data.export.ContentResolverLibraryFileWriter
import com.paulrod.shelved.data.profile.ProfileImageStore
import com.paulrod.shelved.data.settings.SharedPreferencesUserPreferencesStore
import com.paulrod.shelved.data.sync.FirestoreCloudLibraryStore
import com.paulrod.shelved.data.sync.LibrarySessionCoordinator
import com.paulrod.shelved.data.sync.LibrarySnapshot
import com.paulrod.shelved.data.sync.LibrarySyncCoordinator
import com.paulrod.shelved.data.sync.SharedPreferencesLibraryOwnerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application-scoped dependencies shared by the UI without a DI framework. */
internal class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val persistentRepository by lazy { ShelvedRepository.getInstance(appContext) }
    val trialRepository by lazy { InMemoryLibraryRepository() }
    val activeRepository by lazy {
        val initial = if (authRepository.currentSession.isSignedIn) persistentRepository else trialRepository
        ActiveLibraryRepository(initial, applicationScope)
    }
    val gameCatalog: GameCatalog by lazy { CloudflareGameCatalog() }
    val authRepository by lazy { AuthRepository() }
    val googleSignInClient by lazy { GoogleSignInClient(appContext) }
    val profileImageStore by lazy { ProfileImageStore(appContext) }
    val gameCoverImageStore by lazy { GameCoverImageStore(appContext) }
    val cloudLibraryStore by lazy { FirestoreCloudLibraryStore() }
    val libraryOwnerStore by lazy { SharedPreferencesLibraryOwnerStore(appContext) }
    val userPreferencesStore by lazy { SharedPreferencesUserPreferencesStore(appContext) }
    val libraryFileWriter by lazy { ContentResolverLibraryFileWriter(appContext) }
    val accountDeleter by lazy {
        AccountDeleter(
            sessionProvider = authRepository,
            accountRemoval = authRepository,
            cloudLibrary = cloudLibraryStore,
            localLibrary = persistentRepository,
            ownerStore = libraryOwnerStore,
        )
    }

    /**
     * Reads and parses the saved library on a background thread as soon as the process starts.
     * With a big library that's the slowest part of launch. If the first screen gets there before
     * it finishes, it just waits for it, which is what always happened before.
     */
    fun preload() {
        applicationScope.launch(Dispatchers.IO) { persistentRepository }
    }

    /** Picks the library for whoever is signed in and keeps it synced until [scope] ends. */
    fun startLibrarySession(scope: CoroutineScope) {
        val synchronizer = LibrarySyncCoordinator(
            localStore = persistentRepository,
            cloudStore = cloudLibraryStore,
            onError = { error -> Log.e("LibrarySync", "Cloud library sync failed.", error) },
        )
        LibrarySessionCoordinator(
            persistentRepository = persistentRepository,
            trialRepository = trialRepository,
            activeRepository = activeRepository,
            synchronizer = synchronizer,
            sessionProvider = authRepository,
            ownerStore = libraryOwnerStore,
            scope = scope,
        ).start()
    }

    /** Deletes saved profile and cover images that the saved library no longer points to. */
    suspend fun pruneUnusedImages() {
        profileImageStore.prune(setOfNotNull(persistentRepository.profile.value.profileImagePath))
        gameCoverImageStore.prune(
            persistentRepository.games.value.mapNotNullTo(mutableSetOf()) { it.customCoverImagePath },
        )
    }

    fun discardTrialIfSignedOut() {
        if (!authRepository.currentSession.isSignedIn) {
            trialRepository.replaceLibrary(LibrarySnapshot())
        }
    }
}
