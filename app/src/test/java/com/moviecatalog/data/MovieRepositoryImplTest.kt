package com.moviecatalog.data

import android.content.Context
import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moviecatalog.data.local.AppDatabase
import com.moviecatalog.data.remote.MovieDetailDto
import com.moviecatalog.data.remote.MovieDto
import com.moviecatalog.data.remote.PagedResponse
import com.moviecatalog.data.remote.ReviewDto
import com.moviecatalog.data.remote.ReviewsDto
import com.moviecatalog.data.remote.VideoDto
import com.moviecatalog.data.remote.VideosDto
import com.moviecatalog.fakes.FakeTmdbApi
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalPagingApi::class)
@RunWith(AndroidJUnit4::class)
class MovieRepositoryImplTest {
    private lateinit var db: AppDatabase
    private val api = FakeTmdbApi()
    private val clock = Clock.fixed(Instant.parse("2026-11-26T00:00:00Z"), ZoneOffset.UTC)
    private lateinit var repo: MovieRepositoryImpl

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = MovieRepositoryImpl(api, db.movieDao(), clock)
    }

    @After fun tearDown() = db.close()

    private fun page(page: Int, totalPages: Int, ids: Iterable<Int>) =
        PagedResponse(page, ids.map { MovieDto(it, "Sample $it") }, totalPages)

    private fun detailDto(id: Int, trailerKey: String? = null, reviewIds: List<String> = emptyList()) = MovieDetailDto(
        id = id,
        title = "Sample $id",
        videos = VideosDto(listOfNotNull(trailerKey?.let { VideoDto(it, "YouTube", "Trailer", true) })),
        reviews = ReviewsDto(reviewIds.map { ReviewDto(it, "a", "c", "2024-01-01") }),
    )

    @Test fun refreshDetail_success_emitsMappedDetail() = runTest {
        api.detail = detailDto(id = 1, trailerKey = "k", reviewIds = listOf("r1"))
        assertTrue(repo.refreshMovieDetail(1).isSuccess)
        val d = repo.observeMovieDetail(1).first()!!
        assertEquals("k", d.trailerYoutubeKey)
        assertEquals(listOf("r1"), d.reviews.map { it.id })
    }

    @Test fun refreshDetail_offline_returnsFailureAndKeepsCache() = runTest {
        api.detail = detailDto(id = 1)
        repo.refreshMovieDetail(1)
        api.error = IOException()
        assertTrue(repo.refreshMovieDetail(1).exceptionOrNull() is IOException)
        assertNotNull(repo.observeMovieDetail(1).first())
    }

    @Test fun observeDetail_notCached_emitsNull() = runTest {
        assertNull(repo.observeMovieDetail(42).first())
    }

    @Test fun discoverMovies_emitsMappedItems() = runTest {
        api.discoverPages[1] = page(1, totalPages = 1, ids = listOf(1, 2))
        // Seed Room first so the snapshot does not race the mediator's write.
        MovieRemoteMediator(api, db.movieDao())
            .load(LoadType.REFRESH, PagingState(emptyList(), null, PagingConfig(20), 0))
        assertEquals(listOf(1, 2), repo.discoverMovies().asSnapshot().map { it.id })
    }

    @Test fun refreshNewAndPopular_sendsLast60DaysAndKeepsTop5() = runTest {
        api.newAndPopular = page(1, 1, 1..8)
        assertTrue(repo.refreshNewAndPopular().isSuccess)
        assertEquals("2026-09-27", api.lastReleasedFrom)
        assertEquals("2026-11-26", api.lastReleasedTo)
        assertEquals(20, api.lastMinVoteCount)
        assertEquals(listOf(1, 2, 3, 4, 5), repo.observeNewAndPopular().first().map { it.id })
    }

    @Test fun refreshNewAndPopular_offline_keepsCachedList() = runTest {
        api.newAndPopular = page(1, 1, listOf(1, 2))
        assertTrue(repo.refreshNewAndPopular().isSuccess)
        api.error = IOException()
        assertTrue(repo.refreshNewAndPopular().isFailure)
        assertEquals(listOf(1, 2), repo.observeNewAndPopular().first().map { it.id })
    }
}
