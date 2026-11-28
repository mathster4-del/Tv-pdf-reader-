package com.example

import android.content.Intent
import android.net.Uri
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
                    }
                )
            }
        }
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
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                viewModel.openDocument(uri)
            }
        }
    }
}

@Composable
private fun TvPdfReaderApp(
    viewModel: TvPdfViewModel,
    onTakePersistablePermission: (Uri) -> Unit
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

    when (uiState.screen) {
        AppScreen.Home -> {
            HomeScreen(
                recentDocuments = uiState.recentDocuments,
                showRemoteGuideDialog = uiState.showRemoteGuideDialog,
                onOpenPdfPicker = {
                    openPdfLauncher.launch(arrayOf("application/pdf"))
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
                onCloseDocument = viewModel::closeDocument
            )
        }
    }
}
