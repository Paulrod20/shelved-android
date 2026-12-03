package com.paulrod.shelved.data.settings

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

const val DEFAULT_BACKLOG_COLUMNS = 3
val BacklogColumnOptions = listOf(2, 3)

/** Device-only choices. They don't sync, since they're about this screen, not the library. */
data class UserPreferences(
    /** Name of the chosen backlog sort, or null for the app default. */
    val backlogSortName: String? = null,
    val backlogColumns: Int = DEFAULT_BACKLOG_COLUMNS,
)

interface UserPreferencesStore {
    val preferences: StateFlow<UserPreferences>
    fun setBacklogSort(name: String)
    fun setBacklogColumns(columns: Int)
}

class SharedPreferencesUserPreferencesStore(context: Context) : UserPreferencesStore {
    private val storage = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    override val preferences: StateFlow<UserPreferences> = state.asStateFlow()

    override fun setBacklogSort(name: String) {
        storage.edit { putString(SORT_KEY, name) }
        state.update { it.copy(backlogSortName = name) }
    }

    override fun setBacklogColumns(columns: Int) {
        require(columns in BacklogColumnOptions) { "Unsupported column count: $columns" }
        storage.edit { putInt(COLUMNS_KEY, columns) }
        state.update { it.copy(backlogColumns = columns) }
    }

    private fun read() = UserPreferences(
        backlogSortName = storage.getString(SORT_KEY, null),
        backlogColumns = storage.getInt(COLUMNS_KEY, DEFAULT_BACKLOG_COLUMNS)
            .takeIf { it in BacklogColumnOptions } ?: DEFAULT_BACKLOG_COLUMNS,
    )

    private companion object {
        const val PREFERENCES_NAME = "shelved_settings"
        const val SORT_KEY = "backlog_sort"
        const val COLUMNS_KEY = "backlog_columns"
    }
}
