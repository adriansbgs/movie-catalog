package com.moviecatalog.domain

data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val rating: Double,
    val releaseYear: String?,
)

data class MovieDetail(
    val id: Int,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String?,
    val rating: Double,
    val voteCount: Int,
    val runtimeMinutes: Int?,
    val genres: List<String>,
    val trailerYoutubeKey: String?,
    val reviews: List<Review>,
)

data class Review(
    val id: String,
    val author: String,
    val content: String,
    val avatarUrl: String?,
    val rating: Double?,
    val createdAt: String,
)
