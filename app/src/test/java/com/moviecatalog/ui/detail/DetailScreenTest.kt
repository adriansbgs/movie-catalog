package com.moviecatalog.ui.detail

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.Review
import com.moviecatalog.ui.common.ErrorKind
import com.moviecatalog.ui.common.formatRuntime
import com.moviecatalog.ui.theme.MovieCatalogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DetailScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun detail(
        title: String = "Dune",
        overview: String = "A desert planet.",
        trailerKey: String? = "abc",
        reviews: List<Review> = emptyList(),
        posterUrl: String? = null,
        backdropUrl: String? = null,
    ) = MovieDetail(
        id = 1, title = title, overview = overview, posterUrl = posterUrl, backdropUrl = backdropUrl,
        releaseDate = "2024-03-01", rating = 8.2, voteCount = 1234, runtimeMinutes = 166,
        genres = listOf("Science Fiction", "Adventure"), trailerYoutubeKey = trailerKey, reviews = reviews,
    )

    private fun review(id: String, author: String) =
        Review(id, author, "Review by $author.", null, 8.0, "2024-01-05T10:00:00.000Z")

    private fun setDetail(
        state: DetailUiState,
        onRetry: () -> Unit = {},
        onBack: () -> Unit = {},
        onTrailerClick: (String) -> Unit = {},
    ) {
        rule.setContent { MovieCatalogTheme { DetailScreen(state, onRetry, onBack, onTrailerClick) } }
    }

    private fun scrollTo(text: String) = rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))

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

    @Test fun noTrailerNoReviews_showsPlaceholders() {
        setDetail(DetailUiState(detail(trailerKey = null, reviews = emptyList()), false, null))
        scrollTo("No YouTube trailer for this movie.")
        rule.onNodeWithText("No YouTube trailer for this movie.").assertIsDisplayed()
        scrollTo("No reviews yet. Nobody on TMDB has reviewed this movie.")
        rule.onNodeWithText("No reviews yet. Nobody on TMDB has reviewed this movie.").assertIsDisplayed()
    }

    @Test fun trailerClick_passesYoutubeKey() {
        var captured: String? = null
        setDetail(DetailUiState(detail(title = "Dune", trailerKey = "abc"), false, null), onTrailerClick = { captured = it })
        rule.onAllNodesWithContentDescription("Play trailer for Dune on YouTube")[0].performClick()
        assertEquals("abc", captured)
    }

    @Test fun noTrailer_hidesPlayButton() {
        setDetail(DetailUiState(detail(trailerKey = null), false, null))
        rule.onAllNodesWithContentDescription("Play trailer for", substring = true).assertCountEquals(0)
    }

    @Test fun clickTitle_doesNotOpenTrailer() {
        var captured: String? = null
        setDetail(DetailUiState(detail(title = "Dune", trailerKey = "abc"), false, null), onTrailerClick = { captured = it })
        rule.onNodeWithText("Dune").performClick()
        assertNull(captured)
    }

    @Test fun noDetailOffline_showsTryAgainAndBack() {
        var retryCount = 0
        setDetail(DetailUiState(null, false, ErrorKind.Offline), onRetry = { retryCount++ })
        rule.onNodeWithText("You're offline.").assertIsDisplayed()
        rule.onNodeWithText("Try again").performClick()
        assertEquals(1, retryCount)
        rule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test fun nullPosterBackdropAndBlankOverview_rendersFallbacks() {
        setDetail(DetailUiState(detail(title = "Dune", overview = "", posterUrl = null, backdropUrl = null), false, null))
        rule.onNodeWithText("Dune").assertIsDisplayed()
        scrollTo("TMDB has no synopsis for this movie yet.")
        rule.onNodeWithText("TMDB has no synopsis for this movie yet.").assertIsDisplayed()
    }

    @Test fun reviews_renderAuthorAndContent() {
        setDetail(DetailUiState(detail(reviews = listOf(review("1", "Alice"), review("2", "Bob"))), false, null))
        scrollTo("Reviews (2)")
        rule.onNodeWithText("Reviews (2)").assertIsDisplayed()
        scrollTo("Alice")
        rule.onNodeWithText("Review by Alice.").assertIsDisplayed()
        scrollTo("Bob")
        rule.onNodeWithText("Review by Bob.").assertIsDisplayed()
    }

    @Test fun cachedAndOffline_showsOfflineSnackbarWithTryAgain() {
        var retryCount = 0
        setDetail(DetailUiState(detail(), false, ErrorKind.Offline), onRetry = { retryCount++ })
        rule.onNodeWithText("Offline. Showing movies saved on this device.").assertIsDisplayed()
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        assertEquals(1, retryCount)
    }

    // A retry that fails fast lands on the same offline state with no frame in between.
    @Test fun cachedAndOffline_failedRetryShowsSnackbarAgain() {
        var retryCount = 0
        setDetail(DetailUiState(detail(), false, ErrorKind.Offline), onRetry = { retryCount++ })
        rule.onNodeWithText("Try again").performClick()
        rule.onNodeWithText("Offline. Showing movies saved on this device.").assertIsDisplayed()
        rule.onNodeWithText("Try again").performClick()
        rule.waitForIdle()
        assertEquals(2, retryCount)
    }

    @Test fun notFound_showsMessageAndBackWithoutRetry() {
        var backs = 0
        setDetail(DetailUiState(null, false, ErrorKind.NotFound), onBack = { backs++ })
        rule.onNodeWithText("Movie not found.").assertIsDisplayed()
        rule.onNodeWithText("Try again").assertDoesNotExist()
        rule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test fun loading_showsSkeletonWithBack() {
        setDetail(DetailUiState(null, true, null))
        rule.onNodeWithContentDescription("Loading movie details").assertExists()
        rule.onNodeWithContentDescription("Back").assertIsDisplayed()
    }
}
