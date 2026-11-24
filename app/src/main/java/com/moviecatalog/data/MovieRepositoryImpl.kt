package com.moviecatalog.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.moviecatalog.data.local.MovieDao
import com.moviecatalog.data.remote.TmdbApi
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.MovieRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val PAGE_SIZE = 20
private const val FEATURED_COUNT = 5
private const val NEW_WINDOW_DAYS = 60L
private const val MIN_VOTE_COUNT = 20

class MovieRepositoryImpl @Inject constructor(
    private val api: TmdbApi,
    private val dao: MovieDao,
    private val clock: Clock,
) : MovieRepository {

    @OptIn(ExperimentalPagingApi::class)
    override fun discoverMovies(): Flow<PagingData<Movie>> =
        Pager(
            PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
            remoteMediator = MovieRemoteMediator(api, dao),
        ) { dao.pagingSource() }.flow.map { data -> data.map { it.toDomain() } }

    override fun observeNewAndPopular(): Flow<List<Movie>> =
        dao.observeFeatured().map { list -> list.map { it.toDomain() } }

    override suspend fun refreshNewAndPopular(): Result<Unit> = refresh {
        val today = LocalDate.now(clock)
        val featured = api.discoverMovies(
            page = 1,
            releasedFrom = today.minusDays(NEW_WINDOW_DAYS).toString(),
            releasedTo = today.toString(),
            minVoteCount = MIN_VOTE_COUNT,
        ).results.take(FEATURED_COUNT)
        dao.replaceFeatured(featured.mapIndexed { i, dto -> dto.toFeaturedEntity(i) })
    }

    override fun observeMovieDetail(movieId: Int): Flow<MovieDetail?> =
        dao.observeDetail(movieId).map { it?.toDomain() }

    override suspend fun refreshMovieDetail(movieId: Int): Result<Unit> = refresh {
        val dto = api.movieDetail(movieId)
        dao.replaceDetail(dto.toEntity(), dto.reviews.results.map { it.toEntity(dto.id) })
    }

    private inline fun refresh(block: () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
