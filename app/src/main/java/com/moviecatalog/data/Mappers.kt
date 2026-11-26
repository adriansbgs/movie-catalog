package com.moviecatalog.data

import com.moviecatalog.data.local.DetailWithReviews
import com.moviecatalog.data.local.FeaturedMovieEntity
import com.moviecatalog.data.local.MovieDetailEntity
import com.moviecatalog.data.local.MovieEntity
import com.moviecatalog.data.local.ReviewEntity
import com.moviecatalog.data.remote.MovieDetailDto
import com.moviecatalog.data.remote.MovieDto
import com.moviecatalog.data.remote.ReviewDto
import com.moviecatalog.data.remote.VideoDto
import com.moviecatalog.domain.Movie
import com.moviecatalog.domain.MovieDetail
import com.moviecatalog.domain.Review

private const val IMAGE_BASE = "https://image.tmdb.org/t/p/"
private const val GENRE_SEPARATOR = "|"

fun tmdbImageUrl(path: String?, size: String): String? = path?.let { "$IMAGE_BASE$size$it" }

fun List<VideoDto>.pickYoutubeTrailerKey(): String? {
    val yt = filter { it.site == "YouTube" }
    return (yt.firstOrNull { it.type == "Trailer" && it.official }
        ?: yt.firstOrNull { it.type == "Trailer" }
        ?: yt.firstOrNull { it.type == "Teaser" })?.key
}

private fun year(releaseDate: String?): String? = releaseDate?.takeIf { it.isNotBlank() }?.take(4)

private fun movie(id: Int, title: String, poster: String?, backdrop: String?, rating: Double, date: String?) =
    Movie(id, title, tmdbImageUrl(poster, "w342"), tmdbImageUrl(backdrop, "w780"), rating, year(date))

fun MovieDto.toEntity(position: Int) =
    MovieEntity(id, title, posterPath, backdropPath, voteAverage, releaseDate, position)

fun MovieEntity.toDomain() = movie(id, title, posterPath, backdropPath, voteAverage, releaseDate)

fun MovieDto.toFeaturedEntity(position: Int) =
    FeaturedMovieEntity(id, title, posterPath, backdropPath, voteAverage, releaseDate, position)

fun FeaturedMovieEntity.toDomain() = movie(id, title, posterPath, backdropPath, voteAverage, releaseDate)

fun MovieDetailDto.toEntity() = MovieDetailEntity(
    id, title, overview, posterPath, backdropPath, releaseDate, voteAverage, voteCount, runtime,
    genres.joinToString(GENRE_SEPARATOR) { it.name },
    videos.results.pickYoutubeTrailerKey(),
)

fun ReviewDto.toEntity(movieId: Int) =
    ReviewEntity(id, movieId, author, content, authorDetails.avatarPath, authorDetails.rating, createdAt)

private val HTML_TAG = Regex("<[^>]+>")
private val MARKDOWN_EMPHASIS = Regex("""\*\*|__|(?<!\w)[*_](?=\S)|(?<=\S)[*_](?!\w)""")

/** TMDB review text mixes in HTML tags and markdown emphasis; the UI shows plain text. */
// ponytail: regex covers tags and emphasis, swap for a markdown renderer if styled reviews are wanted.
internal fun String.toPlainReviewText() = replace(HTML_TAG, "")
    .replace(MARKDOWN_EMPHASIS, "")
    .replace("&quot;", "\"").replace("&#39;", "'")
    .replace("&lt;", "<").replace("&gt;", ">")
    .replace("&amp;", "&")
    .trim()

private fun ReviewEntity.toDomain() = Review(
    id, author, content.toPlainReviewText(),
    // Some authors carry a full URL prefixed with "/".
    avatarPath?.let { if (it.startsWith("/http")) it.drop(1) else tmdbImageUrl(it, "w185") },
    rating, createdAt,
)

fun DetailWithReviews.toDomain() = MovieDetail(
    detail.id, detail.title, detail.overview,
    tmdbImageUrl(detail.posterPath, "w342"), tmdbImageUrl(detail.backdropPath, "w780"),
    detail.releaseDate, detail.voteAverage, detail.voteCount, detail.runtime,
    if (detail.genres.isEmpty()) emptyList() else detail.genres.split(GENRE_SEPARATOR),
    detail.trailerKey,
    reviews.sortedByDescending { it.createdAt }.map { it.toDomain() },
)
