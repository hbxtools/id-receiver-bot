package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SubmissionCategory(
    val id: String,
    val name: String,
    val isEnabled: Boolean = true,
    val columnHint: String = "A=ID, B=নাম/টাইটেল, C=নোট"
)

@JsonClass(generateAdapter = true)
data class StoredRecord(
    val key: String,
    val colB: String,
    val colC: String,
    val categoryName: String,
    val submittedAt: Long
)

@JsonClass(generateAdapter = true)
data class SubmissionReport(
    val id: String,
    val categoryName: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val totalRows: Int,
    val acceptedNew: Int,
    val duplicatesSkipped: Int,
    val invalidSkipped: Int,
    val timestamp: Long
)

@JsonClass(generateAdapter = true)
data class ReceiverBotConfig(
    val botName: String = "DATA RECEIVER BOT",
    val userDisplayName: String = "আমার প্রোফাইল",
    val userHandle: String = "my_workspace",
    val userId: String = "100482910",
    val supportText: String = "যেকোনো সমস্যা বা সাহায্যের জন্য অ্যাডমিনের সাথে যোগাযোগ করুন।\nইমেইল: support@example.com",
    val helpText: String = "ব্যবহারের নিয়ম:\n১. “ফাইল সাবমিট” বাটনে ট্যাপ করুন।\n২. চালু থাকা ক্যাটাগরি সিলেক্ট করুন।\n৩. আপনার Excel (.xlsx), CSV (.csv) বা TXT ফাইল পাঠান (A=ID, B=নাম/টাইটেল, C=নোট)।\n৪. বট স্বয়ংক্রিয়ভাবে নতুন রো ও ডুপ্লিকেট আলাদা করে রিপোর্ট দেবে।\n\nএছাড়া চ্যাট বক্সে সরাসরি কমা-সেপারেটেড লাইন লিখেও টেস্ট করতে পারবেন।"
)

enum class BotTemplateMode(val title: String) {
    RECEIVER_BOT("ফাইল রিসিভার বট"),
    CUSTOM_COMMANDS("কাস্টম কমান্ড বট")
}

data class InlineBotAction(
    val id: String,
    val label: String,
    val payload: String
)

enum class ChatBubbleKind {
    TEXT,
    ACCOUNT_CARD,
    REPORT_CARD,
    FILE_ATTACHMENT,
    WARNING,
    CATEGORY_PROMPT
}

data class SimChatMessage(
    val id: String,
    val isOutgoing: Boolean,
    val kind: ChatBubbleKind = ChatBubbleKind.TEXT,
    val title: String = "",
    val body: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val inlineActions: List<InlineBotAction> = emptyList(),
    val report: SubmissionReport? = null,
    val fileName: String? = null,
    val fileSizeLabel: String? = null,
    val accountStats: AccountSnapshot? = null
)

data class AccountSnapshot(
    val displayName: String,
    val handle: String,
    val userId: String,
    val totalSubmittedRows: Int,
    val totalAccepted: Int,
    val totalDuplicates: Int,
    val totalInvalid: Int,
    val totalFiles: Int
)
