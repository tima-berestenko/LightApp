package com.example.lightapp.data

data class NewsItem(
    val id: String,
    val title: String,
    val description: String,
    val content: String,
    val imageUrl: String?,
    val sourceName: String,
    val date: Long,
    val link: String
)

