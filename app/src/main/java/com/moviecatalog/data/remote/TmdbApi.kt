package com.moviecatalog.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {
    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("page") page: Int,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("primary_release_date.gte") releasedFrom: String? = null, // yyyy-MM-dd; null = not sent
        @Query("primary_release_date.lte") releasedTo: String? = null,
        @Query("vote_count.gte") minVoteCount: Int? = null,
    ): PagedResponse<MovieDto>

    @GET("movie/{id}")
    suspend fun movieDetail(
        @Path("id") id: Int,
        @Query("append_to_response") append: String = "videos,reviews",
    ): MovieDetailDto
}

fun createTmdbApi(baseUrl: String, token: String, client: OkHttpClient = OkHttpClient()): TmdbApi {
    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    val authed = client.newBuilder().addInterceptor { chain ->
        chain.proceed(chain.request().newBuilder().header("Authorization", "Bearer $token").build())
    }.build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(authed)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TmdbApi::class.java)
}
