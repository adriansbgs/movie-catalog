package com.moviecatalog.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.Review
import kotlinx.coroutines.flow.flowOf

// Image urls stay null so previews and tests show the placeholder instead of hitting the network.
object PreviewData {
    val movie = Movie(1, "Sample Movie One", null, null, 7.8, "2024")

    val movies = listOf(
        movie,
        Movie(2, "Sample Movie Two With A Much Longer Title", null, null, 6.4, "2023"),
        Movie(3, "Sample Movie Three", null, null, 0.0, null),
        Movie(4, "Sample Movie Four", null, null, 8.1, "2025"),
        Movie(5, "Sample Movie Five", null, null, 5.9, "2022"),
        Movie(6, "Sample Movie Six", null, null, 7.2, "2021"),
    )

    val review = Review(
        id = "r1",
        author = "Sample Reviewer",
        content = "A patient, handsome film that takes its time. The second half lands every beat the first half sets up, " +
            "and the score carries the quiet scenes. Some side characters get little to do, and the ending runs a " +
            "few minutes long, but it is the kind of movie that rewards a big screen and a dark room.",
        avatarUrl = null,
        rating = 8.0,
        createdAt = "2024-01-05T10:00:00.000Z",
    )

    val reviews = listOf(
        review,
        Review("r2", "another_viewer", "Short and sweet. Worth a watch.", null, null, "2024-02-11T08:30:00.000Z"),
    )

    val movieDetail = MovieDetail(
        id = 1,
        title = "Sample Movie One",
        overview = "A cartographer maps a coastline that keeps changing overnight. As the tides redraw the shore, " +
            "she starts to suspect the map is drawing her. A slow-burn mystery about memory, home and the stories " +
            "towns tell about themselves. Filmed on location over four seasons, with a cast of mostly first-time " +
            "actors from the region.",
        posterUrl = null,
        backdropUrl = null,
        releaseDate = "2024-03-01",
        rating = 8.2,
        voteCount = 1234,
        runtimeMinutes = 166,
        genres = listOf("Drama", "Mystery", "Science Fiction"),
        trailerYoutubeKey = "sample",
        reviews = reviews,
    )
}

/** Static [LazyPagingItems] for previews and Compose tests. */
@Composable
fun pagingItemsOf(
    items: List<Movie>,
    refresh: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
    append: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
): LazyPagingItems<Movie> {
    val flow = remember(items, refresh, append) {
        val states = LoadStates(refresh, LoadState.NotLoading(endOfPaginationReached = true), append)
        flowOf(PagingData.from(items, sourceLoadStates = states))
    }
    return flow.collectAsLazyPagingItems()
}
