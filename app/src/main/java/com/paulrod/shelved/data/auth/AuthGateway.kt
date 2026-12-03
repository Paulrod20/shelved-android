package com.paulrod.shelved.data.auth

import kotlinx.coroutines.flow.Flow

interface AuthGateway {
    suspend fun createEmailAccount(email: String, password: String): EmailAuthResult
    suspend fun signInWithEmail(email: String, password: String): EmailAuthResult
    suspend fun signInWithGoogle(idToken: String)
    suspend fun sendPasswordReset(email: String)
    suspend fun resendVerification()
    fun signOut()
}

/** Proof of identity Firebase needs before deleting an account. */
sealed interface Reauthentication {
    data class Password(val password: String) : Reauthentication
    data class Google(val idToken: String) : Reauthentication
}

/** Kept apart from [AuthGateway] so only the account deletion flow depends on it. */
interface AccountRemovalGateway {
    suspend fun reauthenticate(reauthentication: Reauthentication)
    suspend fun deleteCurrentUser()
}

interface AuthSessionProvider {
    val currentSession: AuthSession
    val sessions: Flow<AuthSession>
}
