package com.moviecatalog.ui.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.moviecatalog.MainDispatcherRule
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.ObserveMovieDetailUseCase
import com.moviecatalog.domain.RefreshMovieDetailUseCase
import com.moviecatalog.fakes.FakeMovieRepository
import com.moviecatalog.ui.common.ErrorKind
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val repo = FakeMovieRepository()
    private val sampleDetail = MovieDetail(
        id = 1, title = "Sample Movie", overview = "Overview", posterUrl = null, backdropUrl = null,
        releaseDate = "2024-01-01", rating = 7.5, voteCount = 10, runtimeMinutes = 100,
        genres = listOf("Drama"), trailerYoutubeKey = null, reviews = emptyList(),
    )

    private fun vm() = DetailViewModel(
        SavedStateHandle(mapOf("movieId" to 1)),
        ObserveMovieDetailUseCase(repo),
        RefreshMovieDetailUseCase(repo),
    )

    @Test fun noCache_refreshFailsOffline_showsErrorWithoutDetail() = runTest {
        repo.refreshResult = Result.failure(IOException())
        vm().uiState.test { assertEquals(DetailUiState(null, false, ErrorKind.Offline), expectMostRecentItem()) }
    }

    @Test fun cached_refreshFails_keepsDetailAndFlagsError() = runTest {
        repo.detailFlow.value = sampleDetail
        repo.refreshResult = Result.failure(IOException())
        vm().uiState.test {
            val s = expectMostRecentItem()
            assertEquals(sampleDetail, s.detail)
            assertEquals(ErrorKind.Offline, s.error)
        }
    }

    @Test fun refreshSuccess_showsDetailNoError() = runTest {
        repo.detailFlow.value = sampleDetail
        vm().uiState.test {
            val s = expectMostRecentItem()
            assertNotNull(s.detail)
            assertNull(s.error)
            assertFalse(s.isRefreshing)
            assertEquals(1, repo.refreshCalls)
        }
    }

    @Test fun retry_afterFailure_refreshesAgainAndClearsError() = runTest {
        repo.refreshResult = Result.failure(IOException())
        val vm = vm()
        vm.uiState.test {
            assertEquals(ErrorKind.Offline, expectMostRecentItem().error)
            repo.refreshResult = Result.success(Unit)
            vm.retry()
            assertNull(expectMostRecentItem().error)
        }
        assertEquals(2, repo.refreshCalls)
    }

    @Test fun staleFailingRefresh_doesNotOverwriteNewerSuccess() = runTest {
        val slowFailure = CompletableDeferred<Result<Unit>>()
        repo.refreshGates.add(slowFailure)
        val vm = vm()
        vm.uiState.test {
            vm.retry()
            slowFailure.complete(Result.failure(IOException()))
            val s = expectMostRecentItem()
            assertNull(s.error)
            assertFalse(s.isRefreshing)
        }
    }
}
