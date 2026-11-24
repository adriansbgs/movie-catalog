package com.moviecatalog.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [MovieEntity::class, FeaturedMovieEntity::class, RemoteKeyEntity::class, MovieDetailEntity::class, ReviewEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
}
