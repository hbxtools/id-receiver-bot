package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WebhookInfoDto
import com.example.ui.theme.HeroOverlayDark
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class GuideStep(
    val id: String,
    val title: String,
    val desc: String,
    val commandToCopy: String? = null
)

private val botFatherSteps = listOf(
    GuideStep("step_1", "১. @BotFather ওপেন করুন", "Telegram অ্যাপে @BotFather সার্চ করে Start দিন।"),
    GuideStep("step_2", "২. নতুন বট তৈরি করুন", "চ্যাটে /newbot পাঠিয়ে বটের নাম ও ইউজারনেম (শেষে bot) দিন।", "/newbot"),
    GuideStep("step_3", "৩. HTTP API Token কপি করুন", "BotFather আপনাকে একটি টোকেন দেবে (123456:ABC...) — সেটি কপি করুন।"),
    GuideStep("step_4", "৪. এখানে পেস্ট করে কানেক্ট করুন", "উপরের বক্সে টোকেন বসিয়ে লাইভ কানেক্ট করুন এবং কোড ট্যাব থেকে বট কোড নিন।")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectScreen(
    state: BotStudioUiState,
    viewModel: BotStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showToken by remember { mutableStateOf(false) }

    val completedCount = botFatherSteps.count { it.id in state.completedGuideSteps }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bot_studio_hero_1796498132601),
                    contentDescription = stringResource(R.string.hero_banner_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(HeroOverlayDark.copy(alpha = 0.25f), HeroOverlayDark.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hero_badge),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.hero_title),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Connection Card
        item(key = "connect_card") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.connect_card_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        val isConnected = state.connectedBot != null
                        Surface(
                            color = if (isConnected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isConnected) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isConnected) R.string.status_connected else R.string.status_not_connected
                                    ),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    if (state.connectedBot != null) {
                        val bot = state.connectedBot
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${bot.firstName} (@${bot.username.orEmpty()})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${stringResource(R.string.bot_id_label)}: ${bot.id}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(
                                                stringResource(
                                                    if (bot.canJoinGroups == true) R.string.cap_groups_on
                                                    else R.string.cap_groups_off
                                                )
                                            )
                                        }
                                    )
                                    if (bot.supportsInlineQueries == true) {
                                        AssistChip(
                                            onClick = {},
                                            label = { Text(stringResource(R.string.cap_inline_on)) }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.setShowWebhookDialog(true) },
                                modifier = Modifier.weight(1f).testTag("webhook_settings_button")
                            ) {
                                Icon(Icons.Filled.Webhook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Webhook")
                            }
                            if (!bot.username.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/${bot.username}"))
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.btn_open_bot))
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.disconnectBot() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().testTag("disconnect_bot_button")
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_disconnect))
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.connect_card_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = state.tokenInput,
                            onValueChange = { viewModel.updateTokenInput(it) },
                            label = { Text(stringResource(R.string.token_label)) },
                            placeholder = { Text(stringResource(R.string.token_placeholder)) },
                            singleLine = true,
                            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                Row {
                                    IconButton(onClick = { showToken = !showToken }) {
                                        Icon(
                                            imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = stringResource(
                                                if (showToken) R.string.btn_hide_token else R.string.btn_show_token
                                            )
                                        )
                                    }
                                    IconButton(onClick = {
                                        clipboard.getText()?.text?.let { viewModel.updateTokenInput(it.trim()) }
                                    }) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentPaste,
                                            contentDescription = stringResource(R.string.btn_paste)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("bot_token_input")
                        )
                        Button(
                            onClick = { viewModel.connectBot() },
                            enabled = !state.isConnecting,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("connect_bot_button")
                        ) {
                            if (state.isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.btn_connecting))
                            } else {
                                Icon(Icons.Filled.Link, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.btn_connect_bot))
                            }
                        }
                    }
                }
            }
        }

        // @BotFather Setup Guide
        item(key = "guide_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.guide_section_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.guide_progress_fmt, completedCount, botFatherSteps.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { completedCount / botFatherSteps.size.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        items(botFatherSteps, key = { it.id }) { step ->
            val done = step.id in state.completedGuideSteps
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.toggleGuideStep(step.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(step.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = step.desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (step.commandToCopy != null) {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(step.commandToCopy))
                            viewModel.postSnackbar("ক্লিপবোর্ডে কপি হয়েছে")
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_command)
                            )
                        }
                    }
                }
            }
        }

        item(key = "open_botfather") {
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BotFather")))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.btn_open_botfather))
            }
        }
    }

    if (state.showWebhookDialog) {
        WebhookManagerDialog(
            info = state.webhookInfo,
            isBusy = state.isWebhookBusy,
            onSetWebhook = { viewModel.setWebhookUrl(it) },
            onDeleteWebhook = { viewModel.deleteWebhook() },
            onDismiss = { viewModel.setShowWebhookDialog(false) }
        )
    }
}

@Composable
private fun WebhookManagerDialog(
    info: WebhookInfoDto?,
    isBusy: Boolean,
    onSetWebhook: (String) -> Unit,
    onDeleteWebhook: () -> Unit,
    onDismiss: () -> Unit
) {
    var urlDraft by remember(info?.url) { mutableStateOf(info?.url.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.webhook_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (info?.url.isNullOrBlank()) {
                        stringResource(R.string.webhook_none)
                    } else {
                        "${stringResource(R.string.webhook_current_url)} ${info?.url}"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                if (info != null) {
                    Text(
                        text = stringResource(R.string.webhook_pending_fmt, info.pendingUpdateCount),
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (!info.lastErrorMessage.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.webhook_last_error_fmt, info.lastErrorMessage),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text(stringResource(R.string.field_webhook_url)) },
                    placeholder = { Text("https://script.google.com/macros/s/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSetWebhook(urlDraft) },
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.btn_set_webhook))
            }
        },
        dismissButton = {
            Row {
                if (!info?.url.isNullOrBlank()) {
                    TextButton(onClick = onDeleteWebhook, enabled = !isBusy) {
                        Text(stringResource(R.string.btn_delete_webhook), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_close))
                }
            }
        }
    )
}
