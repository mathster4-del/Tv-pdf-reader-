package com.example.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.DiscoveredPdf
import com.example.ui.components.TvFocusButton
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HudBackdrop
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * 10-foot D-pad navigable TV Storage & USB PDF browser.
 * Allows browsing every PDF on the TV (Downloads, SendFilesToTV, Documents, USB drives)
 * without relying on third-party TV file managers that can trigger EACCES errors.
 */
@Composable
fun StorageBrowserDialog(
    hasStoragePermission: Boolean,
    isScanning: Boolean,
    discoveredPdfs: List<DiscoveredPdf>,
    onRequestStoragePermission: () -> Unit,
    onRescan: () -> Unit,
    onSelectPdf: (DiscoveredPdf) -> Unit,
    onDismiss: () -> Unit
) {
    val grantFocus = remember { FocusRequester() }
    val firstItemFocus = remember { FocusRequester() }
    val rescanFocus = remember { FocusRequester() }

    LaunchedEffect(hasStoragePermission, isScanning, discoveredPdfs.size) {
        when {
            !hasStoragePermission -> runCatching { grantFocus.requestFocus() }
            !isScanning && discoveredPdfs.isNotEmpty() -> runCatching { firstItemFocus.requestFocus() }
            !isScanning -> runCatching { rescanFocus.requestFocus() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HudBackdrop,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .testTag("storage_browser_dialog")
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SdStorage,
                                    contentDescription = null,
                                    tint = AmberGlow,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.storage_browser_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            if (hasStoragePermission && !isScanning) {
                                Text(
                                    text = stringResource(R.string.storage_found_count, discoveredPdfs.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (hasStoragePermission) {
                            TvFocusButton(
                                text = stringResource(R.string.storage_rescan),
                                leadingIcon = Icons.Rounded.Refresh,
                                onClick = onRescan,
                                isPrimary = false,
                                testTag = "storage_rescan_button",
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.focusRequester(rescanFocus)
                            )
                        }
                        TvFocusButton(
                            text = stringResource(R.string.dialog_done),
                            onClick = onDismiss,
                            isPrimary = false,
                            testTag = "storage_done_button",
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                when {
                    !hasStoragePermission -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.storage_browser_permission_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.storage_browser_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TvFocusButton(
                                text = stringResource(R.string.storage_grant_permission),
                                leadingIcon = Icons.Rounded.LockOpen,
                                onClick = onRequestStoragePermission,
                                isPrimary = true,
                                testTag = "storage_grant_permission_button",
                                modifier = Modifier.focusRequester(grantFocus)
                            )
                        }
                    }

                    isScanning -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AmberGold,
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.storage_browser_scanning),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }
                    }

                    discoveredPdfs.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.storage_browser_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            itemsIndexed(
                                items = discoveredPdfs,
                                key = { _, item -> item.file.absolutePath }
                            ) { index, pdf ->
                                DiscoveredPdfRow(
                                    pdf = pdf,
                                    onClick = { onSelectPdf(pdf) },
                                    modifier = if (index == 0) {
                                        Modifier.focusRequester(firstItemFocus)
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveredPdfRow(
    pdf: DiscoveredPdf,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pdf_row_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) SurfaceHighlight else SurfaceElevated,
        label = "pdf_row_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) AmberGlow else BorderSubtle,
        label = "pdf_row_border"
    )

    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .clip(shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(interactionSource = interactionSource)
            .onKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter ||
                        event.key == Key.Enter ||
                        event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = AmberGlow),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("storage_pdf_item_${pdf.title}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isFocused) AmberGold else SurfaceDark,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = if (isFocused) SurfaceDark else AmberGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pdf.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pdf.folderLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = pdf.formattedSize,
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) AmberGlow else ElectricCyan
            )
        }
    }
}
