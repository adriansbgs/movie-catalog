package com.moviecatalog

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ScaffoldTest {
    @Test
    fun resourcesAreAvailableToUnitTests() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        assertEquals("Movie Catalog", context.getString(R.string.app_name))
    }
}
