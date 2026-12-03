package com.paulrod.shelved.ui.navigation

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.paulrod.shelved.AppContainer
import com.paulrod.shelved.data.sync.LibrarySessionCoordinator
import com.paulrod.shelved.data.sync.LibrarySyncCoordinator
import com.paulrod.shelved.data.sync.LibrarySnapshot
import com.paulrod.shelved.ui.ShelvedViewModel
import com.paulrod.shelved.ui.about.AboutScreen
import com.paulrod.shelved.ui.account.AccountViewModel
import com.paulrod.shelved.ui.account.AccountUiState
import com.paulrod.shelved.ui.account.AccountAuthScreen
import com.paulrod.shelved.ui.backlog.BacklogScreen
import com.paulrod.shelved.ui.backlog.BacklogViewModel
import com.paulrod.shelved.ui.components.FrostedStatusBar
import com.paulrod.shelved.ui.profile.ProfileScreen
import com.paulrod.shelved.ui.profile.ProfileViewModel
import com.paulrod.shelved.ui.search.SearchScreen
import com.paulrod.shelved.ui.settings.SettingsScreen
import com.paulrod.shelved.ui.settings.SettingsViewModel
import com.paulrod.shelved.ui.stats.StatsScreen
import com.paulrod.shelved.ui.theme.Background
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
internal fun MainApp(
    container: AppContainer,
    activityContext: Context,
) {
    val persistentRepository = container.persistentRepository
    val trialRepository = container.trialRepository
    val repository = container.activeRepository
    val imageStore = container.profileImageStore
    val coverImageStore = container.gameCoverImageStore
    val authRepository = container.authRepository
    val syncScope = rememberCoroutineScope()
    val syncCoordinator = remember(container) {
        LibrarySyncCoordinator(
            localStore = persistentRepository,
            cloudStore = container.cloudLibraryStore,
            onError = { error -> Log.e("LibrarySync", "Cloud library sync failed.", error) },
        )
    }
    val sessionCoordinator = remember(container, syncScope) {
        LibrarySessionCoordinator(
            persistentRepository = persistentRepository,
            trialRepository = trialRepository,
            activeRepository = repository,
            synchronizer = syncCoordinator,
            sessionProvider = authRepository,
            ownerStore = container.libraryOwnerStore,
            scope = syncScope,
        )
    }
    DisposableEffect(sessionCoordinator) {
        val sessionJob = sessionCoordinator.start()
        onDispose(sessionJob::cancel)
    }
    LaunchedEffect(persistentRepository, imageStore, coverImageStore) {
        imageStore.prune(setOfNotNull(persistentRepository.profile.value.profileImagePath))
        coverImageStore.prune(
            persistentRepository.games.value.mapNotNullTo(mutableSetOf()) { it.customCoverImagePath },
        )
    }
    val shelvedViewModel: ShelvedViewModel = viewModel {
        ShelvedViewModel(repository, container.gameCatalog)
    }
    val backlogViewModel: BacklogViewModel = viewModel {
        BacklogViewModel(repository, coverImageStore, container.gameCatalog, container.userPreferencesStore)
    }
    val profileViewModel: ProfileViewModel = viewModel {
        ProfileViewModel(repository, imageStore)
    }
    val accountViewModel: AccountViewModel = viewModel {
        AccountViewModel(authRepository, authRepository)
    }
    val accountState by accountViewModel.uiState.collectAsStateWithLifecycle()
    val settingsViewModel: SettingsViewModel = viewModel {
        SettingsViewModel(
            sessionProvider = authRepository,
            authGateway = authRepository,
            preferences = container.userPreferencesStore,
            accountDeleter = container.accountDeleter,
            fileWriter = container.libraryFileWriter,
            currentLibrary = { LibrarySnapshot(repository.games.value, repository.profile.value) },
        )
    }
    // Lives above the sign-in screen so Settings is still open after signing in from it.
    var openPage by rememberSaveable { mutableStateOf<MainPage?>(null) }

    if (accountState.isSignInVisible) {
        AccountAuthScreen(
            state = accountState,
            onBack = accountViewModel::dismissSignIn,
            onGoogleSignIn = {
                accountViewModel.signInWithGoogle {
                    container.googleSignInClient.getIdToken(activityContext)
                }
            },
            onCreateAccount = accountViewModel::createEmailAccount,
            onEmailSignIn = accountViewModel::signInWithEmail,
            onPasswordReset = accountViewModel::sendPasswordReset,
            onContinueAfterVerification = accountViewModel::continueAfterVerification,
            onResendVerification = accountViewModel::resendVerification,
            onClearFeedback = accountViewModel::clearFeedback,
        )
        return
    }

    if (openPage == MainPage.SETTINGS) {
        val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
        SettingsScreen(
            state = settingsState,
            onAction = settingsViewModel::onAction,
            onDeleteWithPassword = settingsViewModel::deleteAccountWithPassword,
            onDeleteWithGoogle = {
                settingsViewModel.deleteAccountWithGoogle {
                    container.googleSignInClient.getIdToken(activityContext)
                }
            },
            onSignIn = accountViewModel::showSignIn,
            onSignOut = accountViewModel::signOut,
            onBack = { openPage = null },
        )
        return
    }

    if (openPage == MainPage.ABOUT) {
        AboutScreen(onBack = { openPage = null })
        return
    }

    MainNavigation(
        shelvedViewModel = shelvedViewModel,
        backlogViewModel = backlogViewModel,
        profileViewModel = profileViewModel,
        accountViewModel = accountViewModel,
        accountState = accountState,
        onOpenSettings = { openPage = MainPage.SETTINGS },
        onOpenAbout = { openPage = MainPage.ABOUT },
    )
}

