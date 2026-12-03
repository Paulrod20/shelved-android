package com.paulrod.shelved.data.account

import com.paulrod.shelved.data.InMemoryLibraryRepository
import com.paulrod.shelved.data.auth.AccountRemovalGateway
import com.paulrod.shelved.data.auth.AuthSession
import com.paulrod.shelved.data.auth.AuthSessionProvider
import com.paulrod.shelved.data.auth.Reauthentication
import com.paulrod.shelved.data.model.Game
import com.paulrod.shelved.data.sync.CloudLibraryEraser
import com.paulrod.shelved.data.sync.LibraryOwnerStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDeleterTest {
    private val steps = mutableListOf<String>()
    private val localLibrary = InMemoryLibraryRepository().apply { addGame(Game("1", "Hades")) }
    private val ownerStore = object : LibraryOwnerStore {
        override var userId: String? = "user-1"
    }

    @Test
    fun deletesInSafeOrderAndClearsLocalCopy() = runTest {
        deleter().delete(Reauthentication.Password("secret"))

        assertEquals(listOf("reauthenticate", "delete cloud user-1", "delete user"), steps)
        assertTrue(localLibrary.games.value.isEmpty())
        assertNull(ownerStore.userId)
    }

    @Test
    fun wrongPasswordStopsBeforeAnythingIsDeleted() = runTest {
        val result = runCatching { deleter(reauthFails = true).delete(Reauthentication.Password("nope")) }

        assertTrue(result.isFailure)
        assertEquals(listOf("reauthenticate"), steps)
        assertEquals(1, localLibrary.games.value.size)
        assertEquals("user-1", ownerStore.userId)
    }

    private fun deleter(reauthFails: Boolean = false) = AccountDeleter(
        sessionProvider = object : AuthSessionProvider {
            override val currentSession = AuthSession(userId = "user-1")
            override val sessions: Flow<AuthSession> = flowOf(currentSession)
        },
        accountRemoval = object : AccountRemovalGateway {
            override suspend fun reauthenticate(reauthentication: Reauthentication) {
                steps += "reauthenticate"
                if (reauthFails) error("Wrong password")
            }

            override suspend fun deleteCurrentUser() {
                steps += "delete user"
            }
        },
        cloudLibrary = object : CloudLibraryEraser {
            override suspend fun deleteLibrary(userId: String) {
                steps += "delete cloud $userId"
            }
        },
        localLibrary = localLibrary,
        ownerStore = ownerStore,
    )
}
