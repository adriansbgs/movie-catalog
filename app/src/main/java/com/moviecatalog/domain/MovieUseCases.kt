package com.moviecatalog.domain

import androidx.paging.PagingData
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetDiscoverMoviesUseCase @Inject constructor(private val repo: MovieRepository) {
    operator fun invoke(): Flow<PagingData<Movie>> = repo.discoverMovies()
}

class ObserveNewAndPopularUseCase @Inject constructor(private val repo: MovieRepository) {
    operator fun invoke(): Flow<List<Movie>> = repo.observeNewAndPopular()
}

class RefreshNewAndPopularUseCase @Inject constructor(private val repo: MovieRepository) {
    suspend operator fun invoke(): Result<Unit> = repo.refreshNewAndPopular()
}

class ObserveMovieDetailUseCase @Inject constructor(private val repo: MovieRepository) {
    operator fun invoke(movieId: Int): Flow<MovieDetail?> = repo.observeMovieDetail(movieId)
}

class RefreshMovieDetailUseCase @Inject constructor(private val repo: MovieRepository) {
    suspend operator fun invoke(movieId: Int): Result<Unit> = repo.refreshMovieDetail(movieId)
}
