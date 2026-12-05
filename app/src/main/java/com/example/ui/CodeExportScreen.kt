package com.example.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BotTemplateMode
import com.example.data.CodeLanguage
import com.example.ui.theme.CodeEditorAccent
import com.example.ui.theme.CodeEditorBackground
import com.example.ui.theme.CodeEditorHeader
import com.example.ui.theme.CodeEditorLineNumber
import com.example.ui.theme.CodeEditorText
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CodeExportScreen(
    state: BotStudioUiState,
    viewModel: BotStudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val code = state.generatedCode
    val shareSubject = stringResource(R.string.share_code_subject)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.code_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.code_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "template_selector") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                BotTemplateMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = state.templateMode == mode,
                        onClick = { viewModel.selectTemplateMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, BotTemplateMode.entries.size),
                        modifier = Modifier.testTag("template_${mode.name.lowercase()}")
                    ) {
                        Text(mode.title)
                    }
                }
            }
        }

        item(key = "lang_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CodeLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.codeLanguage == lang,
                        onClick = { viewModel.selectCodeLanguage(lang) },
                        label = { Text(lang.title) },
                        modifier = Modifier.testTag("lang_${lang.name.lowercase()}")
                    )
                }
            }
        }

        item(key = "mask_token") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.toggle_mask_token),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = state.maskTokenInCode,
                        onCheckedChange = { viewModel.toggleMaskToken(it) }
                    )
                }
            }
        }

        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        viewModel.postSnackbar("ক্লিপবোর্ডে কপি হয়েছে")
                    },
                    modifier = Modifier.weight(1f).testTag("copy_code_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_copy_code))
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, code)
                        }
                        runCatching { context.startActivity(Intent.createChooser(sendIntent, shareSubject)) }
                    },
                    modifier = Modifier.weight(1f).testTag("share_code_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_share_code))
                }
            }
        }

        item(key = "code_editor") {
            val fileName = if (state.templateMode == BotTemplateMode.RECEIVER_BOT) {
                when (state.codeLanguage) {
                    CodeLanguage.PYTHON -> "receiver_bot.py"
                    CodeLanguage.NODEJS -> "receiver_bot.js"
                    CodeLanguage.APPS_SCRIPT -> "ReceiverCode.gs"
                }
            } else {
                state.codeLanguage.fileName
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CodeEditorBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CodeEditorHeader)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = fileName,
                        color = CodeEditorAccent,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp
                    )
                    Text(
                        text = state.codeLanguage.badge,
                        color = CodeEditorLineNumber,
                        fontSize = 11.sp
                    )
                }

                val lines = code.lines()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        lines.indices.forEach { idx ->
                            Text(
                                text = "${idx + 1}",
                                color = CodeEditorLineNumber,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = code,
                        color = CodeEditorText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        item(key = "run_steps") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.run_steps_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    state.runSteps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
