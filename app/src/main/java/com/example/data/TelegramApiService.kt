package com.example.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TelegramApiService {

    @GET("bot{token}/getMe")
    suspend fun getMe(
        @Path(value = "token", encoded = true) token: String
    ): TelegramResponse<TelegramUser>

    @GET("bot{token}/getMyCommands")
    suspend fun getMyCommands(
        @Path(value = "token", encoded = true) token: String
    ): TelegramResponse<List<BotCommandDto>>

    @POST("bot{token}/setMyCommands")
    suspend fun setMyCommands(
        @Path(value = "token", encoded = true) token: String,
        @Body request: SetMyCommandsRequest
    ): TelegramResponse<Boolean>

    @GET("bot{token}/getUpdates")
    suspend fun getUpdates(
        @Path(value = "token", encoded = true) token: String,
        @Query("offset") offset: Long? = null,
        @Query("limit") limit: Int = 30,
        @Query("timeout") timeout: Int = 0
    ): TelegramResponse<List<TelegramUpdate>>

    @POST("bot{token}/sendMessage")
    suspend fun sendMessage(
        @Path(value = "token", encoded = true) token: String,
        @Body request: SendMessageRequest
    ): TelegramResponse<TelegramMessage>

    @GET("bot{token}/getWebhookInfo")
    suspend fun getWebhookInfo(
        @Path(value = "token", encoded = true) token: String
    ): TelegramResponse<WebhookInfoDto>

    @POST("bot{token}/setWebhook")
    suspend fun setWebhook(
        @Path(value = "token", encoded = true) token: String,
        @Body request: SetWebhookRequest
    ): TelegramResponse<Boolean>

    @POST("bot{token}/deleteWebhook")
    suspend fun deleteWebhook(
        @Path(value = "token", encoded = true) token: String,
        @Body request: DeleteWebhookRequest = DeleteWebhookRequest(false)
    ): TelegramResponse<Boolean>
}
