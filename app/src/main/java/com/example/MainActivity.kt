package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StorageHelper
import com.example.model.AppScreen
import com.example.ui.home.HomeScreen
import com.example.ui.reader.PdfReaderScreen
import com.example.ui.theme.TvPdfReaderTheme
import com.example.viewmodel.TvPdfViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TvPdfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        handleIncomingPdfIntent(intent)

        setContent {
            TvPdfReaderTheme {
                TvPdfReaderApp(
                    viewModel = viewModel,
                    onTakePersistablePermission = { uri ->
                        runCatching {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                    },
                    onOpenManageStorageSettings = {
                        StorageHelper.openStoragePermissionSettings(this)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Automatically re-check permission when returning from Android TV Settings
        // and immediately retry opening any PDF that previously failed with EACCES
        viewModel.refreshStoragePermissionState()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingPdfIntent(intent)
    }

    private fun handleIncomingPdfIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri: Uri? = intent.data
            if (uri != null) {
                if (uri.scheme.equals("content", ignoreCase = true)) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                viewModel.openDocument(uri)
            }
        }
    }
}

@Composable
private fun TvPdfReaderApp(
    viewModel: TvPdfViewModel,
    onTakePersistablePermission: (Uri) -> Unit,
    onOpenManageStorageSettings: () -> Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { selectedUri: Uri? ->
        if (selectedUri != null) {
            onTakePersistablePermission(selectedUri)
            viewModel.openDocument(selectedUri)
        }
    }

    val getContentFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { selectedUri: Uri? ->
        if (selectedUri != null) {
            viewModel.openDocument(selectedUri)
        }
    }

    val readStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshStoragePermissionState()
        // On Android 11+ (API 30+), full PDF access in Downloads/USB also requires All Files Access
        if (!granted || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !uiState.hasStoragePermission)) {
            onOpenManageStorageSettings()
        }
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ TVs: open All Files Access Settings (with automatic fallback to App Details)
            val openedSettings = onOpenManageStorageSettings()
            if (!openedSettings && Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                readStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        } else {
            // Android 7-10 TVs: standard runtime READ_EXTERNAL_STORAGE prompt
            readStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val launchSystemPdfPicker: () -> Unit = {
        val opened = runCatching {
            openPdfLauncher.launch(arrayOf("application/pdf"))
        }.isSuccess
        if (!opened) {
            val fallbackOpened = runCatching {
                getContentFallbackLauncher.launch("application/pdf")
            }.isSuccess
            if (!fallbackOpened) {
                // If this TV ROM stripped DocumentsUI completely, open our built-in TV Storage Browser!
                viewModel.openStorageBrowser()
            }
        }
    }

    when (uiState.screen) {
        AppScreen.Home -> {
            HomeScreen(
                recentDocuments = uiState.recentDocuments,
                showRemoteGuideDialog = uiState.showRemoteGuideDialog,
                showStorageBrowserDialog = uiState.showStorageBrowserDialog,
                hasStoragePermission = uiState.hasStoragePermission,
                isScanningStorage = uiState.isScanningStorage,
                discoveredPdfs = uiState.discoveredPdfs,
                onOpenPdfPicker = launchSystemPdfPicker,
                onOpenStorageBrowser = viewModel::openStorageBrowser,
                onDismissStorageBrowser = viewModel::dismissStorageBrowser,
                onRequestStoragePermission = requestStorageAccess,
                onRescanStorage = viewModel::rescanStorage,
                onSelectDiscoveredPdf = { discovered ->
                    viewModel.openDocument(discovered.uri)
                },
                onOpenRecentDocument = { recent ->
                    viewModel.openDocument(Uri.parse(recent.uri))
                },
                onRemoveRecentDocument = { recent ->
                    viewModel.removeRecentDocument(recent.uri)
                },
                onToggleRemoteGuide = { show ->
                    viewModel.showRemoteGuide(show)
                }
            )
        }

        AppScreen.Reader -> {
            PdfReaderScreen(
                uiState = uiState,
                onViewportChanged = viewModel::onViewportChanged,
                onNextPage = viewModel::nextPage,
                onPreviousPage = viewModel::previousPage,
                onJumpBy = viewModel::jumpBy,
                onSelectZoomMode = viewModel::setZoomMode,
                onSelectReadingMode = viewModel::setReadingMode,
                onSelectAutoTurnInterval = viewModel::setAutoTurnInterval,
                onToggleHud = viewModel::toggleHud,
                onHideHud = viewModel::hideHud,
                onHudInteraction = viewModel::onHudInteraction,
                onRequestStoragePermission = requestStorageAccess,
                onRetryOpenDocument = viewModel::retryActiveDocument,
                onCloseDocument = viewModel::closeDocument
            )
        }
    }
}
