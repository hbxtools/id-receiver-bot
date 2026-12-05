package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatBubbleKind
import com.example.data.InlineBotAction
import com.example.data.ReceiverBotConfig
import com.example.data.SimChatMessage
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.data.StoredRecord
import com.example.data.SubmissionCategory
import com.example.data.SubmissionReport
import com.example.ui.theme.ChatCanvasDark
import com.example.ui.theme.ChatCanvasLight
import com.example.ui.theme.ChatDangerRed
import com.example.ui.theme.ChatIncomingBubble
import com.example.ui.theme.ChatIncomingBubbleBorder
import com.example.ui.theme.ChatInfoSky
import com.example.ui.theme.ChatInlineButtonBg
import com.example.ui.theme.ChatInlineButtonDarkBg
import com.example.ui.theme.ChatInputBarBg
import com.example.ui.theme.ChatOutgoingBubble
import com.example.ui.theme.ChatOutgoingText
import com.example.ui.theme.ChatOutgoingTimestamp
import com.example.ui.theme.ChatPatternDark
import com.example.ui.theme.ChatPatternLight
import com.example.ui.theme.ChatReplyKeyBg
import com.example.ui.theme.ChatReplyKeyBorder
import com.example.ui.theme.ChatReplyKeyboardBg
import com.example.ui.theme.ChatSuccessGreen
import com.example.ui.theme.ChatTimestampColor
import com.example.ui.theme.ChatTopBarBg
import com.example.ui.theme.ChatWarningAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BotSimulatorScreen(
    state: BotStudioUiState,
    onPickFile: () -> Unit,
    onExportCsv: (String?) -> Unit,
    onExportTemplate: () -> Unit,
    viewModel: BotStudioViewModel,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.US) }
    val dateFormat = remember { SimpleDateFormat("MMMM d", Locale.US) }

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    val canvasBg = if (isDark) ChatCanvasDark else ChatCanvasLight
    val patternColor = if (isDark) ChatPatternDark else ChatPatternLight

    Column(modifier = modifier.fillMaxSize().background(canvasBg)) {
        // Floating Telegram-inspired Bot Top Bar
        BotChatHeader(
            botName = state.receiverConfig.botName,
            activeCategoryCount = state.categories.count { it.isEnabled },
            onOpenAdmin = { viewModel.setShowAdminSheet(true) },
            onClearChat = { viewModel.clearChatHistory() }
        )

        // Chat feed with subtle geometric doodle pattern
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ChatDoodlePattern(
                color = patternColor,
                modifier = Modifier.fillMaxSize()
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "date_chip") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = ChatTopBarBg.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = dateFormat.format(Date()),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(state.chatMessages, key = { it.id }) { msg ->
                    ChatBubbleRow(
                        message = msg,
                        timeText = timeFormat.format(Date(msg.timestamp)),
                        isDark = isDark,
                        onInlineAction = { viewModel.onInlineActionClick(it) },
                        onCopyReport = { report ->
                            val text = buildString {
                                appendLine("📥 সাবমিশন রিপোর্ট")
                                appendLine("━━━━━━━━━━━━━━")
                                appendLine("📁 ক্যাটাগরি: ${report.categoryName}")
                                appendLine("📄 ফাইল: ${report.fileName}")
                                appendLine("📊 মোট রো: ${report.totalRows}")
                                appendLine("✅ গৃহীত (নতুন): ${report.acceptedNew}")
                                appendLine("♻️ ডুপ্লিকেট (বাদ): ${report.duplicatesSkipped}")
                                if (report.invalidSkipped > 0) {
                                    appendLine("⚠️ খালি/ত্রুটি (বাদ): ${report.invalidSkipped}")
                                }
                            }.trim()
                            clipboard.setText(AnnotatedString(text))
                            viewModel.postSnackbar("রিপোর্ট ক্লিপবোর্ডে কপি হয়েছে")
                        }
                    )
                }
            }
        }

        // Pending category upload banner
        AnimatedVisibility(visible = state.pendingCategory != null) {
            state.pendingCategory?.let { cat ->
                Surface(
                    color = ChatTopBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = ChatSuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${cat.name} — ফাইল সিলেক্ট করুন",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = ChatSuccessGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .testTag("banner_pick_file_button")
                                .clickable { onPickFile() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = null,
                                    tint = ChatSuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "ফাইল",
                                    color = ChatSuccessGreen,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Telegram-style pill input bar
        ChatInputBar(
            draft = state.chatDraft,
            showReplyKeyboard = state.showReplyKeyboard,
            onDraftChange = { viewModel.updateChatDraft(it) },
            onToggleKeyboard = { viewModel.toggleReplyKeyboard() },
            onAttachFile = onPickFile,
            onSend = { viewModel.sendChatDraft() }
        )

        // Reply keyboard menu matching screenshot ergonomics (safe general-purpose buttons)
        AnimatedVisibility(
            visible = state.showReplyKeyboard,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            BotReplyKeyboard(
                onSubmitFile = { viewModel.onKeyboardSubmitFile() },
                onMyAccount = { viewModel.onKeyboardMyAccount() },
                onAdminPanel = { viewModel.setShowAdminSheet(true) },
                onReports = { viewModel.setShowReportsSheet(true) },
                onSupport = { viewModel.onKeyboardSupport() },
                onHelp = { viewModel.onKeyboardHelp() }
            )
        }
    }

    if (state.showAdminSheet) {
        AdminControlSheet(
            config = state.receiverConfig,
            categories = state.categories,
            onDismiss = { viewModel.setShowAdminSheet(false) },
            onToggleCategory = { viewModel.toggleCategory(it) },
            onAddCategory = { name, hint -> viewModel.addCategory(name, hint) },
            onDeleteCategory = { viewModel.deleteCategory(it) },
            onSaveConfig = { viewModel.saveReceiverConfig(it) },
            onResetRecords = { viewModel.resetAllSubmissions() }
        )
    }

    if (state.showReportsSheet) {
        ReportsHistorySheet(
            reports = state.reports,
            records = state.storedRecords,
            categories = state.categories,
            onExportCsv = onExportCsv,
            onExportTemplate = onExportTemplate,
            onDeleteRecord = { viewModel.deleteStoredRecord(it) },
            onDismiss = { viewModel.setShowReportsSheet(false) }
        )
    }
}

@Composable
private fun BotChatHeader(
    botName: String,
    activeCategoryCount: Int,
    onOpenAdmin: () -> Unit,
    onClearChat: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = ChatTopBarBg,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, ChatIncomingBubbleBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_1796498131790),
                    contentDescription = stringResource(R.string.cd_bot_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ChatInfoSky.copy(alpha = 0.6f), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = botName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (activeCategoryCount > 0) {
                            "bot • $activeCategoryCount ক্যাটাগরি চালু"
                        } else {
                            "bot • সাবমিশন বন্ধ"
                        },
                        color = if (activeCategoryCount > 0) ChatSuccessGreen else ChatWarningAmber,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Surface(
            color = ChatTopBarBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, ChatIncomingBubbleBorder)
        ) {
            IconButton(
                onClick = onOpenAdmin,
                modifier = Modifier.size(48.dp).testTag("header_admin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = stringResource(R.string.cd_open_admin),
                    tint = ChatInfoSky
                )
            }
        }

        Surface(
            color = ChatTopBarBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, ChatIncomingBubbleBorder)
        ) {
            IconButton(
                onClick = onClearChat,
                modifier = Modifier.size(48.dp).testTag("header_clear_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = stringResource(R.string.cd_clear_chat),
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ChatDoodlePattern(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val step = 76.dp.toPx()
        var y = step / 2f
        var row = 0
        while (y < size.height + step) {
            var x = if (row % 2 == 0) step / 2f else 0f
            while (x < size.width + step) {
                drawCircle(
                    color = color.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = color.copy(alpha = 0.22f),
                    radius = 4.dp.toPx(),
                    center = Offset(x + 26.dp.toPx(), y + 18.dp.toPx())
                )
                x += step
            }
            y += step
            row++
        }
    }
}

@Composable
private fun ChatBubbleRow(
    message: SimChatMessage,
    timeText: String,
    isDark: Boolean,
    onInlineAction: (InlineBotAction) -> Unit,
    onCopyReport: (SubmissionReport) -> Unit
) {
    val alignment = if (message.isOutgoing) Alignment.End else Alignment.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        val bubbleShape = if (message.isOutgoing) {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
        } else {
            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
        }

        val bgColor = if (message.isOutgoing) ChatOutgoingBubble else ChatIncomingBubble
        val border = if (message.isOutgoing) null else BorderStroke(1.dp, ChatIncomingBubbleBorder)

        Surface(
            color = bgColor,
            shape = bubbleShape,
            border = border,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                when (message.kind) {
                    ChatBubbleKind.FILE_ATTACHMENT -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = ChatOutgoingBubble,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = message.fileName.orEmpty(),
                                    color = ChatOutgoingText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = message.fileSizeLabel.orEmpty(),
                                    color = ChatOutgoingTimestamp,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    ChatBubbleKind.WARNING -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = ChatWarningAmber,
                                modifier = Modifier.size(19.dp).padding(top = 2.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = message.body,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    ChatBubbleKind.ACCOUNT_CARD -> {
                        val stats = message.accountStats
                        if (stats != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = null,
                                    tint = ChatInfoSky,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = message.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            Text(
                                text = "${stats.displayName}  |  @${stats.handle}",
                                color = ChatInfoSky,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ID: ${stats.userId}  •  মোট ফাইল: ${stats.totalFiles}",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            StatLine(Icons.Filled.UploadFile, ChatInfoSky, "মোট সাবমিট: ${stats.totalSubmittedRows}")
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatLine(Icons.Filled.CheckCircle, ChatSuccessGreen, "গৃহীত: ${stats.totalAccepted}")
                                StatLine(Icons.Filled.Recycling, ChatWarningAmber, "ডুপ্লিকেট: ${stats.totalDuplicates}")
                            }
                            if (stats.totalInvalid > 0) {
                                Spacer(Modifier.height(4.dp))
                                StatLine(Icons.Filled.WarningAmber, ChatDangerRed, "খালি/ত্রুটিপূর্ণ: ${stats.totalInvalid}")
                            }
                        }
                    }

                    ChatBubbleKind.REPORT_CARD -> {
                        val rep = message.report
                        if (rep != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = null,
                                        tint = ChatInfoSky,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = message.title,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyReport(rep) },
                                    modifier = Modifier.size(32.dp).testTag("copy_report_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "রিপোর্ট কপি করুন",
                                        tint = ChatInfoSky,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            StatLine(Icons.Filled.Folder, Color.White, "ক্যাটাগরি: ${rep.categoryName}")
                            Spacer(Modifier.height(3.dp))
                            StatLine(Icons.Filled.Description, ChatInfoSky, "মোট রো: ${rep.totalRows}")
                            Spacer(Modifier.height(3.dp))
                            StatLine(Icons.Filled.CheckCircle, ChatSuccessGreen, "গৃহীত (নতুন): ${rep.acceptedNew}")
                            Spacer(Modifier.height(3.dp))
                            StatLine(Icons.Filled.Recycling, ChatWarningAmber, "ডুপ্লিকেট (বাদ): ${rep.duplicatesSkipped}")
                            if (rep.invalidSkipped > 0) {
                                Spacer(Modifier.height(3.dp))
                                StatLine(Icons.Filled.WarningAmber, ChatDangerRed, "খালি/ত্রুটি (বাদ): ${rep.invalidSkipped}")
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    ChatBubbleKind.CATEGORY_PROMPT, ChatBubbleKind.TEXT -> {
                        if (message.title.isNotBlank()) {
                            Text(
                                text = message.title,
                                color = if (message.isOutgoing) ChatOutgoingText else ChatSuccessGreen,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = message.body,
                            color = if (message.isOutgoing) ChatOutgoingText else Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeText,
                        color = if (message.isOutgoing) ChatOutgoingTimestamp else ChatTimestampColor,
                        fontSize = 11.sp
                    )
                    if (message.isOutgoing) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = null,
                            tint = ChatOutgoingTimestamp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Inline keyboard buttons directly underneath bot bubble (just like Telegram)
        if (!message.isOutgoing && message.inlineActions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            val btnBg = if (isDark) ChatInlineButtonDarkBg else ChatInlineButtonBg
            Column(
                modifier = Modifier.widthIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.inlineActions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { action ->
                            Surface(
                                color = btnBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("inline_action_${action.payload}")
                                    .clickable { onInlineAction(action) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = action.label,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ChatInputBar(
    draft: String,
    showReplyKeyboard: Boolean,
    onDraftChange: (String) -> Unit,
    onToggleKeyboard: () -> Unit,
    onAttachFile: () -> Unit,
    onSend: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChatReplyKeyboardBg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Surface(
            color = ChatInputBarBg,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, ChatReplyKeyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleKeyboard,
                    modifier = Modifier.size(44.dp).testTag("toggle_reply_keyboard_button")
                ) {
                    Icon(
                        imageVector = if (showReplyKeyboard) Icons.Filled.Keyboard else Icons.Filled.GridView,
                        contentDescription = stringResource(R.string.cd_toggle_keyboard),
                        tint = ChatInfoSky
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            color = ChatTimestampColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        cursorBrush = SolidColor(ChatInfoSky),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("chat_draft_input")
                    )
                }

                IconButton(
                    onClick = onAttachFile,
                    modifier = Modifier.size(44.dp).testTag("attach_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = stringResource(R.string.cd_attach_file),
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    color = if (draft.isNotBlank()) ChatInfoSky else ChatReplyKeyBg,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("send_chat_button")
                        .clickable { onSend() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_chat),
                            tint = if (draft.isNotBlank()) Color.Black else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BotReplyKeyboard(
    onSubmitFile: () -> Unit,
    onMyAccount: () -> Unit,
    onAdminPanel: () -> Unit,
    onReports: () -> Unit,
    onSupport: () -> Unit,
    onHelp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChatReplyKeyboardBg)
            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReplyKeyButton(
            label = stringResource(R.string.kb_submit_file),
            icon = Icons.Filled.UploadFile,
            iconTint = ChatInfoSky,
            onClick = onSubmitFile,
            modifier = Modifier.fillMaxWidth().testTag("kb_submit_file")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReplyKeyButton(
                label = stringResource(R.string.kb_my_account),
                icon = Icons.Filled.Person,
                iconTint = ChatSuccessGreen,
                onClick = onMyAccount,
                modifier = Modifier.weight(1f).testTag("kb_my_account")
            )
            ReplyKeyButton(
                label = stringResource(R.string.kb_admin_panel),
                icon = Icons.Filled.AdminPanelSettings,
                iconTint = ChatWarningAmber,
                onClick = onAdminPanel,
                modifier = Modifier.weight(1f).testTag("kb_admin_panel")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReplyKeyButton(
                label = stringResource(R.string.kb_reports),
                icon = Icons.Filled.History,
                iconTint = ChatInfoSky,
                onClick = onReports,
                modifier = Modifier.weight(1f).testTag("kb_reports")
            )
            ReplyKeyButton(
                label = stringResource(R.string.kb_support),
                icon = Icons.Filled.SupportAgent,
                iconTint = ChatDangerRed,
                onClick = onSupport,
                modifier = Modifier.weight(1f).testTag("kb_support")
            )
        }
        ReplyKeyButton(
            label = stringResource(R.string.kb_help),
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            iconTint = Color.White,
            onClick = onHelp,
            modifier = Modifier.fillMaxWidth().testTag("kb_help")
        )
    }
}

@Composable
private fun ReplyKeyButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ChatReplyKeyBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ChatReplyKeyBorder),
        modifier = modifier
            .height(48.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminControlSheet(
    config: ReceiverBotConfig,
    categories: List<SubmissionCategory>,
    onDismiss: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveConfig: (ReceiverBotConfig) -> Unit,
    onResetRecords: () -> Unit
) {
    var newCatName by remember { mutableStateOf("") }
    var botName by remember(config) { mutableStateOf(config.botName) }
    var userName by remember(config) { mutableStateOf(config.userDisplayName) }
    var userHandle by remember(config) { mutableStateOf(config.userHandle) }
    var supportText by remember(config) { mutableStateOf(config.supportText) }
    var helpText by remember(config) { mutableStateOf(config.helpText) }
    var confirmReset by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.admin_title),
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = stringResource(R.string.admin_categories_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.admin_categories_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            categories.forEach { cat ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = cat.columnHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = cat.isEnabled,
                            onCheckedChange = { onToggleCategory(cat.id) },
                            modifier = Modifier.testTag("toggle_cat_${cat.id}")
                        )
                        IconButton(onClick = { onDeleteCategory(cat.id) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.btn_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    placeholder = { Text(stringResource(R.string.admin_add_category_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_new_category_input")
                )
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName, "A=ID, B=নাম/টাইটেল, C=নোট")
                            newCatName = ""
                        }
                    },
                    modifier = Modifier.height(52.dp).testTag("admin_add_category_button")
                ) {
                    Text(stringResource(R.string.admin_add_btn))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = stringResource(R.string.admin_bot_settings),
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = botName,
                onValueChange = { botName = it },
                label = { Text(stringResource(R.string.admin_bot_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text(stringResource(R.string.admin_user_name_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = userHandle,
                    onValueChange = { userHandle = it },
                    label = { Text(stringResource(R.string.admin_user_handle_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = supportText,
                onValueChange = { supportText = it },
                label = { Text(stringResource(R.string.admin_support_label)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = helpText,
                onValueChange = { helpText = it },
                label = { Text(stringResource(R.string.admin_help_label)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("admin_reset_button")
                ) {
                    Text("রিসেট")
                }
                Button(
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                botName = botName.trim().ifEmpty { config.botName },
                                userDisplayName = userName.trim().ifEmpty { config.userDisplayName },
                                userHandle = userHandle.trim().removePrefix("@").ifEmpty { config.userHandle },
                                supportText = supportText.trim().ifEmpty { config.supportText },
                                helpText = helpText.trim().ifEmpty { config.helpText }
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.5f).testTag("admin_save_button")
                ) {
                    Text(stringResource(R.string.btn_save))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.admin_reset_records)) },
            text = { Text("সংরক্ষিত সব ইউনিক রেকর্ড ও সাবমিশন রিপোর্ট মুছে ফেলা হবে। নিশ্চিত?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetRecords()
                }) {
                    Text("হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportsHistorySheet(
    reports: List<SubmissionReport>,
    records: List<StoredRecord>,
    categories: List<SubmissionCategory>,
    onExportCsv: (String?) -> Unit,
    onExportTemplate: () -> Unit,
    onDeleteRecord: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dtFormat = remember { SimpleDateFormat("dd MMM, h:mm a", Locale.US) }
    var sheetTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filteredRecords = remember(records, searchQuery, selectedCategory) {
        records.filter { rec ->
            val catOk = selectedCategory == null || rec.categoryName == selectedCategory
            val q = searchQuery.trim()
            val qOk = q.isEmpty() ||
                rec.key.contains(q, ignoreCase = true) ||
                rec.colB.contains(q, ignoreCase = true) ||
                rec.colC.contains(q, ignoreCase = true)
            catOk && qOk
        }.reversed()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.reports_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${records.size} ইউনিক",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = sheetTab == 0,
                    onClick = { sheetTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("রিপোর্ট (${reports.size})")
                }
                SegmentedButton(
                    selected = sheetTab == 1,
                    onClick = { sheetTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("রেকর্ড (${records.size})")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onExportCsv(selectedCategory) },
                    enabled = filteredRecords.isNotEmpty() || (sheetTab == 0 && records.isNotEmpty()),
                    modifier = Modifier.weight(1.3f).testTag("export_unique_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedCategory == null) "CSV এক্সপোর্ট" else "ফিল্টার CSV")
                }
                OutlinedButton(
                    onClick = onExportTemplate,
                    modifier = Modifier.weight(1f).testTag("export_template_csv_button")
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("টেমপ্লেট")
                }
            }

            if (sheetTab == 0) {
                if (reports.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.reports_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(reports, key = { it.id }) { rep ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = rep.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = dtFormat.format(Date(rep.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "ক্যাটাগরি: ${rep.categoryName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "মোট: ${rep.totalRows}  •  গৃহীত: ${rep.acceptedNew}  •  ডুপ্লিকেট: ${rep.duplicatesSkipped}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ID, নাম বা নোট খুঁজুন…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("records_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("সব") }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat.name) null else cat.name
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }

                if (filteredRecords.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (records.isEmpty()) "কোনো সংরক্ষিত রেকর্ড নেই।" else "খোঁজা অনুযায়ী কোনো রেকর্ড পাওয়া যায়নি।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.height(270.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredRecords, key = { "${it.key}_${it.submittedAt}" }) { rec ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rec.key,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = JetBrainsMonoFontFamily
                                        )
                                        val extra = listOf(rec.colB, rec.colC).filter { it.isNotBlank() }.joinToString(" • ")
                                        if (extra.isNotEmpty()) {
                                            Text(
                                                text = extra,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = rec.categoryName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRecord(rec.key) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.btn_delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
