package com.moviecatalog.di

import android.content.Context
import androidx.room.Room
import com.moviecatalog.BuildConfig
import com.moviecatalog.data.MovieRepositoryImpl
import com.moviecatalog.data.local.AppDatabase
import com.moviecatalog.data.local.MovieDao
import com.moviecatalog.data.remote.TmdbApi
import com.moviecatalog.data.remote.createTmdbApi
import com.moviecatalog.domain.MovieRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder().apply {
        // BASIC never logs headers, so the bearer token stays out of logcat.
        if (BuildConfig.DEBUG) {
            addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        }
    }.build()

    @Provides @Singleton
    fun tmdbApi(client: OkHttpClient): TmdbApi =
        createTmdbApi("https://api.themoviedb.org/3/", BuildConfig.TMDB_TOKEN, client)

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "movie_catalog.db").build()

    @Provides
    fun movieDao(db: AppDatabase): MovieDao = db.movieDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun movieRepository(impl: MovieRepositoryImpl): MovieRepository
}
