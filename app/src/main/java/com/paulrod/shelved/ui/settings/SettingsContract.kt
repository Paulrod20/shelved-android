package com.paulrod.shelved.ui.settings

import android.net.Uri
import com.paulrod.shelved.data.auth.AuthSession
import com.paulrod.shelved.data.auth.SignInMethod
import com.paulrod.shelved.data.settings.DEFAULT_BACKLOG_COLUMNS
import com.paulrod.shelved.ui.backlog.BacklogSort

data class SettingsUiState(
    val session: AuthSession = AuthSession(),
    val sortOrder: BacklogSort = BacklogSort.RECENTLY_ADDED,
    val gridColumns: Int = DEFAULT_BACKLOG_COLUMNS,
    val isSortPickerVisible: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    val isWorking: Boolean = false,
    val message: SettingsMessage? = null,
) {
    val canResetPassword: Boolean get() = session.isSignedIn && session.email != null &&
        session.signInMethod == SignInMethod.EMAIL
}

enum class SettingsMessage(val text: String, val isError: Boolean = false) {
    PASSWORD_RESET_SENT("Check your email for a link to reset your password."),
    EXPORT_SAVED("Library exported."),
    EXPORT_FAILED("Couldn’t save the export. Try again.", isError = true),
    WRONG_PASSWORD("That password isn’t right.", isError = true),
    NETWORK("You’re offline. Connect and try again.", isError = true),
    DELETE_FAILED("Couldn’t delete your account. Try again.", isError = true),
    ACTION_FAILED("Something went wrong. Try again.", isError = true),
    ACCOUNT_DELETED("Your account and its data were deleted."),
}

sealed interface SettingsAction {
    data object SortPickerRequested : SettingsAction
    data object SortPickerDismissed : SettingsAction
    data class SortSelected(val sort: BacklogSort) : SettingsAction
    data class ColumnsSelected(val columns: Int) : SettingsAction
    data object PasswordResetRequested : SettingsAction
    data class ExportDestinationChosen(val destination: Uri) : SettingsAction
    data object DeleteRequested : SettingsAction
    data object DeleteDismissed : SettingsAction
    data object MessageShown : SettingsAction
}
