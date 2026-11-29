package com.example.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AutoTurnInterval
import com.example.model.ReadingMode
import com.example.model.ZoomMode
import com.example.ui.components.TvFocusButton
import com.example.ui.components.TvFocusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.HudBackdrop
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ReaderCanvasDark
import com.example.ui.theme.ReaderCanvasSepia
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.TvPdfUiState
import kotlinx.coroutines.launch

@Composable
fun PdfReaderScreen(
    uiState: TvPdfUiState,
    onViewportChanged: (Int, Int) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onJumpBy: (Int) -> Unit,
    onSelectZoomMode: (ZoomMode) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onSelectAutoTurnInterval: (AutoTurnInterval) -> Unit,
    onToggleHud: () -> Unit,
    onHideHud: () -> Unit,
    onHudInteraction: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRetryOpenDocument: () -> Unit,
    onCloseDocument: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val canvasFocusRequester = remember { FocusRequester() }
    val hudPrimaryFocusRequester = remember { FocusRequester() }
    val errorButtonFocusRequester = remember { FocusRequester() }

    // Reset scroll position smoothly whenever page or zoom mode changes
    LaunchedEffect(uiState.currentPage, uiState.zoomMode) {
        verticalScrollState.scrollTo(0)
        horizontalScrollState.scrollTo(0)
    }

    // Manage D-pad focus cleanly between reader canvas, HUD controls, and error state
    LaunchedEffect(uiState.isHudVisible, uiState.readerErrorMessage) {
        when {
            uiState.readerErrorMessage != null -> {
                runCatching { errorButtonFocusRequester.requestFocus() }
            }
            uiState.isHudVisible -> {
                runCatching { hudPrimaryFocusRequester.requestFocus() }
            }
            else -> {
                runCatching { canvasFocusRequester.requestFocus() }
            }
        }
    }

    // Back key: dismiss HUD first if open, otherwise save current page and exit to Home
    BackHandler(enabled = true) {
        if (uiState.isHudVisible) {
            onHideHud()
        } else {
            onCloseDocument()
        }
    }

    val canvasBackground = when (uiState.readingMode) {
        ReadingMode.WARM_SEPIA -> ReaderCanvasSepia
        ReadingMode.NORMAL, ReadingMode.NIGHT_INVERT -> ReaderCanvasDark
    }

    val pageColorFilter = remember(uiState.readingMode) {
        createReadingModeColorFilter(uiState.readingMode)
    }

    val viewportSize = remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize(1920, 1080)) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBackground)
            .onSizeChanged { size ->
                viewportSize.value = size
                onViewportChanged(size.width, size.height)
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                // Media keys turn pages anytime
                when (keyEvent.key) {
                    Key.MediaNext -> {
                        onNextPage()
                        return@onPreviewKeyEvent true
                    }
                    Key.MediaPrevious -> {
                        onPreviousPage()
                        return@onPreviewKeyEvent true
                    }
                    else -> Unit
                }

                // When HUD is visible, let Compose D-pad focus navigate the HUD chips freely
                if (uiState.isHudVisible) {
                    onHudInteraction()
                    if (keyEvent.key == Key.Menu) {
                        onHideHud()
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                // If showing an error, let the focused Return button handle keys
                if (uiState.readerErrorMessage != null) {
                    return@onPreviewKeyEvent false
                }

                val scrollStepPx = (viewportSize.value.height * 0.38f).coerceAtLeast(220f)
                val horizontalStepPx = (viewportSize.value.width * 0.25f).coerceAtLeast(180f)

                when (keyEvent.key) {
                    Key.DirectionRight, Key.PageDown -> {
                        if (
                            uiState.zoomMode.scaleMultiplier > 1f &&
                            horizontalScrollState.maxValue > 0 &&
                            horizontalScrollState.value < horizontalScrollState.maxValue
                        ) {
                            coroutineScope.launch {
                                horizontalScrollState.animateScrollBy(horizontalStepPx)
                            }
                        } else {
                            onNextPage()
                        }
                        true
                    }
                    Key.DirectionLeft, Key.PageUp -> {
                        if (
                            uiState.zoomMode.scaleMultiplier > 1f &&
                            horizontalScrollState.value > 0
                        ) {
                            coroutineScope.launch {
                                horizontalScrollState.animateScrollBy(-horizontalStepPx)
                            }
                        } else {
                            onPreviousPage()
                        }
                        true
                    }
                    Key.DirectionDown -> {
                        if (
                            uiState.zoomMode.isScrollable &&
                            verticalScrollState.maxValue > 0 &&
                            verticalScrollState.value < verticalScrollState.maxValue
                        ) {
                            coroutineScope.launch {
                                verticalScrollState.animateScrollBy(scrollStepPx)
                            }
                        } else {
                            onNextPage()
                        }
                        true
                    }
                    Key.DirectionUp -> {
                        if (
                            uiState.zoomMode.isScrollable &&
                            verticalScrollState.value > 0
                        ) {
                            coroutineScope.launch {
                                verticalScrollState.animateScrollBy(-scrollStepPx)
                            }
                        } else {
                            onPreviousPage()
                        }
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Menu -> {
                        onToggleHud()
                        true
                    }
                    else -> false
                }
            }
            .testTag("pdf_reader_root")
    ) {
        val density = LocalDensity.current
        val viewportWidthDp = maxWidth
        val viewportHeightDp = maxHeight

        // Main PDF Page Canvas (focusable when HUD is hidden, plus touch tap zones)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(canvasFocusRequester)
                .focusable()
                .pointerInput(uiState.isHudVisible, uiState.readerErrorMessage) {
                    detectTapGestures { tapOffset ->
                        if (uiState.readerErrorMessage != null) return@detectTapGestures
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        when {
                            uiState.isHudVisible -> onHideHud()
                            tapOffset.x < width * 0.22f -> onPreviousPage()
                            tapOffset.x > width * 0.78f -> onNextPage()
                            else -> onToggleHud()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.readerErrorMessage != null -> {
                    ReaderErrorPanel(
                        errorMessage = uiState.readerErrorMessage,
                        isPermissionError = uiState.isPermissionError,
                        buttonFocusRequester = errorButtonFocusRequester,
                        onRequestStoragePermission = onRequestStoragePermission,
                        onRetryOpenDocument = onRetryOpenDocument,
                        onReturnHome = onCloseDocument
                    )
                }
                uiState.isOpeningDocument || uiState.pageBitmap == null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = AmberGold,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = stringResource(R.string.reader_loading_page),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                    }
                }
                else -> {
                    val bitmap = uiState.pageBitmap
                    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                    val pageContentDesc = stringResource(
                        R.string.reader_pdf_page_cd,
                        uiState.currentPage + 1,
                        uiState.totalPages
                    )

                    if (uiState.zoomMode == ZoomMode.FIT_PAGE) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = pageContentDesc,
                            colorFilter = pageColorFilter,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("pdf_page_image")
                        )
                    } else {
                        val targetWidthDp = viewportWidthDp * uiState.zoomMode.scaleMultiplier
                        val aspect = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                        val targetHeightDp = (targetWidthDp / aspect).coerceAtLeast(viewportHeightDp)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(verticalScrollState)
                                .horizontalScroll(horizontalScrollState),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = pageContentDesc,
                                colorFilter = pageColorFilter,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .width(targetWidthDp)
                                    .height(targetHeightDp)
                                    .testTag("pdf_page_image")
                            )
                        }
                    }
                }
            }
        }

        // Subtle Top-Right Floating Status Badge (Auto-Turn Countdown + Page Counter)
        if (uiState.readerErrorMessage == null && !uiState.isOpeningDocument) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.autoTurnInterval.isEnabled && uiState.autoTurnSecondsRemaining > 0 && !uiState.isHudVisible) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HudBackdrop,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.auto_turn_badge_format,
                                    uiState.autoTurnSecondsRemaining
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }

                if (!uiState.isHudVisible && uiState.totalPages > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${uiState.currentPage + 1} / ${uiState.totalPages}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Brief First-Open Remote Hint Toast at Bottom
        AnimatedVisibility(
            visible = uiState.showInitialHint && !uiState.isHudVisible && uiState.readerErrorMessage == null && !uiState.isOpeningDocument,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = HudBackdrop,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = stringResource(R.string.reader_menu_hint),
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberGlow,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Translucent D-Pad Navigable Bottom HUD Overlay
        AnimatedVisibility(
            visible = uiState.isHudVisible && uiState.readerErrorMessage == null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ReaderHudOverlay(
                uiState = uiState,
                primaryFocusRequester = hudPrimaryFocusRequester,
                onJumpBy = onJumpBy,
                onSelectZoomMode = onSelectZoomMode,
                onSelectReadingMode = onSelectReadingMode,
                onSelectAutoTurnInterval = onSelectAutoTurnInterval,
                onHideHud = onHideHud,
                onCloseDocument = onCloseDocument
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderHudOverlay(
    uiState: TvPdfUiState,
    primaryFocusRequester: FocusRequester,
    onJumpBy: (Int) -> Unit,
    onSelectZoomMode: (ZoomMode) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onSelectAutoTurnInterval: (AutoTurnInterval) -> Unit,
    onHideHud: () -> Unit,
    onCloseDocument: () -> Unit
) {
    val progress = if (uiState.totalPages <= 0) {
        0f
    } else {
        ((uiState.currentPage + 1).toFloat() / uiState.totalPages.toFloat()).coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HudBackdrop,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.5f)),
            modifier = Modifier
                .widthIn(max = 1060.dp)
                .fillMaxWidth()
                .testTag("reader_hud_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Library Back + Title + Page X of Y + Close HUD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TvFocusChip(
                        label = stringResource(R.string.reader_back_to_library),
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        selected = false,
                        onClick = onCloseDocument,
                        testTag = "hud_back_library_button"
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = AmberGold,
                            trackColor = SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = stringResource(
                                R.string.reader_page_counter,
                                uiState.currentPage + 1,
                                uiState.totalPages.coerceAtLeast(1)
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = AmberGlow,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("hud_page_counter")
                        )
                    }

                    TvFocusChip(
                        label = stringResource(R.string.hud_close),
                        leadingIcon = Icons.Rounded.Close,
                        selected = false,
                        onClick = onHideHud,
                        testTag = "hud_close_button"
                    )
                }

                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.7f))

                // Row 1: Page Scrubber / Jump Controls + Zoom Presets
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HudSectionLabel(
                        text = stringResource(R.string.hud_section_navigate),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    TvFocusChip(
                        label = stringResource(R.string.nav_back_10),
                        leadingIcon = Icons.Rounded.FastRewind,
                        selected = false,
                        enabled = uiState.canGoPrevious,
                        onClick = { onJumpBy(-10) },
                        testTag = "hud_jump_minus_10"
                    )
                    TvFocusChip(
                        label = stringResource(R.string.nav_prev),
                        leadingIcon = Icons.Rounded.NavigateBefore,
                        selected = false,
                        enabled = uiState.canGoPrevious,
                        onClick = { onJumpBy(-1) },
                        testTag = "hud_jump_minus_1"
                    )
                    TvFocusChip(
                        label = stringResource(R.string.nav_next),
                        leadingIcon = Icons.Rounded.NavigateNext,
                        selected = false,
                        enabled = uiState.canGoNext,
                        onClick = { onJumpBy(1) },
                        testTag = "hud_jump_plus_1",
                        modifier = Modifier.focusRequester(primaryFocusRequester)
                    )
                    TvFocusChip(
                        label = stringResource(R.string.nav_forward_10),
                        leadingIcon = Icons.Rounded.FastForward,
                        selected = false,
                        enabled = uiState.canGoNext,
                        onClick = { onJumpBy(10) },
                        testTag = "hud_jump_plus_10"
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    HudSectionLabel(
                        text = stringResource(R.string.hud_section_zoom),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    ZoomMode.entries.forEach { mode ->
                        TvFocusChip(
                            label = stringResource(mode.labelRes),
                            leadingIcon = if (mode == ZoomMode.FIT_PAGE) Icons.Rounded.ZoomIn else null,
                            selected = uiState.zoomMode == mode,
                            onClick = { onSelectZoomMode(mode) },
                            testTag = "hud_zoom_${mode.name.lowercase()}"
                        )
                    }
                }

                // Row 2: Reading Modes + Auto-Page Turn Timer
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HudSectionLabel(
                        text = stringResource(R.string.hud_section_reading_mode),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    ReadingMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            ReadingMode.NORMAL -> Icons.Rounded.WbSunny
                            ReadingMode.NIGHT_INVERT -> Icons.Rounded.DarkMode
                            ReadingMode.WARM_SEPIA -> Icons.Rounded.Contrast
                        }
                        TvFocusChip(
                            label = stringResource(mode.labelRes),
                            leadingIcon = icon,
                            selected = uiState.readingMode == mode,
                            onClick = { onSelectReadingMode(mode) },
                            testTag = "hud_mode_${mode.name.lowercase()}"
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    HudSectionLabel(
                        text = stringResource(R.string.hud_section_auto_turn),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    AutoTurnInterval.entries.forEach { interval ->
                        TvFocusChip(
                            label = stringResource(interval.labelRes),
                            leadingIcon = if (interval == AutoTurnInterval.OFF) Icons.Rounded.Timer else null,
                            selected = uiState.autoTurnInterval == interval,
                            accentColor = ElectricCyan,
                            onClick = { onSelectAutoTurnInterval(interval) },
                            testTag = "hud_autoturn_${interval.name.lowercase()}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        modifier = modifier.padding(end = 2.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderErrorPanel(
    errorMessage: String,
    isPermissionError: Boolean,
    buttonFocusRequester: FocusRequester,
    onRequestStoragePermission: () -> Unit,
    onRetryOpenDocument: () -> Unit,
    onReturnHome: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = HudBackdrop,
        border = BorderStroke(1.5.dp, ErrorCoral.copy(alpha = 0.6f)),
        modifier = Modifier
            .padding(24.dp)
            .widthIn(max = 620.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = if (isPermissionError) Icons.Rounded.LockOpen else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (isPermissionError) AmberGold else ErrorCoral,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = stringResource(R.string.reader_error_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = if (isPermissionError) {
                    stringResource(R.string.reader_error_permission_hint)
                } else {
                    errorMessage.ifBlank { stringResource(R.string.reader_error_generic) }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            if (isPermissionError && errorMessage.isNotBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isPermissionError) {
                    TvFocusButton(
                        text = stringResource(R.string.storage_grant_permission),
                        leadingIcon = Icons.Rounded.LockOpen,
                        onClick = onRequestStoragePermission,
                        isPrimary = true,
                        testTag = "reader_error_grant_permission_button",
                        modifier = Modifier.focusRequester(buttonFocusRequester)
                    )
                    TvFocusButton(
                        text = stringResource(R.string.reader_error_retry),
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = onRetryOpenDocument,
                        isPrimary = false,
                        testTag = "reader_error_retry_button"
                    )
                    TvFocusButton(
                        text = stringResource(R.string.reader_error_return),
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onReturnHome,
                        isPrimary = false,
                        testTag = "reader_error_return_button"
                    )
                } else {
                    TvFocusButton(
                        text = stringResource(R.string.reader_error_return),
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onReturnHome,
                        isPrimary = true,
                        testTag = "reader_error_return_button",
                        modifier = Modifier.focusRequester(buttonFocusRequester)
                    )
                }
            }
        }
    }
}

/**
 * ColorMatrixColorFilter presets for eye-friendly dark-room TV reading:
 * - NORMAL: Crisp original white paper
 * - NIGHT_INVERT: Inverts white pages to deep obsidian charcoal (#151923) with soft cream text (#E6EAF0)
 * - WARM_SEPIA: Soft parchment tone removing harsh blue light for late-night reading
 */
private fun createReadingModeColorFilter(mode: ReadingMode): ColorFilter? {
    return when (mode) {
        ReadingMode.NORMAL -> null
        ReadingMode.NIGHT_INVERT -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.83f, 0f, 0f, 0f, 232f,
                    0f, -0.82f, 0f, 0f, 234f,
                    0f, 0f, -0.79f, 0f, 236f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReadingMode.WARM_SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.96f, 0.04f, 0.00f, 0f, 0f,
                    0.02f, 0.90f, 0.02f, 0f, 0f,
                    0.00f, 0.04f, 0.76f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}
