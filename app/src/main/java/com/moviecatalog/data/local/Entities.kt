package com.moviecatalog.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity("movies")
data class MovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val releaseDate: String?,
    val position: Int,
)

// Hero "New and popular"; separate table because ids can overlap with the grid.
@Entity("featured_movies")
data class FeaturedMovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val releaseDate: String?,
    val position: Int,
)

@Entity("remote_key")
data class RemoteKeyEntity(@PrimaryKey val id: Int = 0, val nextPage: Int?)

@Entity("movie_detail")
data class MovieDetailEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val runtime: Int?,
    val genres: String, // separated by "|"
    val trailerKey: String?,
)

@Entity("reviews", indices = [Index("movieId")])
data class ReviewEntity(
    @PrimaryKey val id: String,
    val movieId: Int,
    val author: String,
    val content: String,
    val avatarPath: String?,
    val rating: Double?,
    val createdAt: String,
)

data class DetailWithReviews(
    @Embedded val detail: MovieDetailEntity,
    @Relation(parentColumn = "id", entityColumn = "movieId") val reviews: List<ReviewEntity>,
)
