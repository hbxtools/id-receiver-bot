package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class TelegramApiException(
    override val message: String,
    val code: Int? = null
) : Exception(message)

class TelegramRepository(
    val moshi: Moshi = Moshi.Builder().build()
) {
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val api: TelegramApiService = Retrofit.Builder()
        .baseUrl("https://api.telegram.org/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(TelegramApiService::class.java)

    private val errorAdapter = moshi.adapter<TelegramResponse<Any>>(
        Types.newParameterizedType(TelegramResponse::class.java, Any::class.java)
    )

    suspend fun getMe(token: String): Result<TelegramUser> = safeCall {
        api.getMe(token.trim())
    }

    suspend fun getMyCommands(token: String): Result<List<BotCommandDto>> = safeCall {
        api.getMyCommands(token.trim())
    }

    suspend fun setMyCommands(token: String, commands: List<BotCommandDto>): Result<Boolean> = safeCall {
        api.setMyCommands(token.trim(), SetMyCommandsRequest(commands))
    }

    suspend fun getUpdates(token: String, limit: Int = 30): Result<List<TelegramUpdate>> = safeCall {
        api.getUpdates(token.trim(), limit = limit)
    }

    suspend fun sendMessage(
        token: String,
        chatId: String,
        text: String,
        parseMode: String? = null,
        buttonLabel: String = "",
        buttonUrl: String = ""
    ): Result<TelegramMessage> = safeCall {
        val markup = if (buttonLabel.isNotBlank() && buttonUrl.isNotBlank()) {
            InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(InlineKeyboardButtonDto(text = buttonLabel.trim(), url = buttonUrl.trim()))
                )
            )
        } else {
            null
        }
        api.sendMessage(
            token.trim(),
            SendMessageRequest(
                chatId = chatId.trim(),
                text = text,
                parseMode = parseMode,
                replyMarkup = markup
            )
        )
    }

    suspend fun getWebhookInfo(token: String): Result<WebhookInfoDto> = safeCall {
        api.getWebhookInfo(token.trim())
    }

    suspend fun setWebhook(token: String, url: String): Result<Boolean> = safeCall {
        api.setWebhook(token.trim(), SetWebhookRequest(url.trim()))
    }

    suspend fun deleteWebhook(token: String): Result<Boolean> = safeCall {
        api.deleteWebhook(token.trim(), DeleteWebhookRequest(dropPendingUpdates = false))
    }

    private suspend fun <T> safeCall(block: suspend () -> TelegramResponse<T>): Result<T> {
        return try {
            val response = block()
            if (response.ok && response.result != null) {
                Result.success(response.result)
            } else {
                Result.failure(
                    TelegramApiException(
                        message = friendlyErrorMessage(response.errorCode, response.description),
                        code = response.errorCode
                    )
                )
            }
        } catch (e: HttpException) {
            val rawBody = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            val parsed = rawBody?.let { runCatching { errorAdapter.fromJson(it) }.getOrNull() }
            val code = parsed?.errorCode ?: e.code()
            val desc = parsed?.description ?: e.message()
            Result.failure(TelegramApiException(friendlyErrorMessage(code, desc), code))
        } catch (_: IOException) {
            Result.failure(
                TelegramApiException("ইন্টারনেট কানেকশন পাওয়া যায়নি। নেটওয়ার্ক চেক করে আবার চেষ্টা করুন।")
            )
        } catch (e: Exception) {
            Result.failure(
                TelegramApiException(e.localizedMessage ?: "অজানা একটি সমস্যা হয়েছে।")
            )
        }
    }

    private fun friendlyErrorMessage(code: Int?, description: String?): String {
        val desc = description.orEmpty()
        return when (code) {
            401 -> "টোকেনটি সঠিক নয় বা বাতিল করা হয়েছে (401 Unauthorized)।"
            404 -> "টোকেন বা API মেথড পাওয়া যায়নি (404 Not Found)।"
            409 -> "এই বটে Webhook চালু আছে (409 Conflict)। আগে Webhook মুছুন।"
            400 -> if (desc.contains("chat not found", ignoreCase = true)) {
                "Chat ID পাওয়া যায়নি। ব্যবহারকারীকে আগে বটে /start পাঠাতে হবে।"
            } else {
                "অনুরোধে ত্রুটি: ${desc.ifBlank { "Bad Request (400)" }}"
            }
            429 -> "অনেক বেশি অনুরোধ পাঠানো হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            else -> desc.ifBlank { "Telegram API থেকে ত্রুটি পাওয়া গেছে।" }
        }
    }
}
