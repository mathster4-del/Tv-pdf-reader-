package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DiscoveredPdf
import com.example.model.RecentDocument
import com.example.ui.components.RemoteGuideCreditsDialog
import com.example.ui.components.TvDocumentCard
import com.example.ui.components.TvFocusButton
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSpotlight
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    recentDocuments: List<RecentDocument>,
    showRemoteGuideDialog: Boolean,
    showStorageBrowserDialog: Boolean,
    hasStoragePermission: Boolean,
    isScanningStorage: Boolean,
    discoveredPdfs: List<DiscoveredPdf>,
    onOpenPdfPicker: () -> Unit,
    onOpenStorageBrowser: () -> Unit,
    onDismissStorageBrowser: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onRescanStorage: () -> Unit,
    onSelectDiscoveredPdf: (DiscoveredPdf) -> Unit,
    onOpenRecentDocument: (RecentDocument) -> Unit,
    onRemoveRecentDocument: (RecentDocument) -> Unit,
    onToggleRemoteGuide: (Boolean) -> Unit
) {
    val openButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { openButtonFocusRequester.requestFocus() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(ObsidianSpotlight, ObsidianBg),
                        center = Offset(size.width * 0.25f, size.height * 0.12f),
                        radius = size.maxDimension * 0.85f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(AmberGold.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    )
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideTv = maxWidth >= 720.dp
        val horizontalPadding = if (isWideTv) 44.dp else 18.dp
        val verticalPadding = if (isWideTv) 28.dp else 16.dp
        val minCardSize = if (isWideTv) 210.dp else 156.dp

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minCardSize),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = verticalPadding,
                bottom = verticalPadding + 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(if (isWideTv) 22.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isWideTv) 24.dp else 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_document_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(if (isWideTv) 22.dp else 16.dp)) {
                    TopBrandHeader(
                        isWideTv = isWideTv,
                        onShowGuide = { onToggleRemoteGuide(true) }
                    )

                    OpenPdfActionBanner(
                        isWideTv = isWideTv,
                        focusRequester = openButtonFocusRequester,
                        onOpenPdfPicker = onOpenPdfPicker,
                        onOpenStorageBrowser = onOpenStorageBrowser
                    )
                }
            }

            if (recentDocuments.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyLibraryHeroCard(isWideTv = isWideTv)
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(R.string.recent_documents_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = stringResource(R.string.recent_count_format, recentDocuments.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                items(
                    items = recentDocuments,
                    key = { it.uri }
                ) { document ->
                    TvDocumentCard(
                        document = document,
                        onOpen = { onOpenRecentDocument(document) },
                        onRemove = { onRemoveRecentDocument(document) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                CreatorCreditFooter()
            }
        }
    }

    if (showRemoteGuideDialog) {
        RemoteGuideCreditsDialog(
            onDismiss = { onToggleRemoteGuide(false) }
        )
    }

    if (showStorageBrowserDialog) {
        StorageBrowserDialog(
            hasStoragePermission = hasStoragePermission,
            isScanning = isScanningStorage,
            discoveredPdfs = discoveredPdfs,
            onRequestStoragePermission = onRequestStoragePermission,
            onRescan = onRescanStorage,
            onSelectPdf = onSelectDiscoveredPdf,
            onDismiss = onDismissStorageBrowser
        )
    }
}

@Composable
private fun TopBrandHeader(
    isWideTv: Boolean,
    onShowGuide: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmberContainer,
                border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.65f)),
                modifier = Modifier.size(if (isWideTv) 54.dp else 46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(if (isWideTv) 30.dp else 24.dp)
                    )
                }
            }

            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = if (isWideTv) {
                        MaterialTheme.typography.displaySmall
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.creator_credit),
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGlow
                    )
                    if (isWideTv) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        TvFocusButton(
            text = if (isWideTv) stringResource(R.string.creator_credit_label) else "Guide",
            leadingIcon = if (isWideTv) Icons.Rounded.SettingsRemote else Icons.Rounded.Info,
            onClick = onShowGuide,
            isPrimary = false,
            testTag = "remote_guide_button",
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun OpenPdfActionBanner(
    isWideTv: Boolean,
    focusRequester: FocusRequester,
    onOpenPdfPicker: () -> Unit,
    onOpenStorageBrowser: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isWideTv) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TvFocusButton(
                        text = stringResource(R.string.browse_tv_storage),
                        subtitle = stringResource(R.string.browse_tv_storage_subtitle),
                        leadingIcon = Icons.Rounded.SdStorage,
                        onClick = onOpenStorageBrowser,
                        isPrimary = true,
                        testTag = "browse_tv_storage_button",
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        modifier = Modifier.focusRequester(focusRequester)
                    )

                    TvFocusButton(
                        text = stringResource(R.string.open_pdf_file),
                        subtitle = stringResource(R.string.open_pdf_subtitle),
                        leadingIcon = Icons.Rounded.FolderOpen,
                        onClick = onOpenPdfPicker,
                        isPrimary = false,
                        testTag = "open_pdf_button",
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RemoteHintPill(key = "◄ ►", label = "Pages")
                    RemoteHintPill(key = "OK", label = "HUD")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvFocusButton(
                    text = stringResource(R.string.browse_tv_storage),
                    subtitle = stringResource(R.string.browse_tv_storage_subtitle),
                    leadingIcon = Icons.Rounded.SdStorage,
                    onClick = onOpenStorageBrowser,
                    isPrimary = true,
                    testTag = "browse_tv_storage_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                TvFocusButton(
                    text = stringResource(R.string.open_pdf_file),
                    subtitle = stringResource(R.string.open_pdf_subtitle),
                    leadingIcon = Icons.Rounded.FolderOpen,
                    onClick = onOpenPdfPicker,
                    isPrimary = false,
                    testTag = "open_pdf_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryHeroCard(
    isWideTv: Boolean
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        if (isWideTv) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "10-FOOT CINEMA READER",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.empty_library_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.empty_library_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tv_reading_hero_1795873507510),
                        contentDescription = stringResource(R.string.hero_illustration_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(SurfaceDark, Color.Transparent),
                                    startX = 0f,
                                    endX = 180f
                                )
                            )
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_tv_reading_hero_1795873507510),
                    contentDescription = stringResource(R.string.hero_illustration_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.empty_library_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.empty_library_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteHintPill(
    key: String,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceDark.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = key,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = AmberGlow
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun CreatorCreditFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = SurfaceDark.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.7f))
        ) {
            Text(
                text = "${stringResource(R.string.app_name)}  •  ${stringResource(R.string.creator_credit)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}
