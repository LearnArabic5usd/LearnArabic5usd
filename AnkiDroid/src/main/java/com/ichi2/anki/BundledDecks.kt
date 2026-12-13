// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import anki.import_export.ImportAnkiPackageOptions
import com.ichi2.anki.libanki.Collection
import timber.log.Timber
import java.io.File

/**
 * Imports the `.apkg` decks shipped in `assets/bundled_decks/` into the collection, so users
 * have them without a manual import.
 *
 * Each package is imported once: its asset name is recorded in [PREF_IMPORTED_BUNDLED_DECKS]
 * after a successful import, so later launches skip it. A package added in a later app version
 * has a new name and is imported on the first launch after the update.
 */
object BundledDecks {
    @VisibleForTesting
    const val ASSET_DIRECTORY = "bundled_decks"

    @VisibleForTesting
    const val PREF_IMPORTED_BUNDLED_DECKS = "importedBundledDecks"

    /** @return the asset names of the bundled packages not yet imported */
    fun pending(
        context: Context,
        preferences: SharedPreferences,
    ): List<String> {
        val imported = preferences.getStringSet(PREF_IMPORTED_BUNDLED_DECKS, emptySet()).orEmpty()
        val bundled = context.assets.list(ASSET_DIRECTORY).orEmpty()
        return bundled.filter { it.endsWith(".apkg", ignoreCase = true) && it !in imported }.sorted()
    }

    /**
     * Imports every pending bundled package into [col].
     *
     * A package that fails to import is logged and left pending, so it is retried on a later launch.
     *
     * @return whether any package was imported
     */
    fun importPending(
        context: Context,
        preferences: SharedPreferences,
        col: Collection,
    ): Boolean {
        var importedAny = false
        for (name in pending(context, preferences)) {
            val temp = File.createTempFile("bundled_deck", ".apkg", context.cacheDir)
            try {
                context.assets.open("$ASSET_DIRECTORY/$name").use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
                Timber.i("Importing bundled deck %s", name)
                col.importAnkiPackage(temp.absolutePath, ImportAnkiPackageOptions.getDefaultInstance())
                markImported(preferences, name)
                importedAny = true
            } catch (e: Exception) {
                Timber.w(e, "Failed to import bundled deck %s", name)
            } finally {
                temp.delete()
            }
        }
        return importedAny
    }

    /**
     * Records every bundled package as imported without importing it.
     *
     * Tests use this so a test that opens the deck picker starts from the collection it set up.
     */
    @VisibleForTesting
    fun markAllImported(
        context: Context,
        preferences: SharedPreferences,
    ) {
        val bundled =
            context.assets
                .list(ASSET_DIRECTORY)
                .orEmpty()
                .toSet()
        preferences.edit { putStringSet(PREF_IMPORTED_BUNDLED_DECKS, bundled) }
    }

    private fun markImported(
        preferences: SharedPreferences,
        name: String,
    ) {
        val imported = preferences.getStringSet(PREF_IMPORTED_BUNDLED_DECKS, emptySet()).orEmpty()
        preferences.edit { putStringSet(PREF_IMPORTED_BUNDLED_DECKS, imported + name) }
    }
}
