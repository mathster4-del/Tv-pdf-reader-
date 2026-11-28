package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.model.AppScreen
import com.example.model.AutoTurnInterval
import com.example.model.ReadingMode
import com.example.model.RecentDocument
import com.example.model.ZoomMode
import com.example.pdf.PdfEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TvPdfUiState(
    val screen: AppScreen = AppScreen.Home,
    val recentDocuments: List<RecentDocument> = emptyList(),
    val showRemoteGuideDialog: Boolean = false,
    val homeErrorMessage: String? = null,

    // Active Reader state
    val activeUri: Uri? = null,
    val activeTitle: String = "",
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val pageBitmap: Bitmap? = null,
    val isOpeningDocument: Boolean = false,
    val isRenderingPage: Boolean = false,
    val readerErrorMessage: String? = null,

    // Reading Preferences & HUD
    val isHudVisible: Boolean = false,
    val readingMode: ReadingMode = ReadingMode.NORMAL,
    val zoomMode: ZoomMode = ZoomMode.FIT_PAGE,
    val autoTurnInterval: AutoTurnInterval = AutoTurnInterval.OFF,
    val autoTurnSecondsRemaining: Int = 0,
    val showInitialHint: Boolean = true
) {
    val canGoPrevious: Boolean get() = currentPage > 0
    val canGoNext: Boolean get() = currentPage < totalPages - 1
}

class TvPdfViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DocumentRepository(application.applicationContext)
    private val pdfEngine = PdfEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(TvPdfUiState())
    val uiState: StateFlow<TvPdfUiState> = _uiState.asStateFlow()

    private var viewportWidthPx: Int = 1920
    private var viewportHeightPx: Int = 1080

    private var renderJob: Job? = null
    private var prefetchJob: Job? = null
    private var hudAutoHideJob: Job? = null
    private var autoTurnJob: Job? = null
    private var hintDismissJob: Job? = null

    init {
        viewModelScope.launch {
            repository.recentDocumentsFlow.collect { docs ->
                _uiState.update { it.copy(recentDocuments = docs) }
            }
        }
        viewModelScope.launch {
            repository.readerSettingsFlow.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        readingMode = settings.readingMode,
                        zoomMode = settings.zoomMode,
                        autoTurnInterval = settings.autoTurnInterval
                    )
                }
            }
        }
    }

    fun openDocument(uri: Uri) {
        viewModelScope.launch {
            cancelReaderTimers()
            _uiState.update {
                it.copy(
                    screen = AppScreen.Reader,
                    activeUri = uri,
                    activeTitle = "",
                    currentPage = 0,
                    totalPages = 0,
                    pageBitmap = null,
                    isOpeningDocument = true,
                    isRenderingPage = true,
                    readerErrorMessage = null,
                    homeErrorMessage = null,
                    isHudVisible = false,
                    showInitialHint = true
                )
            }

            val result = pdfEngine.openDocument(uri)
            result.onSuccess { meta ->
                val savedRecord = repository.getRecentDocument(uri.toString())
                val startPage = (savedRecord?.lastPage ?: 0)
                    .coerceIn(0, (meta.pageCount - 1).coerceAtLeast(0))

                repository.upsertRecentDocument(
                    RecentDocument(
                        uri = uri.toString(),
                        title = meta.title,
                        lastPage = startPage,
                        totalPages = meta.pageCount,
                        lastOpenedAt = System.currentTimeMillis(),
                        thumbnailPath = meta.thumbnailPath ?: savedRecord?.thumbnailPath
                    )
                )

                _uiState.update {
                    it.copy(
                        activeTitle = meta.title,
                        currentPage = startPage,
                        totalPages = meta.pageCount,
                        isOpeningDocument = false,
                        readerErrorMessage = null
                    )
                }

                renderCurrentPage()
                scheduleInitialHintDismiss()
                restartAutoTurnTimer()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isOpeningDocument = false,
                        isRenderingPage = false,
                        readerErrorMessage = error.localizedMessage
                            ?: "Unable to open PDF file. Permission may have been revoked."
                    )
                }
            }
        }
    }

    fun closeDocument() {
        val state = _uiState.value
        val uriStr = state.activeUri?.toString()
        val page = state.currentPage
        val total = state.totalPages

        cancelReaderTimers()
        renderJob?.cancel()
        prefetchJob?.cancel()

        _uiState.update {
            it.copy(
                screen = AppScreen.Home,
                activeUri = null,
                pageBitmap = null,
                isHudVisible = false,
                isOpeningDocument = false,
                isRenderingPage = false,
                readerErrorMessage = null,
                autoTurnSecondsRemaining = 0
            )
        }

        viewModelScope.launch {
            if (uriStr != null && total > 0) {
                repository.updatePageProgress(uriStr, page, total)
            }
            pdfEngine.close()
        }
    }

    fun removeRecentDocument(uri: String) {
        viewModelScope.launch {
            repository.removeRecentDocument(uri)
        }
    }

    fun showRemoteGuide(show: Boolean) {
        _uiState.update { it.copy(showRemoteGuideDialog = show) }
    }

    fun dismissHomeError() {
        _uiState.update { it.copy(homeErrorMessage = null) }
    }

    fun onViewportChanged(widthPx: Int, heightPx: Int) {
        if (widthPx <= 0 || heightPx <= 0) return
        val changed = viewportWidthPx != widthPx || viewportHeightPx != heightPx
        viewportWidthPx = widthPx
        viewportHeightPx = heightPx
        if (changed && _uiState.value.screen == AppScreen.Reader && !_uiState.value.isOpeningDocument) {
            renderCurrentPage()
        }
    }

    fun nextPage() {
        jumpBy(1)
    }

    fun previousPage() {
        jumpBy(-1)
    }

    fun jumpBy(delta: Int) {
        val state = _uiState.value
        if (state.totalPages <= 0) return
        val target = (state.currentPage + delta).coerceIn(0, state.totalPages - 1)
        goToPage(target)
    }

    fun goToPage(pageIndex: Int) {
        val state = _uiState.value
        if (state.totalPages <= 0) return
        val clamped = pageIndex.coerceIn(0, state.totalPages - 1)
        if (clamped == state.currentPage && state.pageBitmap != null) return

        _uiState.update { it.copy(currentPage = clamped) }
        renderCurrentPage()
        restartAutoTurnTimer()
        if (_uiState.value.isHudVisible) {
            scheduleHudAutoHide()
        }

        val uriStr = state.activeUri?.toString()
        if (uriStr != null) {
            viewModelScope.launch {
                repository.updatePageProgress(uriStr, clamped, state.totalPages)
            }
        }
    }

    fun setZoomMode(zoomMode: ZoomMode) {
        if (_uiState.value.zoomMode == zoomMode) {
            onHudInteraction()
            return
        }
        _uiState.update { it.copy(zoomMode = zoomMode) }
        onHudInteraction()
        renderCurrentPage()
        viewModelScope.launch {
            repository.saveZoomMode(zoomMode)
        }
    }

    fun setReadingMode(readingMode: ReadingMode) {
        _uiState.update { it.copy(readingMode = readingMode) }
        onHudInteraction()
        viewModelScope.launch {
            repository.saveReadingMode(readingMode)
        }
    }

    fun setAutoTurnInterval(interval: AutoTurnInterval) {
        _uiState.update { it.copy(autoTurnInterval = interval) }
        onHudInteraction()
        restartAutoTurnTimer()
        viewModelScope.launch {
            repository.saveAutoTurnInterval(interval)
        }
    }

    fun toggleHud() {
        if (_uiState.value.isHudVisible) {
            hideHud()
        } else {
            showHud()
        }
    }

    fun showHud() {
        _uiState.update { it.copy(isHudVisible = true, showInitialHint = false) }
        scheduleHudAutoHide()
        restartAutoTurnTimer()
    }

    fun hideHud() {
        hudAutoHideJob?.cancel()
        _uiState.update { it.copy(isHudVisible = false) }
        restartAutoTurnTimer()
    }

    fun onHudInteraction() {
        if (_uiState.value.isHudVisible) {
            scheduleHudAutoHide()
        }
    }

    private fun renderCurrentPage() {
        val state = _uiState.value
        if (state.screen != AppScreen.Reader || state.totalPages <= 0) return
        val targetPage = state.currentPage
        val targetZoom = state.zoomMode
        val w = viewportWidthPx
        val h = viewportHeightPx

        renderJob?.cancel()
        prefetchJob?.cancel()

        renderJob = viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPage = true) }
            val bitmap = pdfEngine.renderPage(
                pageIndex = targetPage,
                viewportWidthPx = w,
                viewportHeightPx = h,
                zoomMode = targetZoom
            )
            _uiState.update { current ->
                if (current.currentPage == targetPage) {
                    current.copy(
                        pageBitmap = bitmap ?: current.pageBitmap,
                        isRenderingPage = false
                    )
                } else {
                    current
                }
            }

            // Pre-render adjacent pages in background so TV remote page flips feel instant
            prefetchJob = launch {
                if (targetPage + 1 < state.totalPages) {
                    pdfEngine.prefetchPage(targetPage + 1, w, h, targetZoom)
                }
                if (targetPage - 1 >= 0) {
                    pdfEngine.prefetchPage(targetPage - 1, w, h, targetZoom)
                }
            }
        }
    }

    private fun scheduleHudAutoHide() {
        hudAutoHideJob?.cancel()
        hudAutoHideJob = viewModelScope.launch {
            delay(HUD_AUTO_HIDE_MS)
            _uiState.update { it.copy(isHudVisible = false) }
            restartAutoTurnTimer()
        }
    }

    private fun scheduleInitialHintDismiss() {
        hintDismissJob?.cancel()
        hintDismissJob = viewModelScope.launch {
            delay(INITIAL_HINT_DURATION_MS)
            _uiState.update { it.copy(showInitialHint = false) }
        }
    }

    private fun restartAutoTurnTimer() {
        autoTurnJob?.cancel()
        val state = _uiState.value
        val interval = state.autoTurnInterval
        if (
            state.screen != AppScreen.Reader ||
            !interval.isEnabled ||
            state.isHudVisible ||
            state.isOpeningDocument ||
            state.readerErrorMessage != null ||
            state.currentPage >= state.totalPages - 1
        ) {
            _uiState.update { it.copy(autoTurnSecondsRemaining = 0) }
            return
        }

        autoTurnJob = viewModelScope.launch {
            var remaining = interval.seconds
            _uiState.update { it.copy(autoTurnSecondsRemaining = remaining) }
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(autoTurnSecondsRemaining = remaining) }
            }
            val latest = _uiState.value
            if (
                latest.screen == AppScreen.Reader &&
                !latest.isHudVisible &&
                latest.autoTurnInterval.isEnabled &&
                latest.currentPage < latest.totalPages - 1
            ) {
                nextPage()
            } else {
                _uiState.update { it.copy(autoTurnSecondsRemaining = 0) }
            }
        }
    }

    private fun cancelReaderTimers() {
        hudAutoHideJob?.cancel()
        autoTurnJob?.cancel()
        hintDismissJob?.cancel()
    }

    override fun onCleared() {
        cancelReaderTimers()
        renderJob?.cancel()
        prefetchJob?.cancel()
        viewModelScope.launch {
            pdfEngine.close()
        }
        super.onCleared()
    }

    companion object {
        private const val HUD_AUTO_HIDE_MS = 8_000L
        private const val INITIAL_HINT_DURATION_MS = 4_500L
    }
}
