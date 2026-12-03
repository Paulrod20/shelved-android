package com.paulrod.shelved.data.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class InMemoryUserPreferencesStore(initial: UserPreferences = UserPreferences()) : UserPreferencesStore {
    private val state = MutableStateFlow(initial)
    override val preferences: StateFlow<UserPreferences> = state

    override fun setBacklogSort(name: String) = state.update { it.copy(backlogSortName = name) }

    override fun setBacklogColumns(columns: Int) = state.update { it.copy(backlogColumns = columns) }
}
