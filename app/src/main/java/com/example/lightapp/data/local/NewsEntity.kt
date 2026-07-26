package com.example.lightapp.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "news")
data class NewsEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "news_id")
    val newsId: String,
    val title: String,
    val description: String,
    val content: String,
    @ColumnInfo(name = "image_url")
    val imageUrl: String?,
    @ColumnInfo(name = "source_name")
    val sourceName: String,
    val date: Long,
    val link: String,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false
)