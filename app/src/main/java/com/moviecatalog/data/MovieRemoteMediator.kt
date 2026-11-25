package com.moviecatalog.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.moviecatalog.data.local.MovieDao
import com.moviecatalog.data.local.MovieEntity
import com.moviecatalog.data.remote.TmdbApi
import java.io.IOException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

internal const val PAGE_SIZE = 20

@OptIn(ExperimentalPagingApi::class)
class MovieRemoteMediator(
    private val api: TmdbApi,
    private val dao: MovieDao,
) : RemoteMediator<Int, MovieEntity>() {

    // A cached list shows at once; HomeRoute triggers the REPLACE refresh behind it once per session.
    override suspend fun initialize() =
        if (dao.hasMovies()) InitializeAction.SKIP_INITIAL_REFRESH else InitializeAction.LAUNCH_INITIAL_REFRESH

    override suspend fun load(loadType: LoadType, state: PagingState<Int, MovieEntity>): MediatorResult {
        val page = when (loadType) {
            LoadType.REFRESH -> 1
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> dao.remoteKey()?.nextPage
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        }
        return try {
            val response = api.discoverMovies(page = page)
            val end = response.page >= response.totalPages
            val movies = response.results.mapIndexed { i, dto -> dto.toEntity((page - 1) * PAGE_SIZE + i) }
            dao.savePage(movies, nextPage = if (end) null else page + 1, clearFirst = loadType == LoadType.REFRESH)
            MediatorResult.Success(endOfPaginationReached = end)
        } catch (e: IOException) {
            MediatorResult.Error(e)
        } catch (e: HttpException) {
            MediatorResult.Error(e)
        } catch (e: SerializationException) {
            MediatorResult.Error(e)
        }
    }
}
