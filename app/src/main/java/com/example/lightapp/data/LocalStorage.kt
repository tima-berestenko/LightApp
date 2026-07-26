package com.example.lightapp.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object LocalStorage {
    private const val PREFS_NAME = "news_prefs"
    private const val KEY_NEWS = "cached_news"

    fun saveNews(context: Context, newsList: List<NewsItem>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = Gson().toJson(newsList)
        prefs.edit().putString(KEY_NEWS, json).apply()
    }

    fun loadNews(context: Context): List<NewsItem>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_NEWS, null) ?: return null
        val type = object : TypeToken<List<NewsItem>>() {}.type
        return try {
            Gson().fromJson(json, type)
        } catch (e: Exception) {
            null
        }
    }
}