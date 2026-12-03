package com.paulrod.shelved.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paulrod.shelved.AppContainer
import kotlinx.coroutines.launch

/**
 * Runs the library session (trial vs. signed-in library, cloud sync) and image cleanup once per
 * app open.
 *
 * This used to live in the composition, which Android rebuilds on dark mode, font size, language
 * and split-screen changes. Each rebuild wiped the trial library, deleted unsaved draft images and
 * re-downloaded a signed-in user's whole library from Firestore. A ViewModel survives those
 * rebuilds, but is still cleared when the app is closed, so the next open pulls changes made on
 * other devices.
 */
internal class LibrarySessionViewModel(container: AppContainer) : ViewModel() {
    init {
        container.startLibrarySession(viewModelScope)
        viewModelScope.launch { container.pruneUnusedImages() }
    }
}
