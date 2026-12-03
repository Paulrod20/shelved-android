package com.paulrod.shelved.data.sync

interface CloudLibraryStore {
    suspend fun load(userId: String): LibrarySnapshot?
    suspend fun apply(userId: String, changes: LibraryChanges)
}

/** Separate from [CloudLibraryStore] so only account deletion can erase a whole library. */
interface CloudLibraryEraser {
    suspend fun deleteLibrary(userId: String)
}
