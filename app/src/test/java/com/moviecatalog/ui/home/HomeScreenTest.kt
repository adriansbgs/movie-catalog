package com.moviecatalog.ui.home

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.paging.LoadState
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moviecatalog.domain.Movie
import com.moviecatalog.ui.preview.pagingItemsOf
import com.moviecatalog.ui.theme.MovieCatalogTheme
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class HomeScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun movie(id: Int, title: String) = Movie(id, title, null, null, 7.8, "2024")

    private fun setHome(
        items: List<Movie>,
        newAndPopular: List<Movie> = emptyList(),
        refresh: LoadState = LoadState.NotLoading(false),
        append: LoadState = LoadState.NotLoading(false),
        onMovieClick: (Int) -> Unit = {},
        onRefresh: () -> Unit = {},
    ) {
        rule.setContent {
            MovieCatalogTheme {
                HomeScreen(pagingItemsOf(items, refresh, append), newAndPopular, onMovieClick, onRefresh)
            }
        }
    }

    @Test fun emptyAndRefreshOffline_showsOfflineStateWithTryAgain() {
        var refreshed = 0
        setHome(items = emptyList(), refresh = LoadState.Error(IOException()), onRefresh = { refreshed++ })
        rule.onNodeWithText("You're offline.").assertIsDisplayed()
        rule.onNodeWithText("Try again").assertIsDisplayed().performClick()
        assertEquals(1, refreshed)
    }

    @Test fun emptyState_pullDown_refreshes() {
        var refreshed = 0
        setHome(items = emptyList(), append = LoadState.NotLoading(true), onRefresh = { refreshed++ })
        rule.onNodeWithText("No movies right now.").assertIsDisplayed()
            .performTouchInput { swipeDown(startY = centerY, endY = centerY + 1_000f) }
        rule.waitForIdle()
        assertEquals(1, refreshed)
    }

    @Test fun heroShowsNewAndPopular_andClickOpensDetail() {
        var captured = -1
        setHome(items = listOf(movie(1, "A")), newAndPopular = listOf(movie(9, "Nine")), onMovieClick = { captured = it })
        rule.onNodeWithText("New and popular").assertIsDisplayed()
        rule.onNodeWithContentDescription("Nine, new and popular, 1 of 1").performClick()
        assertEquals(9, captured)
    }

    @Test fun emptyNewAndPopular_hidesHero_gridStillShown() {
        setHome(items = listOf(movie(1, "A")))
        rule.onNodeWithText("New and popular").assertDoesNotExist()
        rule.onNodeWithContentDescription("A").assertIsDisplayed()
    }

    @Test fun clickPoster_invokesCallbackWithId() {
        var captured = -1
        setHome(items = listOf(movie(7, "Seven")), onMovieClick = { captured = it })
        rule.onNodeWithContentDescription("Seven").performClick()
        assertEquals(7, captured)
    }

    @Test fun posterCard_readsTitleOnce() {
        setHome(items = listOf(movie(7, "Seven")))
        // The poster's content description carries the title; the visible title text is hidden from TalkBack.
        rule.onAllNodesWithText("Seven").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Seven").assertCountEquals(1)
    }

    @Test fun billing_readsRatingOutOfTen() {
        setHome(items = listOf(movie(1, "A")))
        rule.onNodeWithContentDescription("Rated 7.8 out of 10", substring = true).assertIsDisplayed()
    }

    @Test fun cachedAndOffline_showsOfflineSnackbar() {
        setHome(items = listOf(movie(1, "A")), refresh = LoadState.Error(IOException()))
        rule.onNodeWithText("Offline. Showing movies saved on this device.").assertIsDisplayed()
        rule.onNodeWithContentDescription("A").assertIsDisplayed()
    }

    @Test fun cachedAndServerError_noOfflineSnackbar() {
        val serverError = HttpException(Response.error<Unit>(500, "".toResponseBody()))
        setHome(items = listOf(movie(1, "A")), refresh = LoadState.Error(serverError))
        rule.onNodeWithText("Offline. Showing movies saved on this device.").assertDoesNotExist()
    }

    @Test fun discoverTitle_isHeading() {
        setHome(items = listOf(movie(1, "A")))
        rule.onNode(hasText("Discover") and isHeading()).assertIsDisplayed()
    }

    @Test fun appendError_keepsItemsAndShowsFooterTryAgain() {
        setHome(items = listOf(movie(1, "A"), movie(2, "B")), append = LoadState.Error(IOException()))
        rule.onNodeWithContentDescription("B").assertIsDisplayed()
        rule.onNodeWithText("Couldn't load more movies.").assertIsDisplayed()
        rule.onNodeWithText("Try again").assertIsDisplayed()
    }
}
