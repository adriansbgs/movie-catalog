package com.moviecatalog.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MovieDao {
    @Query("SELECT * FROM movies ORDER BY position ASC")
    abstract fun pagingSource(): PagingSource<Int, MovieEntity>

    @Query("SELECT id FROM movies ORDER BY position ASC")
    abstract suspend fun movieIds(): List<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM movies)")
    abstract suspend fun hasMovies(): Boolean

    @Query("SELECT * FROM remote_key WHERE id = 0")
    abstract suspend fun remoteKey(): RemoteKeyEntity?

    @Transaction
    open suspend fun savePage(movies: List<MovieEntity>, nextPage: Int?, clearFirst: Boolean) {
        if (clearFirst) {
            clearMovies()
            clearRemoteKey()
        }
        insertMovies(movies)
        upsertRemoteKey(RemoteKeyEntity(nextPage = nextPage))
    }

    @Transaction
    @Query("SELECT * FROM movie_detail WHERE id = :id")
    abstract fun observeDetail(id: Int): Flow<DetailWithReviews?>

    @Transaction
    open suspend fun replaceDetail(detail: MovieDetailEntity, reviews: List<ReviewEntity>) {
        upsertDetail(detail)
        deleteReviews(detail.id)
        insertReviews(reviews)
    }

    @Query("SELECT * FROM featured_movies ORDER BY position ASC")
    abstract fun observeFeatured(): Flow<List<FeaturedMovieEntity>>

    @Transaction
    open suspend fun replaceFeatured(movies: List<FeaturedMovieEntity>) {
        clearFeatured()
        insertFeatured(movies)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertMovies(movies: List<MovieEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertRemoteKey(key: RemoteKeyEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun upsertDetail(detail: MovieDetailEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertReviews(reviews: List<ReviewEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertFeatured(movies: List<FeaturedMovieEntity>)

    @Query("DELETE FROM movies") abstract suspend fun clearMovies()
    @Query("DELETE FROM remote_key") abstract suspend fun clearRemoteKey()
    @Query("DELETE FROM reviews WHERE movieId = :movieId") abstract suspend fun deleteReviews(movieId: Int)
    @Query("DELETE FROM featured_movies") abstract suspend fun clearFeatured()
}
