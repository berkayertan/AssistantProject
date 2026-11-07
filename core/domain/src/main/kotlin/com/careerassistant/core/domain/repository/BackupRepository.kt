package com.careerassistant.core.domain.repository

/** Saves everything the app stores to a file the user picked, and restores it. */
interface BackupRepository {
    /** [uri] is a document the user created with the system file picker. */
    suspend fun export(uri: String): BackupResult

    /** Replaces all stored data with the backup at [uri]; nothing changes if it can't be read. */
    suspend fun restore(uri: String): BackupResult
}

sealed interface BackupResult {
    /** [items] counts the records written or restored (CVs, matches, applications, …). */
    data class Done(val items: Int) : BackupResult

    /** The file isn't a backup made by this app. */
    data object NotABackup : BackupResult

    /** Made by a newer version of the app; update the app first. */
    data object TooNew : BackupResult

    /** The file couldn't be read or written. */
    data object Failed : BackupResult
}
