package com.example.lightapp.data

import android.util.Log
import com.example.lightapp.data.local.NewsDao
import com.example.lightapp.data.local.NewsEntity
import com.example.lightapp.data.remote.TelegramParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton
import com.example.lightapp.BuildConfig
// --- VK API ---
interface VkApi {
    @GET("method/wall.get")
    suspend fun getWall(
        @Query("owner_id") ownerId: String,
        @Query("count") count: Int = 20,
        @Query("offset") offset: Int = 0,
        @Query("access_token") token: String,
        @Query("v") apiVersion: String = "5.199"
    ): VkResponse
}

data class VkResponse(val response: VkItems?)
data class VkItems(val items: List<VkPost>?)
data class VkPost(
    val id: Long,
    val text: String,
    val date: Long,
    val attachments: List<VkAttachment>?
)
data class VkAttachment(
    val type: String?,
    val photo: VkPhoto?,
    val video: VkVideo?
)
data class VkPhoto(val sizes: List<VkSize>?)
data class VkVideo(val image: List<VkSize>?)
data class VkSize(val url: String?, val type: String?)

@Singleton
class NewsRepository @Inject constructor(
    private val newsDao: NewsDao
) {

    companion object {
        private const val CDIUTT_OWNER_ID = "-112453940"
        private const val TELEGRAM_CHANNEL = "itcube_krasnodar"
        private const val TAG = "NewsRepository"
        private const val PAGE_SIZE = 15
    }

    private val vkApi = Retrofit.Builder()
        .baseUrl("https://api.vk.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(VkApi::class.java)

    private val telegramParser = TelegramParser()
    private var currentOffset = 0
    private val vkToken: String = BuildConfig.VK_API_TOKEN
    fun observeNews(): Flow<List<NewsItem>> {
        return newsDao.getAllNews().map { entities ->
            entities.map { it.toNewsItem() }
        }
    }

    fun observeNewsByDate(from: Long, to: Long): Flow<List<NewsItem>> {
        return newsDao.getNewsBetweenDates(from, to).map { entities ->
            entities.map { it.toNewsItem() }
        }
    }

    suspend fun refreshNews() {
        withContext(Dispatchers.IO) {
            currentOffset = 0
            val networkNews = fetchPage()
            if (!networkNews.isNullOrEmpty()) {
                newsDao.deleteAll()
                newsDao.insertAll(networkNews.map { it.toNewsEntity() })
            }
        }
    }

    suspend fun loadNextPage(): Boolean {
        return withContext(Dispatchers.IO) {
            val nextNews = fetchPage()
            if (!nextNews.isNullOrEmpty()) {
                newsDao.insertAll(nextNews.map { it.toNewsEntity() })
                true
            } else false
        }
    }

    private suspend fun fetchPage(): List<NewsItem>? {
        val allNews = mutableListOf<NewsItem>()
        try {
            val vkNews = fetchVkNews(currentOffset)
            if (vkNews.isNotEmpty()) {
                allNews.addAll(vkNews)
                currentOffset += vkNews.size
            }
        } catch (e: Exception) { Log.e(TAG, "Ошибка VK: ${e.message}", e) }
        return if (allNews.isEmpty()) null else allNews.sortedByDescending { it.date }
    }

    private suspend fun fetchVkNews(offset: Int): List<NewsItem> {
        val response = vkApi.getWall(CDIUTT_OWNER_ID, PAGE_SIZE, offset, vkToken)
        return response.response?.items?.map { post ->
            val imageUrl = post.attachments
                ?.firstOrNull { it.photo != null || it.video != null }
                ?.let { attachment ->
                    when (attachment.type) {
                        "photo" -> attachment.photo?.sizes?.lastOrNull()?.url
                        "video" -> attachment.video?.image?.lastOrNull()?.url
                        else -> null
                    }
                }
            val hasVideo = post.attachments?.any { it.type == "video" } == true
            val title: String
            val description: String
            val content: String
            if (post.text.isBlank() && hasVideo) {
                title = "Видеозапись"
                description = "Нажмите, чтобы посмотреть видео"
                content = "Видеозапись без описания"
            } else {
                title = post.text.take(80).lines().firstOrNull() ?: "Без названия"
                description = post.text.take(150).ifBlank { "Нет описания" }
                content = post.text
            }
            NewsItem(
                id = "vk_${post.id}", title = title, description = description,
                content = content, imageUrl = imageUrl, sourceName = "ВКонтакте",
                date = post.date * 1000L, link = "https://vk.com/wall${CDIUTT_OWNER_ID}_${post.id}"
            )
        } ?: emptyList()
    }
}

fun NewsEntity.toNewsItem() = NewsItem(
    id = newsId, title = title, description = description,
    content = content, imageUrl = imageUrl, sourceName = sourceName,
    date = date, link = link
)

fun NewsItem.toNewsEntity() = NewsEntity(
    newsId = id, title = title, description = description,
    content = content, imageUrl = imageUrl, sourceName = sourceName,
    date = date, link = link
)