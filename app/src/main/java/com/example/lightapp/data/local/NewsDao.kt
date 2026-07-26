package com.example.lightapp.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM news ORDER BY date DESC")
    fun getAllNews(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM news WHERE is_favorite = 1 ORDER BY date DESC")
    fun getFavoriteNews(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM news WHERE date BETWEEN :from AND :to ORDER BY date DESC")
    fun getNewsBetweenDates(from: Long, to: Long): Flow<List<NewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(news: List<NewsEntity>)

    @Update
    suspend fun update(news: NewsEntity)

    @Query("DELETE FROM news WHERE date < :threshold")
    suspend fun deleteOldNews(threshold: Long)

    @Query("DELETE FROM news")
    suspend fun deleteAll()
}