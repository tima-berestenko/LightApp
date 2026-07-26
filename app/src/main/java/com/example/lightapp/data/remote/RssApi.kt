package com.example.lightapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface RssApi {
    @GET("method/wall.get")
    suspend fun getWall(
        @Query("owner_id") ownerId: String = "-123456789", // замените на ID другого паблика
        @Query("count") count: Int = 20
    ): VkApi.VkResponse
}