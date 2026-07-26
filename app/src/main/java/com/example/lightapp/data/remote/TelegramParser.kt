package com.example.lightapp.data.remote

import com.example.lightapp.data.NewsItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

class TelegramParser {
    suspend fun parseChannel(channelName: String): List<NewsItem> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "https://t.me/s/$channelName"
                val doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .get()

                doc.select(".tgme_widget_message_wrap").mapNotNull { widget ->
                    val message = widget.selectFirst(".tgme_widget_message") ?: return@mapNotNull null
                    val textElement = message.selectFirst(".tgme_widget_message_text")
                    val text = textElement?.text() ?: ""
                    if (text.isBlank()) return@mapNotNull null

                    val dateElement = message.selectFirst(".tgme_widget_message_date time")
                    val dateStr = dateElement?.attr("datetime") ?: return@mapNotNull null
                    val messageId = widget.attr("data-post").split("/").lastOrNull() ?: return@mapNotNull null

                    val date = try {
                        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault())
                            .parse(dateStr)?.time ?: System.currentTimeMillis()
                    } catch (_: Exception) { System.currentTimeMillis() }

                    NewsItem(
                        id = "tg_$messageId",
                        title = text.take(80).lines().firstOrNull() ?: "Без названия",
                        description = text.take(150),
                        content = text,
                        imageUrl = null,
                        sourceName = "Telegram (IT-Куб)",
                        date = date,
                        link = "https://t.me/$channelName/$messageId"
                    )
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}