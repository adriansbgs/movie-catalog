package com.moviecatalog.ui.home

import androidx.paging.PagingData
import com.moviecatalog.domain.GetDiscoverMoviesUseCase
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.MovieRepository
import com.moviecatalog.domain.ObserveNewAndPopularUseCase
import com.moviecatalog.domain.RefreshNewAndPopularUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HomeViewModelTest {
    private class StubRepository : MovieRepository {
        var featuredRefreshes = 0
        override fun discoverMovies(): Flow<PagingData<Movie>> = emptyFlow()
        override fun observeNewAndPopular(): Flow<List<Movie>> = flowOf(emptyList())
        override suspend fun refreshNewAndPopular(): Result<Unit> { featuredRefreshes++; return Result.success(Unit) }
        override fun observeMovieDetail(movieId: Int): Flow<MovieDetail?> = flowOf(null)
        override suspend fun refreshMovieDetail(movieId: Int): Result<Unit> = Result.success(Unit)
    }

    private val repo = StubRepository()
    private fun viewModel() = HomeViewModel(
        GetDiscoverMoviesUseCase(repo), ObserveNewAndPopularUseCase(repo), RefreshNewAndPopularUseCase(repo),
    )

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun consumeInitialSync_isTrueOnlyOnce() {
        val vm = viewModel()
        assertTrue(vm.consumeInitialSync())
        assertFalse(vm.consumeInitialSync())
    }

    @Test fun init_refreshesFeaturedOnce() {
        viewModel()
        assertEquals(1, repo.featuredRefreshes)
    }
}
