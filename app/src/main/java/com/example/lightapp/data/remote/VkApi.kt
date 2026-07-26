package com.example.lightapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface VkApi {
    @GET("method/wall.get")
    suspend fun getWall(
        @Query("owner_id") ownerId: String = "-128202334",
        @Query("count") count: Int = 20
    ): VkResponse

    data class VkResponse(val response: VkItems?)
    data class VkItems(val items: List<VkPost>?)
    data class VkPost(
        val id: Long,
        val text: String,
        val date: Long,
        val attachments: List<Attachment>?
    )
    data class Attachment(val photo: Photo?)
    data class Photo(val sizes: List<Size>?)
    data class Size(val url: String?)
}