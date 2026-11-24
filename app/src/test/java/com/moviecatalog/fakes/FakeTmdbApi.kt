package com.moviecatalog.fakes

import com.moviecatalog.data.remote.MovieDetailDto
import com.moviecatalog.data.remote.MovieDto
import com.moviecatalog.data.remote.PagedResponse
import com.moviecatalog.data.remote.TmdbApi

class FakeTmdbApi : TmdbApi {
    val discoverPages = mutableMapOf<Int, PagedResponse<MovieDto>>()
    var newAndPopular: PagedResponse<MovieDto>? = null
    var lastReleasedFrom: String? = null
    var lastReleasedTo: String? = null
    var lastMinVoteCount: Int? = null
    var detail: MovieDetailDto? = null
    var error: Throwable? = null
    var discoverCalls = 0

    override suspend fun discoverMovies(
        page: Int,
        sortBy: String,
        includeAdult: Boolean,
        releasedFrom: String?,
        releasedTo: String?,
        minVoteCount: Int?,
    ): PagedResponse<MovieDto> {
        discoverCalls++
        lastReleasedFrom = releasedFrom
        lastReleasedTo = releasedTo
        lastMinVoteCount = minVoteCount
        error?.let { throw it }
        return if (releasedFrom != null) {
            checkNotNull(newAndPopular) { "FakeTmdbApi.newAndPopular not set" }
        } else {
            checkNotNull(discoverPages[page]) { "FakeTmdbApi.discoverPages[$page] not set" }
        }
    }

    override suspend fun movieDetail(id: Int, append: String): MovieDetailDto {
        error?.let { throw it }
        return checkNotNull(detail) { "FakeTmdbApi.detail not set" }
    }
}