/** Full-screen pages opened on top of the tabs. */
private enum class MainPage { SETTINGS, ABOUT }

@Composable
private fun MainNavigation(
    shelvedViewModel: ShelvedViewModel,
    backlogViewModel: BacklogViewModel,
    profileViewModel: ProfileViewModel,
    accountViewModel: AccountViewModel,
    accountState: AccountUiState,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.BACKLOG) }
    val backlogState by backlogViewModel.uiState.collectAsStateWithLifecycle()
    val addSearchState by backlogViewModel.addSearchUiState.collectAsStateWithLifecycle()
    val searchState by shelvedViewModel.searchUiState.collectAsStateWithLifecycle()
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val statsState by shelvedViewModel.statsUiState.collectAsStateWithLifecycle()

    val navBarState = rememberNavBarCollapseState()
    // A new tab starts at the top of its content, so show the full bar again.
    LaunchedEffect(destination) { navBarState.expand() }
    // Content runs edge to edge under the status bar and floating nav; lists pad both ends
    // so their first and last items start clear of them.
    val contentPadding = PaddingValues(
        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        bottom = floatingNavigationClearance(),
    )
    val hazeState = rememberHazeState()

    Box(
        Modifier
            .fillMaxSize()
            .nestedScroll(navBarState.nestedScrollConnection),
    ) {
        Box(Modifier.fillMaxSize().background(Background).hazeSource(hazeState)) {
            when (destination) {
                Destination.BACKLOG -> BacklogScreen(
                    state = backlogState,
                    addSearchState = addSearchState,
                    contentPadding = contentPadding,
                    onAction = backlogViewModel::onAction,
                    onAddSearchQueryChanged = backlogViewModel::onAddSearchQueryChanged,
                    onAddSearchRetry = backlogViewModel::retryAddSearch,
                    onAddSearchGameSelected = backlogViewModel::onAddSearchGameSelected,
                )
                Destination.SEARCH -> SearchScreen(
                    state = searchState,
                    contentPadding = contentPadding,
                    onAction = shelvedViewModel::onSearchAction,
                )
                Destination.STATS -> StatsScreen(statsState, contentPadding)
                Destination.PROFILE -> ProfileScreen(
                    state = profileState,
                    accountSession = accountState.session,
                    contentPadding = contentPadding,
                    onAction = profileViewModel::onAction,
                    onSignIn = accountViewModel::showSignIn,
                    onSignOut = accountViewModel::signOut,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                )
            }
        }
        FrostedStatusBar(hazeState, Modifier.align(Alignment.TopCenter))
        FloatingNavigation(
            selected = destination,
            collapsed = navBarState.isCollapsed,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { destination = it }
    }
}
