package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TelegramResponse<T>(
    val ok: Boolean,
    val result: T? = null,
    val description: String? = null,
    @Json(name = "error_code") val errorCode: Int? = null
)

@JsonClass(generateAdapter = true)
data class TelegramUser(
    val id: Long,
    @Json(name = "is_bot") val isBot: Boolean = false,
    @Json(name = "first_name") val firstName: String = "",
    @Json(name = "last_name") val lastName: String? = null,
    val username: String? = null,
    @Json(name = "can_join_groups") val canJoinGroups: Boolean? = null,
    @Json(name = "can_read_all_group_messages") val canReadAllGroupMessages: Boolean? = null,
    @Json(name = "supports_inline_queries") val supportsInlineQueries: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class BotCommandDto(
    val command: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class SetMyCommandsRequest(
    val commands: List<BotCommandDto>
)

@JsonClass(generateAdapter = true)
data class TelegramUpdate(
    @Json(name = "update_id") val updateId: Long,
    val message: TelegramMessage? = null,
    @Json(name = "edited_message") val editedMessage: TelegramMessage? = null,
    @Json(name = "channel_post") val channelPost: TelegramMessage? = null
) {
    val effectiveMessage: TelegramMessage?
        get() = message ?: editedMessage ?: channelPost
}

@JsonClass(generateAdapter = true)
data class TelegramMessage(
    @Json(name = "message_id") val messageId: Long,
    val from: TelegramUser? = null,
    val chat: TelegramChat,
    val date: Long,
    val text: String? = null,
    val caption: String? = null
)

@JsonClass(generateAdapter = true)
data class TelegramChat(
    val id: Long,
    val type: String = "private",
    val title: String? = null,
    val username: String? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null
) {
    fun displayName(): String {
        if (!title.isNullOrBlank()) return title
        val full = listOfNotNull(firstName, lastName).joinToString(" ").trim()
        if (full.isNotEmpty()) return full
        if (!username.isNullOrBlank()) return "@$username"
        return "Chat $id"
    }
}

@JsonClass(generateAdapter = true)
data class InlineKeyboardButtonDto(
    val text: String,
    val url: String? = null
)

@JsonClass(generateAdapter = true)
data class InlineKeyboardMarkupDto(
    @Json(name = "inline_keyboard") val inlineKeyboard: List<List<InlineKeyboardButtonDto>>
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(
    @Json(name = "chat_id") val chatId: String,
    val text: String,
    @Json(name = "parse_mode") val parseMode: String? = null,
    @Json(name = "reply_markup") val replyMarkup: InlineKeyboardMarkupDto? = null
)

@JsonClass(generateAdapter = true)
data class WebhookInfoDto(
    val url: String = "",
    @Json(name = "has_custom_certificate") val hasCustomCertificate: Boolean = false,
    @Json(name = "pending_update_count") val pendingUpdateCount: Int = 0,
    @Json(name = "last_error_message") val lastErrorMessage: String? = null
)

@JsonClass(generateAdapter = true)
data class SetWebhookRequest(
    val url: String
)

@JsonClass(generateAdapter = true)
data class DeleteWebhookRequest(
    @Json(name = "drop_pending_updates") val dropPendingUpdates: Boolean = false
)

// Local persisted command & auto-reply builder rule
@JsonClass(generateAdapter = true)
data class BotCommandRule(
    val id: String,
    val command: String,
    val description: String,
    val replyText: String,
    val buttonLabel: String = "",
    val buttonUrl: String = ""
)

enum class ParseModeOption(val label: String, val apiValue: String?) {
    PLAIN("সাধারণ টেক্সট", null),
    MARKDOWN("Markdown", "Markdown"),
    HTML("HTML", "HTML")
}

enum class CodeLanguage(val title: String, val fileName: String, val badge: String) {
    PYTHON("Python", "bot.py", "python-telegram-bot"),
    NODEJS("Node.js", "bot.js", "Telegraf v4"),
    APPS_SCRIPT("Apps Script", "Code.gs", "ফ্রি সার্ভারলেস")
}
