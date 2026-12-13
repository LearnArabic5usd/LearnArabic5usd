// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.anki

import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ichi2.anki.common.storage.CollectionHelper
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BundledDecksTest : RobolectricTest() {
    // The bundled packages contain media, which needs a collection on disk.
    override fun getCollectionStorageMode() = CollectionStorageMode.ON_DISK

    @Before
    fun setCollectionPath() {
        val collectionDirectory = assertNotNull(targetContext.getExternalFilesDir(null))
        getPreferences().edit {
            putString(CollectionHelper.PREF_COLLECTION_PATH, collectionDirectory.absolutePath)
            // RobolectricTest marks the bundled decks as imported; start from a fresh install.
            remove(BundledDecks.PREF_IMPORTED_BUNDLED_DECKS)
        }
    }

    @Test
    fun `bundled decks are shipped as assets`() {
        assertTrue(BundledDecks.pending(targetContext, getPreferences()).isNotEmpty())
    }

    @Test
    fun `bundled decks are imported once`() {
        val preferences = getPreferences()
        assertEquals(0, col.noteCount())

        assertTrue(BundledDecks.importPending(targetContext, preferences, col))
        val noteCount = col.noteCount()
        assertTrue(noteCount > 0, "bundled notes should be imported")
        assertTrue(BundledDecks.pending(targetContext, preferences).isEmpty())

        assertFalse(BundledDecks.importPending(targetContext, preferences, col), "second launch imports nothing")
        assertEquals(noteCount, col.noteCount())
    }
}
