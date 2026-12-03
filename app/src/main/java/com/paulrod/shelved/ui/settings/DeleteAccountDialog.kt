package com.paulrod.shelved.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paulrod.shelved.ui.auth.AuthFeedbackCard
import com.paulrod.shelved.ui.auth.AuthPasswordField

/**
 * Confirms a permanent account deletion. Firebase needs a fresh sign-in before it deletes an
 * account, so email users re-enter their password and Google users pick their account again.
 */
@Composable
internal fun DeleteAccountDialog(
    needsPassword: Boolean,
    isWorking: Boolean,
    errorMessage: SettingsMessage?,
    onDismiss: () -> Unit,
    onConfirmWithPassword: (String) -> Unit,
    onConfirmWithGoogle: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    val confirm = { if (needsPassword) onConfirmWithPassword(password) else onConfirmWithGoogle() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete your account?") },
        text = {
            Column {
                Text(
                    "This permanently deletes your Shelved account and your backed-up library, " +
                        "including ratings, reviews, and notes. It can’t be undone.",
                )
                if (needsPassword) {
                    Column(Modifier.padding(top = 16.dp)) {
                        AuthPasswordField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { confirm() }),
                        )
                    }
                }
                errorMessage?.takeIf { it.isError }?.let { AuthFeedbackCard(it.text, isError = true) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isWorking) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(onClick = confirm, enabled = !isWorking && (!needsPassword || password.isNotEmpty())) {
                if (isWorking) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = DangerColor, strokeWidth = 2.dp)
                } else {
                    Text(if (needsPassword) "Delete" else "Confirm with Google", color = DangerColor)
                }
            }
        },
    )
}
