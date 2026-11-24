package com.moviecatalog.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

interface MovieRepository {
    fun discoverMovies(): Flow<PagingData<Movie>>
    fun observeNewAndPopular(): Flow<List<Movie>>
    suspend fun refreshNewAndPopular(): Result<Unit>
    fun observeMovieDetail(movieId: Int): Flow<MovieDetail?>
    suspend fun refreshMovieDetail(movieId: Int): Result<Unit>
}
