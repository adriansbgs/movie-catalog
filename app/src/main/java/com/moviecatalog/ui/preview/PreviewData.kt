package com.moviecatalog.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.moviecatalog.domain.Movie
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
