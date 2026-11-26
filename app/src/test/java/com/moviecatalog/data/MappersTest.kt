package com.moviecatalog.data

import com.moviecatalog.data.local.DetailWithReviews
import com.moviecatalog.data.local.MovieEntity
import com.moviecatalog.data.local.ReviewEntity
import com.moviecatalog.data.remote.AuthorDetailsDto
import com.moviecatalog.data.remote.GenreDto
import com.moviecatalog.data.remote.MovieDetailDto
import com.moviecatalog.data.remote.MovieDto
import com.moviecatalog.data.remote.ReviewDto
import com.moviecatalog.data.remote.VideoDto
import com.moviecatalog.data.remote.VideosDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {
    private fun v(key: String, site: String, type: String, official: Boolean = false) =
        VideoDto(key, site, type, official)

    private fun dto(backdrop: String? = null) =
        MovieDto(1, "t", "/p.jpg", backdrop, "2020-05-01", 7.5)

    @Test fun trailer_prefersOfficialTrailer() {
        assertEquals("b", listOf(v("a", "YouTube", "Teaser"), v("x", "YouTube", "Trailer"), v("b", "YouTube", "Trailer", official = true)).pickYoutubeTrailerKey())
    }
    @Test fun trailer_ignoresNonYoutube_returnsNull() { assertNull(listOf(v("a", "Vimeo", "Trailer")).pickYoutubeTrailerKey()) }
    @Test fun trailer_fallsBackToTeaser() {
        assertEquals("t", listOf(v("t", "YouTube", "Teaser"), v("c", "YouTube", "Clip")).pickYoutubeTrailerKey())
    }
    @Test fun imageUrl_nullPath_isNull() { assertNull(tmdbImageUrl(null, "w342")) }
    @Test fun imageUrl_buildsFullUrl() {
        assertEquals("https://image.tmdb.org/t/p/w342/p.jpg", tmdbImageUrl("/p.jpg", "w342"))
    }
    @Test fun avatar_gravatarPath_isUsedAsIs() {
        val r = ReviewDto("r", "a", "c", "2020", AuthorDetailsDto("/https://secure.gravatar.com/a.jpg", 5.0)).toEntity(1)
        val d = DetailWithReviews(MovieDetailDto(1, "t").toEntity(), listOf(r)).toDomain()
        assertEquals("https://secure.gravatar.com/a.jpg", d.reviews.single().avatarUrl)
    }
    @Test fun avatar_tmdbPath_usesW185() {
        val r = ReviewDto("r", "a", "c", "2020", AuthorDetailsDto("/x.jpg")).toEntity(1)
        val d = DetailWithReviews(MovieDetailDto(1, "t").toEntity(), listOf(r)).toDomain()
        assertEquals("https://image.tmdb.org/t/p/w185/x.jpg", d.reviews.single().avatarUrl)
    }
    @Test fun movie_blankReleaseDate_yearIsNull() { assertNull(MovieEntity(1, "t", null, null, 0.0, "", 0).toDomain().releaseYear) }
    @Test fun movie_mapsYearRatingAndPoster() {
        val m = dto().toEntity(0).toDomain()
        assertEquals("2020", m.releaseYear)
        assertEquals(7.5, m.rating, 0.0)
        assertEquals("https://image.tmdb.org/t/p/w342/p.jpg", m.posterUrl)
    }
    @Test fun movie_backdropUrl_usesW780() {
        assertEquals("https://image.tmdb.org/t/p/w780/b.jpg", dto("/b.jpg").toEntity(0).toDomain().backdropUrl)
    }
    @Test fun featured_mapsSameAsMovie() {
        val d = dto("/b.jpg")
        assertEquals(d.toEntity(0).toDomain(), d.toFeaturedEntity(0).toDomain())
    }
    @Test fun detail_roundTrip_genresAndTrailer() {
        val d = MovieDetailDto(
            1, "t", genres = listOf(GenreDto(1, "Action"), GenreDto(2, "Drama")),
            videos = VideosDto(listOf(v("k", "YouTube", "Trailer", official = true))),
        )
        val m = DetailWithReviews(d.toEntity(), emptyList()).toDomain()
        assertEquals(listOf("Action", "Drama"), m.genres)
        assertEquals("k", m.trailerYoutubeKey)
        assertEquals(emptyList<Any>(), m.reviews)
    }
    @Test fun detail_noGenres_isEmptyList() {
        assertEquals(emptyList<String>(), DetailWithReviews(MovieDetailDto(1, "t").toEntity(), emptyList()).toDomain().genres)
    }
    @Test fun detail_reviewsSortedNewestFirst() {
        fun r(id: String, at: String) = ReviewEntity(id, 1, "a", "c", null, null, at)
        val m = DetailWithReviews(MovieDetailDto(1, "t").toEntity(), listOf(r("old", "2020-01-01"), r("new", "2021-01-01"))).toDomain()
        assertEquals(listOf("new", "old"), m.reviews.map { it.id })
    }
    @Test fun reviewText_stripsHtmlAndMarkdown_keepsWordsAndSnakeCase() {
        assertEquals(
            "Great film. Really loved it & the snake_case_name stays.",
            "<em>Great</em> **film**. Really _loved_ it &amp; the snake_case_name stays.<br/>".toPlainReviewText(),
        )
        assertEquals("2 * 3 = 6 and a_b", "2 * 3 = 6 and a_b".toPlainReviewText())
    }
}
