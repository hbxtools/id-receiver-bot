package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountSnapshot
import com.example.data.BotCodeGenerator
import com.example.data.BotCommandDto
import com.example.data.BotCommandRule
import com.example.data.BotPreferencesStore
import com.example.data.BotTemplateMode
import com.example.data.ChatBubbleKind
import com.example.data.CodeLanguage
import com.example.data.InlineBotAction
import com.example.data.ParseModeOption
import com.example.data.ReceiverBotConfig
import com.example.data.ReceiverBotStore
import com.example.data.SimChatMessage
import com.example.data.SpreadsheetParser
import com.example.data.StoredRecord
import com.example.data.SubmissionCategory
import com.example.data.SubmissionReport
import com.example.data.TelegramRepository
import com.example.data.TelegramUpdate
import com.example.data.TelegramUser
import com.example.data.WebhookInfoDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class StudioTab {
    BOT_PREVIEW,
    CONNECT,
    COMMANDS,
    CODE
}

data class BotStudioUiState(
    val activeTab: StudioTab = StudioTab.BOT_PREVIEW,
    val snackbarMessage: String? = null,

    // Interactive Receiver Bot Simulator state
    val receiverConfig: ReceiverBotConfig = ReceiverBotConfig(),
    val categories: List<SubmissionCategory> = ReceiverBotStore.defaultCategories(),
    val storedRecords: List<StoredRecord> = emptyList(),
    val reports: List<SubmissionReport> = emptyList(),
    val chatMessages: List<SimChatMessage> = emptyList(),
    val pendingCategory: SubmissionCategory? = null,
    val showReplyKeyboard: Boolean = true,
    val chatDraft: String = "",
    val showAdminSheet: Boolean = false,
    val showReportsSheet: Boolean = false,

    // Telegram Bot API connection state
    val tokenInput: String = "",
    val isConnecting: Boolean = false,
    val connectedBot: TelegramUser? = null,
    val completedGuideSteps: Set<String> = emptySet(),
    val webhookInfo: WebhookInfoDto? = null,
    val showWebhookDialog: Boolean = false,
    val isWebhookBusy: Boolean = false,

    // Commands & Inbox state
    val commandRules: List<BotCommandRule> = BotPreferencesStore.defaultStarterRules(),
    val isSyncingCommands: Boolean = false,
    val updates: List<TelegramUpdate> = emptyList(),
    val isFetchingUpdates: Boolean = false,
    val autoPollEnabled: Boolean = false,
    val sendChatId: String = "",
    val sendMessageText: String = "",
    val sendParseMode: ParseModeOption = ParseModeOption.PLAIN,
    val isSendingMessage: Boolean = false,

    // Code Export state
    val templateMode: BotTemplateMode = BotTemplateMode.RECEIVER_BOT,
    val codeLanguage: CodeLanguage = CodeLanguage.PYTHON,
    val maskTokenInCode: Boolean = true
) {
    val accountSnapshot: AccountSnapshot
        get() = AccountSnapshot(
            displayName = receiverConfig.userDisplayName,
            handle = receiverConfig.userHandle,
            userId = receiverConfig.userId,
            totalSubmittedRows = reports.sumOf { it.totalRows },
            totalAccepted = reports.sumOf { it.acceptedNew },
            totalDuplicates = reports.sumOf { it.duplicatesSkipped },
            totalInvalid = reports.sumOf { it.invalidSkipped },
            totalFiles = reports.size
        )

    val generatedCode: String
        get() = when (templateMode) {
            BotTemplateMode.RECEIVER_BOT -> BotCodeGenerator.generateReceiverBot(
                language = codeLanguage,
                config = receiverConfig,
                categories = categories,
                botUsername = connectedBot?.username,
                rawToken = tokenInput,
                maskToken = maskTokenInCode
            )
            BotTemplateMode.CUSTOM_COMMANDS -> BotCodeGenerator.generate(
                language = codeLanguage,
                rules = commandRules,
                botUsername = connectedBot?.username,
                rawToken = tokenInput,
                maskToken = maskTokenInCode
            )
        }

    val runSteps: List<String>
        get() = when (templateMode) {
            BotTemplateMode.RECEIVER_BOT -> BotCodeGenerator.receiverRunSteps(codeLanguage)
            BotTemplateMode.CUSTOM_COMMANDS -> BotCodeGenerator.runSteps(codeLanguage)
        }
}

class BotStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TelegramRepository()
    private val prefsStore = BotPreferencesStore(application.applicationContext, repository.moshi)
    private val receiverStore = ReceiverBotStore(application.applicationContext, repository.moshi)

    private val _uiState = MutableStateFlow(
        BotStudioUiState(chatMessages = initialWelcomeMessages())
    )
    val uiState: StateFlow<BotStudioUiState> = _uiState.asStateFlow()

    private var autoPollJob: Job? = null

    init {
        viewModelScope.launch {
            prefsStore.savedTokenFlow.collect { saved ->
                if (saved.isNotBlank() && _uiState.value.tokenInput.isBlank()) {
                    _uiState.update { it.copy(tokenInput = saved) }
                    verifyAndConnectBot(saved, silent = true)
                }
            }
        }
        viewModelScope.launch {
            prefsStore.commandRulesFlow.collect { rules ->
                _uiState.update { it.copy(commandRules = rules) }
            }
        }
        viewModelScope.launch {
            prefsStore.completedStepsFlow.collect { steps ->
                _uiState.update { it.copy(completedGuideSteps = steps) }
            }
        }
        viewModelScope.launch {
            receiverStore.configFlow.collect { config ->
                _uiState.update { it.copy(receiverConfig = config) }
            }
        }
        viewModelScope.launch {
            receiverStore.categoriesFlow.collect { cats ->
                _uiState.update { it.copy(categories = cats) }
            }
        }
        viewModelScope.launch {
            receiverStore.recordsFlow.collect { records ->
                _uiState.update { it.copy(storedRecords = records) }
            }
        }
        viewModelScope.launch {
            receiverStore.reportsFlow.collect { reports ->
                _uiState.update { it.copy(reports = reports) }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun postSnackbar(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // ---------- Interactive Receiver Bot Simulator ----------

    fun updateChatDraft(text: String) {
        _uiState.update { it.copy(chatDraft = text) }
    }

    fun toggleReplyKeyboard() {
        _uiState.update { it.copy(showReplyKeyboard = !it.showReplyKeyboard) }
    }

    fun setShowAdminSheet(show: Boolean) {
        _uiState.update { it.copy(showAdminSheet = show) }
    }

    fun setShowReportsSheet(show: Boolean) {
        _uiState.update { it.copy(showReportsSheet = show) }
    }

    fun clearChatHistory() {
        _uiState.update {
            it.copy(
                pendingCategory = null,
                chatMessages = initialWelcomeMessages()
            )
        }
    }

    fun onKeyboardSubmitFile() {
        appendOutgoing("ফাইল সাবমিট")
        val enabled = _uiState.value.categories.filter { it.isEnabled }
        if (enabled.isEmpty()) {
            appendBotMessage(
                SimChatMessage(
                    id = newId(),
                    isOutgoing = false,
                    kind = ChatBubbleKind.WARNING,
                    body = "এখন সাবমিশন বন্ধ — অ্যাডমিন কোনো ক্যাটাগরি চালু করেনি।"
                )
            )
            return
        }
        if (enabled.size == 1) {
            activateCategoryForUpload(enabled.first())
            return
        }
        val actions = enabled.map { cat ->
            InlineBotAction(id = newId(), label = cat.name, payload = "cat:${cat.id}")
        }
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.CATEGORY_PROMPT,
                title = "ক্যাটাগরি নির্বাচন করুন",
                body = "কোন ক্যাটাগরিতে Excel/CSV ফাইল সাবমিট করতে চান? নিচ থেকে বেছে নিন:",
                inlineActions = actions
            )
        )
    }

    fun onKeyboardMyAccount() {
        appendOutgoing("আমার একাউন্ট")
        val snap = _uiState.value.accountSnapshot
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.ACCOUNT_CARD,
                title = "আমার একাউন্ট",
                accountStats = snap
            )
        )
    }

    fun onKeyboardSupport() {
        appendOutgoing("সাপোর্ট")
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.TEXT,
                title = "সাপোর্ট",
                body = _uiState.value.receiverConfig.supportText
            )
        )
    }

    fun onKeyboardHelp() {
        appendOutgoing("হেল্প")
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.TEXT,
                title = "হেল্প ও নির্দেশিকা",
                body = _uiState.value.receiverConfig.helpText
            )
        )
    }

    fun onInlineActionClick(action: InlineBotAction) {
        when {
            action.payload.startsWith("cat:") -> {
                val catId = action.payload.removePrefix("cat:")
                val cat = _uiState.value.categories.firstOrNull { it.id == catId }
                if (cat == null || !cat.isEnabled) {
                    appendBotMessage(
                        SimChatMessage(
                            id = newId(),
                            isOutgoing = false,
                            kind = ChatBubbleKind.WARNING,
                            body = "এই ক্যাটাগরিটি এখন বন্ধ আছে।"
                        )
                    )
                } else {
                    activateCategoryForUpload(cat)
                }
            }
            action.payload == "cancel_upload" -> {
                cancelPendingUpload()
            }
            action.payload == "open_admin" -> {
                setShowAdminSheet(true)
            }
        }
    }

    private fun activateCategoryForUpload(category: SubmissionCategory) {
        _uiState.update { it.copy(pendingCategory = category) }
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.CATEGORY_PROMPT,
                title = "${category.name} সিলেক্ট হয়েছে",
                body = "এখন আপনার Excel (.xlsx) বা CSV/TXT ফাইল সংযুক্ত করুন।\n(${category.columnHint})\n\nঅথবা নিচের মেসেজ বক্সে সরাসরি কমা-সেপারেটেড লাইন লিখে পাঠাতে পারেন।",
                inlineActions = listOf(
                    InlineBotAction(id = newId(), label = "/cancel বাতিল", payload = "cancel_upload")
                )
            )
        )
    }

    fun cancelPendingUpload() {
        _uiState.update { it.copy(pendingCategory = null) }
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.TEXT,
                body = "সাবমিশন বাতিল করা হয়েছে। নিচের মেনু থেকে আবার শুরু করতে পারেন।"
            )
        )
    }

    fun sendChatDraft() {
        val raw = _uiState.value.chatDraft.trim()
        if (raw.isEmpty()) return
        _uiState.update { it.copy(chatDraft = "") }

        when (raw.lowercase()) {
            "/start" -> {
                appendOutgoing(raw)
                appendBotMessage(
                    SimChatMessage(
                        id = newId(),
                        isOutgoing = false,
                        title = _uiState.value.receiverConfig.botName,
                        body = "স্বাগতম! আপনার Excel/CSV ফাইল জমা দিতে ও ডুপ্লিকেট চেক করতে নিচের মেনু বাটন ব্যবহার করুন।"
                    )
                )
            }
            "/cancel" -> {
                appendOutgoing(raw)
                cancelPendingUpload()
            }
            "/submit" -> onKeyboardSubmitFile()
            "/account" -> onKeyboardMyAccount()
            "/support" -> onKeyboardSupport()
            "/help" -> onKeyboardHelp()
            "/admin" -> {
                appendOutgoing(raw)
                setShowAdminSheet(true)
            }
            else -> {
                if (raw.lowercase().startsWith("/search")) {
                    val query = raw.substringAfter(" ", "").trim()
                    appendOutgoing(raw)
                    handleSearchCommand(query)
                    return
                }
                val activeCat = _uiState.value.pendingCategory
                if (activeCat != null) {
                    processPastedLines(raw, activeCat)
                } else {
                    appendOutgoing(raw)
                    appendBotMessage(
                        SimChatMessage(
                            id = newId(),
                            isOutgoing = false,
                            body = "কমান্ডটি বোঝা যায়নি। ডেটা পাঠাতে “ফাইল সাবমিট” বাটনে ট্যাপ করুন, আইডি খুঁজতে `/search 101` লিখুন অথবা /help দেখুন।"
                        )
                    )
                }
            }
        }
    }

    fun submitPickedFile(uri: Uri) {
        val currentState = _uiState.value
        val activeCat = currentState.pendingCategory
            ?: currentState.categories.firstOrNull { it.isEnabled }

        if (activeCat == null) {
            appendBotMessage(
                SimChatMessage(
                    id = newId(),
                    isOutgoing = false,
                    kind = ChatBubbleKind.WARNING,
                    body = "এখন সাবমিশন বন্ধ — অ্যাডমিন কোনো ক্যাটাগরি চালু করেনি।"
                )
            )
            return
        }

        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            val parsedResult = withContext(Dispatchers.IO) {
                SpreadsheetParser.parseUri(resolver, uri)
            }
            parsedResult.onSuccess { parsed ->
                val sizeLabel = SpreadsheetParser.formatFileSize(parsed.fileSizeBytes)
                val extLabel = parsed.fileName.substringAfterLast('.', "FILE").uppercase()
                appendBotMessage(
                    SimChatMessage(
                        id = newId(),
                        isOutgoing = true,
                        kind = ChatBubbleKind.FILE_ATTACHMENT,
                        fileName = parsed.fileName,
                        fileSizeLabel = "$sizeLabel $extLabel"
                    )
                )
                finalizeDeduplication(
                    category = activeCat,
                    fileName = parsed.fileName,
                    fileSizeBytes = parsed.fileSizeBytes,
                    rows = parsed.rows
                )
            }.onFailure { err ->
                appendBotMessage(
                    SimChatMessage(
                        id = newId(),
                        isOutgoing = false,
                        kind = ChatBubbleKind.WARNING,
                        body = "ফাইল পড়া যায়নি: ${err.localizedMessage ?: "অসমর্থিত ফরম্যাট"}"
                    )
                )
            }
        }
    }

    private fun processPastedLines(rawText: String, category: SubmissionCategory) {
        val rows = SpreadsheetParser.parseRawTextLines(rawText)
        val previewName = "pasted_data_${rows.size}_rows.csv"
        appendOutgoing(rawText)
        viewModelScope.launch {
            finalizeDeduplication(
                category = category,
                fileName = previewName,
                fileSizeBytes = rawText.toByteArray(Charsets.UTF_8).size.toLong(),
                rows = rows
            )
        }
    }

    private suspend fun finalizeDeduplication(
        category: SubmissionCategory,
        fileName: String,
        fileSizeBytes: Long,
        rows: List<com.example.data.ParsedRow>
    ) {
        val existingKeys = _uiState.value.storedRecords.map { it.key }.toSet()
        val outcome = withContext(Dispatchers.Default) {
            SpreadsheetParser.deduplicate(rows, existingKeys, category.name)
        }
        val report = SubmissionReport(
            id = newId(),
            categoryName = category.name,
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            totalRows = outcome.totalRows,
            acceptedNew = outcome.acceptedCount,
            duplicatesSkipped = outcome.duplicateCount,
            invalidSkipped = outcome.invalidCount,
            timestamp = System.currentTimeMillis()
        )
        receiverStore.appendSubmission(outcome.newRecords, report)
        _uiState.update { it.copy(pendingCategory = null) }
        appendBotMessage(
            SimChatMessage(
                id = newId(),
                isOutgoing = false,
                kind = ChatBubbleKind.REPORT_CARD,
                title = "সাবমিশন রিপোর্ট",
                report = report
            )
        )
    }

    private fun handleSearchCommand(query: String) {
        if (query.isBlank()) {
            appendBotMessage(
                SimChatMessage(
                    id = newId(),
                    isOutgoing = false,
                    body = "ব্যবহার: /search <ID বা নাম>\nযেমন: /search 101"
                )
            )
            return
        }
        val matches = _uiState.value.storedRecords.filter { rec ->
            rec.key.contains(query, ignoreCase = true) ||
                rec.colB.contains(query, ignoreCase = true) ||
                rec.colC.contains(query, ignoreCase = true)
        }
        if (matches.isEmpty()) {
            appendBotMessage(
                SimChatMessage(
                    id = newId(),
                    isOutgoing = false,
                    title = "কোনো রেকর্ড পাওয়া যায়নি",
                    body = "“$query” নামে এখনো কোনো রেকর্ড সাবমিট করা হয়নি (অর্থাৎ এটি নতুন/ইউনিক)।"
                )
            )
        } else {
            val preview = matches.take(8).joinToString("\n") { rec ->
                val details = listOf(rec.colB, rec.colC).filter { it.isNotBlank() }.joinToString(" • ")
                if (details.isNotEmpty()) "• ${rec.key} — $details [${rec.categoryName}]"
                else "• ${rec.key} [${rec.categoryName}]"
            }
            val extra = if (matches.size > 8) "\n…আরও ${matches.size - 8} টি রেকর্ড রয়েছে।" else ""
            appendBotMessage(
                SimChatMessage(
                    id = newId(),
                    isOutgoing = false,
                    title = "পাওয়া গেছে: ${matches.size} টি রেকর্ড",
                    body = "$preview$extra"
                )
            )
        }
    }

    fun deleteStoredRecord(recordKey: String) {
        viewModelScope.launch {
            receiverStore.deleteRecord(recordKey)
            postSnackbar("“$recordKey” রেকর্ডটি মুছে ফেলা হয়েছে")
        }
    }

    fun exportUniqueCsvToUri(uri: Uri, categoryFilter: String? = null) {
        val all = _uiState.value.storedRecords
        val records = if (categoryFilter.isNullOrBlank()) all else all.filter { it.categoryName == categoryFilter }
        if (records.isEmpty()) {
            postSnackbar("এক্সপোর্ট করার মতো কোনো ইউনিক রেকর্ড নেই")
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = SpreadsheetParser.exportRecordsToCsv(records)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইল লেখা যায়নি")
                }
            }
            result.onSuccess {
                postSnackbar("${records.size} টি ইউনিক রেকর্ড এক্সপোর্ট হয়েছে!")
            }.onFailure { err ->
                postSnackbar(err.localizedMessage ?: "এক্সপোর্ট ব্যর্থ হয়েছে")
            }
        }
    }

    fun exportSampleTemplateToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val headerCsv = "ID,Title_or_Name,Note\n"
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(headerCsv.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইল লেখা যায়নি")
                }
            }
            result.onSuccess {
                postSnackbar("খালি CSV টেমপ্লেট সেভ হয়েছে!")
            }.onFailure { err ->
                postSnackbar(err.localizedMessage ?: "টেমপ্লেট সেভ করা যায়নি")
            }
        }
    }

    // ---------- Admin Panel Operations ----------

    fun toggleCategory(categoryId: String) {
        val updated = _uiState.value.categories.map { cat ->
            if (cat.id == categoryId) cat.copy(isEnabled = !cat.isEnabled) else cat
        }
        viewModelScope.launch { receiverStore.saveCategories(updated) }
    }

    fun addCategory(name: String, columnHint: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val hint = columnHint.trim().ifEmpty { "A=ID, B=নাম/টাইটেল, C=নোট" }
        val updated = _uiState.value.categories + SubmissionCategory(
            id = "cat_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            isEnabled = true,
            columnHint = hint
        )
        viewModelScope.launch { receiverStore.saveCategories(updated) }
    }

    fun deleteCategory(categoryId: String) {
        val updated = _uiState.value.categories.filterNot { it.id == categoryId }
        viewModelScope.launch { receiverStore.saveCategories(updated) }
    }

    fun saveReceiverConfig(config: ReceiverBotConfig) {
        viewModelScope.launch {
            receiverStore.saveConfig(config)
            postSnackbar("বট সেটিংস সেভ হয়েছে")
        }
    }

    fun resetAllSubmissions() {
        viewModelScope.launch {
            receiverStore.resetAllSubmissions()
            postSnackbar("সব সংরক্ষিত রেকর্ড ও রিপোর্ট রিসেট হয়েছে")
        }
    }

    // ---------- Telegram Bot API Operations ----------

    fun updateTokenInput(value: String) {
        _uiState.update { it.copy(tokenInput = value) }
    }

    fun connectBot() {
        val token = _uiState.value.tokenInput.trim()
        if (token.isEmpty()) {
            postSnackbar("দয়া করে আগে Bot Token দিন")
            return
        }
        if (!token.contains(":") || token.length < 20) {
            postSnackbar("টোকেনের ফরম্যাট সঠিক নয় (যেমন: 123456:ABC-DEF…)")
            return
        }
        verifyAndConnectBot(token, silent = false)
    }

    private fun verifyAndConnectBot(token: String, silent: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true) }
            val result = repository.getMe(token)
            result.onSuccess { botUser ->
                prefsStore.saveToken(token)
                _uiState.update { it.copy(connectedBot = botUser, isConnecting = false) }
                if (!silent) {
                    val handle = botUser.username ?: botUser.firstName
                    postSnackbar("@$handle সফলভাবে কানেক্ট হয়েছে!")
                }
                refreshWebhookInfo()
            }.onFailure { err ->
                _uiState.update { it.copy(isConnecting = false, connectedBot = null) }
                if (!silent) {
                    postSnackbar(err.message ?: "কানেক্ট করা যায়নি")
                }
            }
        }
    }

    fun disconnectBot() {
        stopAutoPoll()
        viewModelScope.launch {
            prefsStore.clearToken()
            _uiState.update {
                it.copy(
                    connectedBot = null,
                    tokenInput = "",
                    webhookInfo = null,
                    updates = emptyList(),
                    autoPollEnabled = false
                )
            }
            postSnackbar("বট ডিসকানেক্ট করা হয়েছে")
        }
    }

    fun toggleGuideStep(stepId: String) {
        viewModelScope.launch { prefsStore.toggleGuideStep(stepId) }
    }

    fun setShowWebhookDialog(show: Boolean) {
        _uiState.update { it.copy(showWebhookDialog = show) }
        if (show) refreshWebhookInfo()
    }

    fun refreshWebhookInfo() {
        val token = _uiState.value.tokenInput.trim()
        if (token.isEmpty()) return
        viewModelScope.launch {
            repository.getWebhookInfo(token).onSuccess { info ->
                _uiState.update { it.copy(webhookInfo = info) }
            }
        }
    }

    fun setWebhookUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://")) {
            postSnackbar("Webhook URL অবশ্যই https:// দিয়ে শুরু হতে হবে")
            return
        }
        val token = _uiState.value.tokenInput.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isWebhookBusy = true) }
            repository.setWebhook(token, clean).onSuccess {
                postSnackbar("Webhook আপডেট হয়েছে!")
                refreshWebhookInfo()
            }.onFailure { err ->
                postSnackbar(err.message ?: "Webhook সেট করা যায়নি")
            }
            _uiState.update { it.copy(isWebhookBusy = false) }
        }
    }

    fun deleteWebhook() {
        val token = _uiState.value.tokenInput.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isWebhookBusy = true) }
            repository.deleteWebhook(token).onSuccess {
                postSnackbar("Webhook মুছে ফেলা হয়েছে")
                refreshWebhookInfo()
            }.onFailure { err ->
                postSnackbar(err.message ?: "Webhook মোছা যায়নি")
            }
            _uiState.update { it.copy(isWebhookBusy = false) }
        }
    }

    fun saveCommandRule(rule: BotCommandRule) {
        val cleanCmd = rule.command.trim().removePrefix("/").lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
        if (cleanCmd.isEmpty()) return
        val normalized = rule.copy(command = cleanCmd)
        val current = _uiState.value.commandRules.toMutableList()
        val idx = current.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) current[idx] = normalized else current.add(normalized)
        viewModelScope.launch { prefsStore.saveCommandRules(current) }
    }

    fun deleteCommandRule(id: String) {
        val updated = _uiState.value.commandRules.filterNot { it.id == id }
        viewModelScope.launch { prefsStore.saveCommandRules(updated) }
    }

    fun syncCommandsToTelegram() {
        val token = _uiState.value.tokenInput.trim()
        if (_uiState.value.connectedBot == null) {
            postSnackbar("প্রথমে কানেক্ট ট্যাবে গিয়ে বট কানেক্ট করুন")
            return
        }
        val dtos = _uiState.value.commandRules.map {
            BotCommandDto(command = it.command, description = it.description.ifBlank { it.command })
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCommands = true) }
            repository.setMyCommands(token, dtos).onSuccess {
                postSnackbar("Telegram মেনুতে কমান্ড সিঙ্ক হয়েছে!")
            }.onFailure { err ->
                postSnackbar(err.message ?: "সিঙ্ক ব্যর্থ হয়েছে")
            }
            _uiState.update { it.copy(isSyncingCommands = false) }
        }
    }

    fun fetchCommandsFromTelegram() {
        val token = _uiState.value.tokenInput.trim()
        if (_uiState.value.connectedBot == null) {
            postSnackbar("প্রথমে কানেক্ট ট্যাবে গিয়ে বট কানেক্ট করুন")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCommands = true) }
            repository.getMyCommands(token).onSuccess { remote ->
                val existingByCmd = _uiState.value.commandRules.associateBy { it.command }
                val merged = remote.map { dto ->
                    existingByCmd[dto.command]?.copy(description = dto.description)
                        ?: BotCommandRule(
                            id = newId(),
                            command = dto.command,
                            description = dto.description,
                            replyText = "আপনি /${dto.command} কমান্ডটি চালিয়েছেন।"
                        )
                }
                prefsStore.saveCommandRules(merged)
                postSnackbar("Telegram থেকে ${merged.size} টি কমান্ড লোড হয়েছে")
            }.onFailure { err ->
                postSnackbar(err.message ?: "কমান্ড লোড করা যায়নি")
            }
            _uiState.update { it.copy(isSyncingCommands = false) }
        }
    }

    fun fetchUpdates() {
        val token = _uiState.value.tokenInput.trim()
        if (_uiState.value.connectedBot == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingUpdates = true) }
            repository.getUpdates(token).onSuccess { list ->
                _uiState.update { it.copy(updates = list.reversed()) }
            }.onFailure { err ->
                postSnackbar(err.message ?: "মেসেজ লোড করা যায়নি")
            }
            _uiState.update { it.copy(isFetchingUpdates = false) }
        }
    }

    fun toggleAutoPoll(enabled: Boolean) {
        _uiState.update { it.copy(autoPollEnabled = enabled) }
        if (enabled) {
            autoPollJob?.cancel()
            autoPollJob = viewModelScope.launch {
                while (true) {
                    fetchUpdates()
                    delay(5000L)
                }
            }
        } else {
            stopAutoPoll()
        }
    }

    private fun stopAutoPoll() {
        autoPollJob?.cancel()
        autoPollJob = null
    }

    fun updateSendChatId(id: String) = _uiState.update { it.copy(sendChatId = id) }
    fun updateSendMessageText(txt: String) = _uiState.update { it.copy(sendMessageText = txt) }
    fun updateSendParseMode(mode: ParseModeOption) = _uiState.update { it.copy(sendParseMode = mode) }

    fun sendTelegramMessage() {
        val state = _uiState.value
        if (state.connectedBot == null) {
            postSnackbar("প্রথমে বট কানেক্ট করুন")
            return
        }
        if (state.sendChatId.isBlank() || state.sendMessageText.isBlank()) {
            postSnackbar("Chat ID এবং মেসেজ দুটোই লিখুন")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMessage = true) }
            repository.sendMessage(
                token = state.tokenInput,
                chatId = state.sendChatId,
                text = state.sendMessageText,
                parseMode = state.sendParseMode.apiValue
            ).onSuccess {
                _uiState.update { it.copy(sendMessageText = "") }
                postSnackbar("মেসেজ সফলভাবে পাঠানো হয়েছে!")
            }.onFailure { err ->
                postSnackbar(err.message ?: "মেসেজ পাঠানো যায়নি")
            }
            _uiState.update { it.copy(isSendingMessage = false) }
        }
    }

    // ---------- Code Export Controls ----------

    fun selectTemplateMode(mode: BotTemplateMode) = _uiState.update { it.copy(templateMode = mode) }
    fun selectCodeLanguage(lang: CodeLanguage) = _uiState.update { it.copy(codeLanguage = lang) }
    fun toggleMaskToken(mask: Boolean) = _uiState.update { it.copy(maskTokenInCode = mask) }

    // ---------- Helpers ----------

    private fun appendOutgoing(text: String) {
        appendBotMessage(SimChatMessage(id = newId(), isOutgoing = true, body = text))
    }

    private fun appendBotMessage(msg: SimChatMessage) {
        _uiState.update { it.copy(chatMessages = it.chatMessages + msg) }
    }

    private fun newId(): String = UUID.randomUUID().toString()

    private fun initialWelcomeMessages(): List<SimChatMessage> = listOf(
        SimChatMessage(
            id = "welcome_1",
            isOutgoing = false,
            title = "স্বাগতম! ফাইল রিসিভার বট প্রস্তুত",
            body = "নিচের “ফাইল সাবমিট” বাটনে ট্যাপ করে আপনার নিজের Excel (.xlsx) বা CSV ফাইল আপলোড করুন। বট স্বয়ংক্রিয়ভাবে নতুন রো ও ডুপ্লিকেট আলাদা করে রিপোর্ট দেখাবে।\n\nক্যাটাগরি চালু/বন্ধ করতে “অ্যাডমিন প্যানেল” ব্যবহার করুন।"
        )
    )

    override fun onCleared() {
        super.onCleared()
        stopAutoPoll()
    }
}
