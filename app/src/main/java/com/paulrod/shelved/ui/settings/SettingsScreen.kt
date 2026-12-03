package com.paulrod.shelved.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paulrod.shelved.data.auth.SignInMethod
import com.paulrod.shelved.data.settings.BacklogColumnOptions
import com.paulrod.shelved.ui.auth.AuthFeedbackCard
import com.paulrod.shelved.ui.backlog.BacklogSortSheet
import com.paulrod.shelved.ui.components.FilterPill
import com.paulrod.shelved.ui.components.SubpageScreen
import com.paulrod.shelved.ui.theme.TextPrimary

private const val EXPORT_FILE_NAME = "shelved-library.json"

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onDeleteWithPassword: (String) -> Unit,
    onDeleteWithGoogle: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { destination -> destination?.let { onAction(SettingsAction.ExportDestinationChosen(it)) } }
    // Errors inside the delete dialog are shown there instead of on the page behind it.
    val pageMessage = state.message?.takeUnless { state.isDeleteDialogVisible }

    SubpageScreen("Settings", onBack) {
        pageMessage?.let { message ->
            item(key = "message") { AuthFeedbackCard(message.text, message.isError) }
        }
        item(key = "library") {
            SettingsGroup("Library") {
                SettingsRow(
                    title = "Sort order",
                    value = state.sortOrder.label,
                    onClick = { onAction(SettingsAction.SortPickerRequested) },
                )
                SettingsDivider()
                GridSizeRow(state.gridColumns) { onAction(SettingsAction.ColumnsSelected(it)) }
                SettingsDivider()
                SettingsRow(
                    title = "Export library",
                    enabled = !state.isWorking,
                    onClick = { exportLauncher.launch(EXPORT_FILE_NAME) },
                )
            }
        }
        item(key = "account") {
            SettingsGroup("Account") {
                if (state.session.isSignedIn) {
                    SignedInRows(state, onAction, onSignOut)
                } else {
                    SettingsRow(title = "Sign in to back up your library", onClick = onSignIn)
                }
            }
        }
    }

    if (state.isSortPickerVisible) {
        BacklogSortSheet(
            selected = state.sortOrder,
            onClose = { onAction(SettingsAction.SortPickerDismissed) },
            onSelect = { onAction(SettingsAction.SortSelected(it)) },
        )
    }
    if (state.isDeleteDialogVisible) {
        DeleteAccountDialog(
            needsPassword = state.session.signInMethod == SignInMethod.EMAIL,
            isWorking = state.isWorking,
            errorMessage = state.message,
            onDismiss = { onAction(SettingsAction.DeleteDismissed) },
            onConfirmWithPassword = onDeleteWithPassword,
            onConfirmWithGoogle = onDeleteWithGoogle,
        )
    }
}

@Composable
private fun SignedInRows(state: SettingsUiState, onAction: (SettingsAction) -> Unit, onSignOut: () -> Unit) {
    SettingsRow(
        title = "Signed in as",
        value = state.session.email ?: state.session.displayName,
        showChevron = false,
    )
    if (state.canResetPassword) {
        SettingsDivider()
        SettingsRow(
            title = "Reset password",
            enabled = !state.isWorking,
            onClick = { onAction(SettingsAction.PasswordResetRequested) },
        )
    }
    SettingsDivider()
    SettingsRow(title = "Sign out", showChevron = false, onClick = onSignOut)
    SettingsDivider()
    SettingsRow(
        title = "Delete account",
        titleColor = DangerColor,
        showChevron = false,
        enabled = !state.isWorking,
        onClick = { onAction(SettingsAction.DeleteRequested) },
    )
}

@Composable
private fun GridSizeRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Covers per row", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BacklogColumnOptions.forEach { columns ->
                FilterPill("$columns", selected == columns) { onSelect(columns) }
            }
        }
    }
}

