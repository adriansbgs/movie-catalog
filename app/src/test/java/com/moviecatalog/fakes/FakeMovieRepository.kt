package com.moviecatalog.fakes

import androidx.paging.PagingData
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.MovieRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

class FakeMovieRepository : MovieRepository {
    val detailFlow = MutableStateFlow<MovieDetail?>(null)
    var refreshResult: Result<Unit> = Result.success(Unit)
    var refreshCalls = 0

    /** Each queued gate suspends one refresh call until completed; when empty, refreshResult returns at once. */
    val refreshGates = ArrayDeque<CompletableDeferred<Result<Unit>>>()

    override fun discoverMovies(): Flow<PagingData<Movie>> = emptyFlow()
    override fun observeNewAndPopular(): Flow<List<Movie>> = flowOf(emptyList())
    override suspend fun refreshNewAndPopular(): Result<Unit> = Result.success(Unit)
    override fun observeMovieDetail(movieId: Int): Flow<MovieDetail?> = detailFlow
    override suspend fun refreshMovieDetail(movieId: Int): Result<Unit> {
        refreshCalls++
        return refreshGates.removeFirstOrNull()?.await() ?: refreshResult
    }
}
