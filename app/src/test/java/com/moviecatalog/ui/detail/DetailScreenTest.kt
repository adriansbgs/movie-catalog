package com.moviecatalog.ui.detail

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moviecatalog.ui.common.formatRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DetailScreenTest {

    @Test fun formatRuntime_cases() {
        assertEquals("2h 15m", formatRuntime(135))
        assertEquals("45m", formatRuntime(45))
        assertNull(formatRuntime(null))
        assertNull(formatRuntime(0))
    }

    @Test fun formatReviewDate_isoAndInvalid() {
        assertEquals("Jan 5, 2024", formatReviewDate("2024-01-05T10:00:00.000Z"))
        assertEquals("garbage", formatReviewDate("garbage"))
    }

    @Test fun collapsedBar_threshold() {
        assertFalse(shouldShowCollapsedBar(0, 100, 500))
        assertTrue(shouldShowCollapsedBar(0, 500, 500))
        assertTrue(shouldShowCollapsedBar(2, 0, 500))
    }
}
