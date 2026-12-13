// SPDX-License-Identifier: GPL-3.0-or-later

package com.ichi2.testutils

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.test.runner.AndroidJUnitRunner
import com.ichi2.anki.BundledDecks
import com.ichi2.anki.common.preferences.sharedPrefs

/**
 * A test runner which sets [com.ichi2.anki.common.utils.android.isInstrumentationTest] to true
 * so a test collection path is used
 */
@Suppress("unused") // referenced by build.gradle
class NewCollectionPathTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader?,
        className: String?,
        context: Context?,
    ): Application = super.newApplication(cl, TestingApplication::class.java.name, context)

    override fun callApplicationOnCreate(app: Application) {
        super.callApplicationOnCreate(app)
        // Keep the decks shipped with the app out of tests that open the deck picker.
        // Written directly, as release test builds may strip test-only helpers.
        val bundled =
            app.assets
                .list(BundledDecks.ASSET_DIRECTORY)
                .orEmpty()
                .toSet()
        app.sharedPrefs().edit(commit = true) { putStringSet(BundledDecks.PREF_IMPORTED_BUNDLED_DECKS, bundled) }
    }
}
