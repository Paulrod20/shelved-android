package com.paulrod.shelved.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paulrod.shelved.data.account.AccountDeleter
import com.paulrod.shelved.data.auth.AuthFailure
import com.paulrod.shelved.data.auth.AuthGateway
import com.paulrod.shelved.data.auth.AuthSessionProvider
import com.paulrod.shelved.data.auth.Reauthentication
import com.paulrod.shelved.data.auth.authFailure
import com.paulrod.shelved.data.export.LibraryFileWriter
import com.paulrod.shelved.data.export.libraryExportJson
import com.paulrod.shelved.data.settings.UserPreferencesStore
import com.paulrod.shelved.data.sync.LibrarySnapshot
import com.paulrod.shelved.ui.backlog.backlogSort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    sessionProvider: AuthSessionProvider,
    private val authGateway: AuthGateway,
    private val preferences: UserPreferencesStore,
    private val accountDeleter: AccountDeleter,
    private val fileWriter: LibraryFileWriter,
    private val currentLibrary: () -> LibrarySnapshot,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val controls = MutableStateFlow(SettingsControls())

    val uiState: StateFlow<SettingsUiState> = combine(
        sessionProvider.sessions,
        preferences.preferences,
        controls,
    ) { session, settings, controls ->
        SettingsUiState(
            session = session,
            sortOrder = settings.backlogSort(),
            gridColumns = settings.backlogColumns,
            isSortPickerVisible = controls.isSortPickerVisible,
            isDeleteDialogVisible = controls.isDeleteDialogVisible,
            isWorking = controls.isWorking,
            message = controls.message,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState(session = sessionProvider.currentSession),
    )

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.SortPickerRequested -> controls.update { it.copy(isSortPickerVisible = true) }
            SettingsAction.SortPickerDismissed -> controls.update { it.copy(isSortPickerVisible = false) }
            is SettingsAction.SortSelected -> {
                preferences.setBacklogSort(action.sort.name)
                controls.update { it.copy(isSortPickerVisible = false) }
            }
            is SettingsAction.ColumnsSelected -> preferences.setBacklogColumns(action.columns)
            SettingsAction.PasswordResetRequested -> sendPasswordReset()
            is SettingsAction.ExportDestinationChosen -> export(action)
            SettingsAction.DeleteRequested -> controls.update { it.copy(isDeleteDialogVisible = true) }
            SettingsAction.DeleteDismissed -> controls.update {
                if (it.isWorking) it else it.copy(isDeleteDialogVisible = false)
            }
            SettingsAction.MessageShown -> controls.update { it.copy(message = null) }
        }
    }

    fun deleteAccountWithPassword(password: String) = deleteAccount { Reauthentication.Password(password) }

    fun deleteAccountWithGoogle(idTokenProvider: suspend () -> String) =
        deleteAccount { Reauthentication.Google(idTokenProvider()) }

    private fun deleteAccount(reauthentication: suspend () -> Reauthentication) = runWork(
        onError = { error ->
            when (error.authFailure()) {
                AuthFailure.INVALID_CREDENTIALS -> SettingsMessage.WRONG_PASSWORD
                AuthFailure.NETWORK -> SettingsMessage.NETWORK
                else -> SettingsMessage.DELETE_FAILED
            }
        },
    ) {
        accountDeleter.delete(reauthentication())
        controls.update { it.copy(isDeleteDialogVisible = false, message = SettingsMessage.ACCOUNT_DELETED) }
    }

    private fun sendPasswordReset() {
        val email = uiState.value.session.email ?: return
        runWork(onError = { SettingsMessage.ACTION_FAILED }) {
            authGateway.sendPasswordReset(email)
            controls.update { it.copy(message = SettingsMessage.PASSWORD_RESET_SENT) }
        }
    }

    private fun export(action: SettingsAction.ExportDestinationChosen) =
        runWork(onError = { SettingsMessage.EXPORT_FAILED }) {
            fileWriter.write(action.destination, libraryExportJson(currentLibrary(), clock()))
            controls.update { it.copy(message = SettingsMessage.EXPORT_SAVED) }
        }

    private fun runWork(onError: (Throwable) -> SettingsMessage, work: suspend () -> Unit) {
        if (controls.value.isWorking) {
            return
        }
        controls.update { it.copy(isWorking = true, message = null) }
        viewModelScope.launch {
            try {
                work()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                controls.update { it.copy(message = onError(error)) }
            } finally {
                controls.update { it.copy(isWorking = false) }
            }
        }
    }
}

private data class SettingsControls(
    val isSortPickerVisible: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    val isWorking: Boolean = false,
    val message: SettingsMessage? = null,
)
