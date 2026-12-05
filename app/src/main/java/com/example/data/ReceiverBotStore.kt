package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.receiverBotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "receiver_bot_store"
)

class ReceiverBotStore(
    private val context: Context,
    moshi: Moshi
) {
    private val configAdapter = moshi.adapter(ReceiverBotConfig::class.java)
    private val categoryListAdapter = moshi.adapter<List<SubmissionCategory>>(
        Types.newParameterizedType(List::class.java, SubmissionCategory::class.java)
    )
    private val recordListAdapter = moshi.adapter<List<StoredRecord>>(
        Types.newParameterizedType(List::class.java, StoredRecord::class.java)
    )
    private val reportListAdapter = moshi.adapter<List<SubmissionReport>>(
        Types.newParameterizedType(List::class.java, SubmissionReport::class.java)
    )

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("receiver_config_json")
        val CATEGORIES_JSON = stringPreferencesKey("receiver_categories_json")
        val RECORDS_JSON = stringPreferencesKey("receiver_records_json")
        val REPORTS_JSON = stringPreferencesKey("receiver_reports_json")
    }

    val configFlow: Flow<ReceiverBotConfig> = context.receiverBotDataStore.data.map { prefs ->
        val raw = prefs[Keys.CONFIG_JSON]
        if (raw.isNullOrBlank()) ReceiverBotConfig()
        else runCatching { configAdapter.fromJson(raw) }.getOrNull() ?: ReceiverBotConfig()
    }

    val categoriesFlow: Flow<List<SubmissionCategory>> = context.receiverBotDataStore.data.map { prefs ->
        val raw = prefs[Keys.CATEGORIES_JSON]
        if (raw.isNullOrBlank()) defaultCategories()
        else runCatching { categoryListAdapter.fromJson(raw) }.getOrNull() ?: defaultCategories()
    }

    val recordsFlow: Flow<List<StoredRecord>> = context.receiverBotDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECORDS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { recordListAdapter.fromJson(raw) }.getOrNull() ?: emptyList()
    }

    val reportsFlow: Flow<List<SubmissionReport>> = context.receiverBotDataStore.data.map { prefs ->
        val raw = prefs[Keys.REPORTS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { reportListAdapter.fromJson(raw) }.getOrNull() ?: emptyList()
    }

    suspend fun saveConfig(config: ReceiverBotConfig) {
        context.receiverBotDataStore.edit { prefs ->
            prefs[Keys.CONFIG_JSON] = configAdapter.toJson(config)
        }
    }

    suspend fun saveCategories(categories: List<SubmissionCategory>) {
        context.receiverBotDataStore.edit { prefs ->
            prefs[Keys.CATEGORIES_JSON] = categoryListAdapter.toJson(categories)
        }
    }

    suspend fun appendSubmission(newRecords: List<StoredRecord>, report: SubmissionReport) {
        context.receiverBotDataStore.edit { prefs ->
            val currentRecords = prefs[Keys.RECORDS_JSON]
                ?.let { runCatching { recordListAdapter.fromJson(it) }.getOrNull() }
                ?: emptyList()
            val updatedRecords = (currentRecords + newRecords).takeLast(5000)
            prefs[Keys.RECORDS_JSON] = recordListAdapter.toJson(updatedRecords)

            val currentReports = prefs[Keys.REPORTS_JSON]
                ?.let { runCatching { reportListAdapter.fromJson(it) }.getOrNull() }
                ?: emptyList()
            val updatedReports = (listOf(report) + currentReports).take(100)
            prefs[Keys.REPORTS_JSON] = reportListAdapter.toJson(updatedReports)
        }
    }

    suspend fun deleteRecord(recordKey: String) {
        context.receiverBotDataStore.edit { prefs ->
            val currentRecords = prefs[Keys.RECORDS_JSON]
                ?.let { runCatching { recordListAdapter.fromJson(it) }.getOrNull() }
                ?: emptyList()
            val updated = currentRecords.filterNot { it.key.equals(recordKey, ignoreCase = true) }
            prefs[Keys.RECORDS_JSON] = recordListAdapter.toJson(updated)
        }
    }

    suspend fun resetAllSubmissions() {
        context.receiverBotDataStore.edit { prefs ->
            prefs.remove(Keys.RECORDS_JSON)
            prefs.remove(Keys.REPORTS_JSON)
        }
    }

    companion object {
        fun defaultCategories(): List<SubmissionCategory> = listOf(
            SubmissionCategory(
                id = "cat_general",
                name = "ডেটা রেকর্ড শিট",
                isEnabled = true,
                columnHint = "A=ID, B=নাম/টাইটেল, C=নোট"
            ),
            SubmissionCategory(
                id = "cat_inventory",
                name = "ইনভেন্টরি লিস্ট",
                isEnabled = true,
                columnHint = "A=SKU/Code, B=পণ্যের নাম, C=পরিমাণ"
            ),
            SubmissionCategory(
                id = "cat_tasks",
                name = "দৈনিক টাস্ক রিপোর্ট",
                isEnabled = false,
                columnHint = "A=Task ID, B=কাজের নাম, C=স্ট্যাটাস"
            )
        )
    }
}
