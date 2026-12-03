package com.paulrod.shelved.data.account

import com.paulrod.shelved.data.LibraryRepository
import com.paulrod.shelved.data.auth.AccountRemovalGateway
import com.paulrod.shelved.data.auth.AuthSessionProvider
import com.paulrod.shelved.data.auth.Reauthentication
import com.paulrod.shelved.data.sync.CloudLibraryEraser
import com.paulrod.shelved.data.sync.LibraryOwnerStore
import com.paulrod.shelved.data.sync.LibrarySnapshot

/**
 * Permanently deletes the signed-in account and everything stored for it.
 *
 * The order matters: identity is confirmed first so the final step can't fail halfway, cloud
 * data is erased while the user can still write to it, and the local copy goes last, after the
 * session switches away and cloud backup has stopped.
 */
class AccountDeleter(
    private val sessionProvider: AuthSessionProvider,
    private val accountRemoval: AccountRemovalGateway,
    private val cloudLibrary: CloudLibraryEraser,
    private val localLibrary: LibraryRepository,
    private val ownerStore: LibraryOwnerStore,
) {
    suspend fun delete(reauthentication: Reauthentication) {
        val userId = sessionProvider.currentSession.userId ?: error("No signed-in user.")
        accountRemoval.reauthenticate(reauthentication)
        cloudLibrary.deleteLibrary(userId)
        accountRemoval.deleteCurrentUser()
        localLibrary.replaceLibrary(LibrarySnapshot())
        ownerStore.userId = null
    }
}
