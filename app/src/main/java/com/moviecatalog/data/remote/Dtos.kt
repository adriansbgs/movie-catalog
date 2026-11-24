package com.moviecatalog.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PagedResponse<T>(
    val page: Int,
    val results: List<T> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
)

@Serializable
data class MovieDto(
    val id: Int,
    val title: String,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
)

@Serializable
data class MovieDetailDto(
    val id: Int,
    val title: String,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val runtime: Int? = null,
    val genres: List<GenreDto> = emptyList(),
    val videos: VideosDto = VideosDto(),
    val reviews: ReviewsDto = ReviewsDto(),
)

@Serializable data class GenreDto(val id: Int, val name: String)

@Serializable data class VideosDto(val results: List<VideoDto> = emptyList())

@Serializable
data class VideoDto(val key: String, val site: String, val type: String, val official: Boolean = false)

@Serializable data class ReviewsDto(val results: List<ReviewDto> = emptyList())

@Serializable
data class ReviewDto(
    val id: String,
    val author: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("author_details") val authorDetails: AuthorDetailsDto = AuthorDetailsDto(),
)

@Serializable
data class AuthorDetailsDto(
    @SerialName("avatar_path") val avatarPath: String? = null,
    val rating: Double? = null,
)
