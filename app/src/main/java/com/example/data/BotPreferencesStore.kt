package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botStudioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bot_studio_prefs"
)

class BotPreferencesStore(
    private val context: Context,
    moshi: Moshi
) {
    private val commandListType = Types.newParameterizedType(List::class.java, BotCommandRule::class.java)
    private val commandListAdapter = moshi.adapter<List<BotCommandRule>>(commandListType)

    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val COMMAND_RULES_JSON = stringPreferencesKey("command_rules_json")
        val COMPLETED_STEPS = stringSetPreferencesKey("completed_guide_steps")
    }

    val savedTokenFlow: Flow<String> = context.botStudioDataStore.data.map { prefs ->
        prefs[Keys.BOT_TOKEN].orEmpty()
    }

    val commandRulesFlow: Flow<List<BotCommandRule>> = context.botStudioDataStore.data.map { prefs ->
        val raw = prefs[Keys.COMMAND_RULES_JSON]
        if (raw.isNullOrBlank()) {
            defaultStarterRules()
        } else {
            runCatching { commandListAdapter.fromJson(raw) }.getOrNull() ?: defaultStarterRules()
        }
    }

    val completedStepsFlow: Flow<Set<String>> = context.botStudioDataStore.data.map { prefs ->
        prefs[Keys.COMPLETED_STEPS] ?: emptySet()
    }

    suspend fun saveToken(token: String) {
        context.botStudioDataStore.edit { prefs ->
            prefs[Keys.BOT_TOKEN] = token.trim()
        }
    }

    suspend fun clearToken() {
        context.botStudioDataStore.edit { prefs ->
            prefs.remove(Keys.BOT_TOKEN)
        }
    }

    suspend fun saveCommandRules(rules: List<BotCommandRule>) {
        val json = commandListAdapter.toJson(rules)
        context.botStudioDataStore.edit { prefs ->
            prefs[Keys.COMMAND_RULES_JSON] = json
        }
    }

    suspend fun toggleGuideStep(stepId: String) {
        context.botStudioDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_STEPS] ?: emptySet()
            prefs[Keys.COMPLETED_STEPS] = if (stepId in current) {
                current - stepId
            } else {
                current + stepId
            }
        }
    }

    companion object {
        fun defaultStarterRules(): List<BotCommandRule> = listOf(
            BotCommandRule(
                id = "starter_start",
                command = "start",
                description = "বট শুরু করুন ও স্বাগতম মেসেজ দেখুন",
                replyText = "হ্যালো! আমাদের Telegram বটে আপনাকে স্বাগতম। সাহায্যের জন্য /help লিখুন।"
            ),
            BotCommandRule(
                id = "starter_help",
                command = "help",
                description = "সকল কমান্ড ও ব্যবহারের নিয়ম",
                replyText = "উপলব্ধ কমান্ডসমূহ:\n/start - শুরু করুন\n/help - সাহায্য দেখুন"
            )
        )
    }
}
