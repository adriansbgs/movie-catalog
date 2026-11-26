package com.moviecatalog.data

import android.content.Context
import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator.InitializeAction
import androidx.paging.RemoteMediator.MediatorResult
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moviecatalog.data.local.AppDatabase
import com.moviecatalog.data.local.FeaturedMovieEntity
import com.moviecatalog.data.local.MovieDetailEntity
import com.moviecatalog.data.local.MovieEntity
import com.moviecatalog.data.local.ReviewEntity
import com.moviecatalog.data.remote.MovieDto
import com.moviecatalog.data.remote.PagedResponse
import com.moviecatalog.fakes.FakeTmdbApi
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalPagingApi::class)
@RunWith(AndroidJUnit4::class)
class MovieRemoteMediatorTest {
    private lateinit var db: AppDatabase
    private val dao get() = db.movieDao()
    private val api = FakeTmdbApi()
    private lateinit var mediator: MovieRemoteMediator
    private val emptyState = PagingState<Int, MovieEntity>(emptyList(), null, PagingConfig(20), 0)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        mediator = MovieRemoteMediator(api, dao)
    }

    @After fun tearDown() = db.close()

    private fun movieEntity(id: Int, position: Int) = MovieEntity(id, "Sample $id", null, null, 7.0, "2024-01-01", position)

    private fun page(page: Int, totalPages: Int, ids: List<Int>) =
        PagedResponse(page, ids.map { MovieDto(it, "Sample $it") }, totalPages)

    @Test fun refresh_replacesOldCacheWithServerData() = runTest {
        dao.savePage(listOf(movieEntity(99, 0)), nextPage = 5, clearFirst = true)
        api.discoverPages[1] = page(1, totalPages = 3, ids = listOf(1, 2))
        val result = mediator.load(LoadType.REFRESH, emptyState)
        assertFalse((result as MediatorResult.Success).endOfPaginationReached)
        assertEquals(listOf(1, 2), dao.movieIds())
        assertEquals(2, dao.remoteKey()?.nextPage)
    }

    @Test fun append_usesNextPageAndKeepsOrder() = runTest {
        api.discoverPages[1] = page(1, 3, listOf(1, 2))
        api.discoverPages[2] = page(2, 3, listOf(3, 4))
        mediator.load(LoadType.REFRESH, emptyState)
        val result = mediator.load(LoadType.APPEND, emptyState)
        assertFalse((result as MediatorResult.Success).endOfPaginationReached)
        assertEquals(listOf(1, 2, 3, 4), dao.movieIds())
        assertEquals(3, dao.remoteKey()?.nextPage)
    }

    @Test fun append_lastPage_endsPagination() = runTest {
        api.discoverPages[1] = page(1, 1, listOf(1, 2))
        val first = mediator.load(LoadType.REFRESH, emptyState)
        assertTrue((first as MediatorResult.Success).endOfPaginationReached)
        assertEquals(null, dao.remoteKey()?.nextPage)
        val calls = api.discoverCalls
        val next = mediator.load(LoadType.APPEND, emptyState)
        assertTrue((next as MediatorResult.Success).endOfPaginationReached)
        assertEquals(calls, api.discoverCalls)
    }

    @Test fun append_duplicateIdAcrossPages_keepsSingleRow() = runTest {
        api.discoverPages[1] = page(1, 2, listOf(1, 2))
        api.discoverPages[2] = page(2, 2, listOf(2, 3))
        mediator.load(LoadType.REFRESH, emptyState)
        mediator.load(LoadType.APPEND, emptyState)
        val ids = dao.movieIds()
        assertEquals(3, ids.size)
        assertEquals(ids.toSet().size, ids.size)
    }

    @Test fun refresh_offline_returnsErrorAndKeepsCache() = runTest {
        dao.savePage(listOf(movieEntity(7, 0)), 2, true)
        api.error = IOException()
        assertTrue(mediator.load(LoadType.REFRESH, emptyState) is MediatorResult.Error)
        assertEquals(listOf(7), dao.movieIds())
    }

    @Test fun append_offline_returnsErrorAndKeepsLoadedPages() = runTest {
        api.discoverPages[1] = page(1, 3, listOf(1, 2))
        mediator.load(LoadType.REFRESH, emptyState)
        api.error = IOException()
        assertTrue(mediator.load(LoadType.APPEND, emptyState) is MediatorResult.Error)
        assertEquals(listOf(1, 2), dao.movieIds())
        assertEquals(2, dao.remoteKey()?.nextPage)
    }

    @Test fun initialize_emptyCache_launchesInitialRefresh() = runTest {
        assertEquals(InitializeAction.LAUNCH_INITIAL_REFRESH, mediator.initialize())
    }

    @Test fun initialize_cachedMovies_skipsInitialRefresh() = runTest {
        dao.savePage(listOf(movieEntity(7, 0)), 2, true)
        assertEquals(InitializeAction.SKIP_INITIAL_REFRESH, mediator.initialize())
    }

    @Test fun prepend_endsImmediately() = runTest {
        val r = mediator.load(LoadType.PREPEND, emptyState)
        assertTrue((r as MediatorResult.Success).endOfPaginationReached)
    }

    @Test fun replaceDetail_replacesOldReviews() = runTest {
        val d = MovieDetailEntity(1, "Sample", "", null, null, null, 7.0, 1, null, "", null)
        fun r(id: String) = ReviewEntity(id, 1, "a", "c", null, null, "2024-01-01")
        dao.replaceDetail(d, listOf(r("r1"), r("r2")))
        dao.replaceDetail(d, listOf(r("r3")))
        assertEquals(listOf("r3"), dao.observeDetail(1).first()!!.reviews.map { it.id })
    }

    @Test fun replaceFeatured_replacesWholeList() = runTest {
        fun f(id: Int) = FeaturedMovieEntity(id, "Sample $id", null, null, 7.0, null, id)
        dao.replaceFeatured(listOf(f(1), f(2), f(3)))
        dao.replaceFeatured(listOf(f(4)))
        assertEquals(listOf(4), dao.observeFeatured().first().map { it.id })
    }
}
