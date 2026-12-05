package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BotSimulatorScreen
import com.example.ui.BotStudioViewModel
import com.example.ui.CodeExportScreen
import com.example.ui.CommandsAndInboxScreen
import com.example.ui.ConnectScreen
import com.example.ui.StudioTab
import com.example.ui.theme.BotStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BotStudioTheme {
                BotStudioApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: StudioTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val studioNavItems = listOf(
    NavItemSpec(
        tab = StudioTab.BOT_PREVIEW,
        labelRes = R.string.nav_bot_preview,
        selectedIcon = Icons.Filled.SmartToy,
        unselectedIcon = Icons.Outlined.SmartToy,
        testTag = "nav_bot_preview"
    ),
    NavItemSpec(
        tab = StudioTab.CONNECT,
        labelRes = R.string.nav_connect,
        selectedIcon = Icons.Filled.Link,
        unselectedIcon = Icons.Outlined.Link,
        testTag = "nav_connect"
    ),
    NavItemSpec(
        tab = StudioTab.COMMANDS,
        labelRes = R.string.nav_manage,
        selectedIcon = Icons.Filled.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
        testTag = "nav_commands"
    ),
    NavItemSpec(
        tab = StudioTab.CODE,
        labelRes = R.string.nav_export,
        selectedIcon = Icons.Filled.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_code"
    )
)

@Composable
fun BotStudioApp(viewModel: BotStudioViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.submitPickedFile(uri)
        }
    }

    val pendingExportCategory = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportUniqueCsvToUri(uri, pendingExportCategory.value)
        }
    }

    val createTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportSampleTemplateToUri(uri)
        }
    }

    val launchFilePicker: () -> Unit = {
        openDocLauncher.launch(
            arrayOf(
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "*/*"
            )
        )
    }

    val launchCsvExport: (String?) -> Unit = { categoryFilter ->
        pendingExportCategory.value = categoryFilter
        val safeName = categoryFilter?.replace(Regex("[^a-zA-Z0-9_]"), "_")?.takeIf { it.isNotBlank() }
        createCsvLauncher.launch(if (safeName != null) "${safeName}_unique.csv" else "unique_records.csv")
    }

    val launchTemplateExport: () -> Unit = {
        createTemplateLauncher.launch("sample_template.csv")
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    BackHandler(enabled = state.activeTab != StudioTab.BOT_PREVIEW) {
        viewModel.selectTab(StudioTab.BOT_PREVIEW)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        studioNavItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        studioNavItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.activeTab) {
                        StudioTab.BOT_PREVIEW -> BotSimulatorScreen(
                            state = state,
                            onPickFile = launchFilePicker,
                            onExportCsv = launchCsvExport,
                            onExportTemplate = launchTemplateExport,
                            viewModel = viewModel
                        )
                        StudioTab.CONNECT -> ConnectScreen(
                            state = state,
                            viewModel = viewModel
                        )
                        StudioTab.COMMANDS -> CommandsAndInboxScreen(
                            state = state,
                            viewModel = viewModel
                        )
                        StudioTab.CODE -> CodeExportScreen(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}
