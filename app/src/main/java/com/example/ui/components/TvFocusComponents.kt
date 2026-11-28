package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.KeyboardCommandKey
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tv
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.RecentDocument
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HudBackdrop
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Primary 10-foot D-pad focusable button with unmistakable luminous gold focus ring
 * and spring scale-up animation. Works seamlessly with TV remotes and touch screens.
 */
@Composable
fun TvFocusButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    testTag: String = "",
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
) {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.05f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_btn_scale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 3.dp else 1.dp,
        label = "tv_btn_border"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> SurfaceElevated.copy(alpha = 0.45f)
            isPrimary && isFocused -> AmberGlow
            isPrimary -> AmberGold
            isFocused -> SurfaceHighlight
            else -> SurfaceElevated
        },
        label = "tv_btn_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextMuted
            isPrimary -> ObsidianBg
            isFocused -> TextPrimary
            else -> TextPrimary
        },
        label = "tv_btn_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> if (isPrimary) Color.White else AmberGlow
            isPrimary -> AmberGlow.copy(alpha = 0.55f)
            else -> BorderSubtle
        },
        label = "tv_btn_border_color"
    )

    val shape = RoundedCornerShape(16.dp)

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 18.dp,
                        shape = shape,
                        ambientColor = AmberGold,
                        spotColor = AmberGold
                    )
                } else {
                    Modifier
                }
            )
            .heightIn(min = 52.dp)
            .clip(shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .onKeyEvent { event ->
                if (
                    enabled &&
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
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = if (isPrimary) ObsidianBg else AmberGlow),
                role = Role.Button,
                onClick = onClick
            )
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = contentColor.copy(alpha = 0.78f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact D-pad focusable HUD chip for Zoom, Reading Mode, Auto-Turn, and Page Jumps.
 */
@Composable
fun TvFocusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    accentColor: Color = AmberGold,
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.07f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled -> SurfaceDark.copy(alpha = 0.4f)
            selected && isFocused -> AmberGlow
            selected -> accentColor.copy(alpha = 0.22f)
            isFocused -> SurfaceHighlight
            else -> SurfaceElevated.copy(alpha = 0.85f)
        },
        label = "tv_chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextMuted.copy(alpha = 0.5f)
            selected && isFocused -> ObsidianBg
            selected -> AmberGlow
            isFocused -> TextPrimary
            else -> TextSecondary
        },
        label = "tv_chip_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> AmberGlow
            selected -> accentColor
            else -> BorderSubtle
        },
        label = "tv_chip_border"
    )

    val shape = RoundedCornerShape(12.dp)

    Surface(
        shape = shape,
        color = bgColor,
        contentColor = textColor,
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .heightIn(min = 48.dp)
            .clip(shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .onKeyEvent { event ->
                if (
                    enabled &&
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
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = AmberGlow),
                role = Role.Button,
                onClick = onClick
            )
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 10-foot Recent Book / Document shelf card with rendered Page 1 thumbnail preview,
 * reading progress bar, glowing focus ring, and quick remove action.
 */
@Composable
fun TvDocumentCard(
    document: RecentDocument,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isCardFocused by remember { mutableStateOf(false) }
    var isRemoveFocused by remember { mutableStateOf(false) }
    val cardInteraction = remember { MutableInteractionSource() }
    val removeInteraction = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = if (isCardFocused) 1.05f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "doc_card_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCardFocused) AmberGlow else BorderSubtle,
        label = "doc_card_border"
    )

    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, document.thumbnailPath) {
        value = withContext(Dispatchers.IO) {
            val path = document.thumbnailPath ?: return@withContext null
            val file = File(path)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            } else {
                null
            }
        }
    }

    val shape = RoundedCornerShape(18.dp)
    val formattedDate = remember(document.lastOpenedAt) {
        if (document.lastOpenedAt <= 0L) "" else {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(document.lastOpenedAt))
        }
    }

    Box(
        modifier = modifier
            .zIndex(if (isCardFocused || isRemoveFocused) 3f else 0f)
    ) {
        Surface(
            shape = shape,
            color = if (isCardFocused) SurfaceHighlight else SurfaceElevated,
            border = BorderStroke(if (isCardFocused) 3.dp else 1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .then(
                    if (isCardFocused) {
                        Modifier.shadow(
                            elevation = 20.dp,
                            shape = shape,
                            ambientColor = AmberGold,
                            spotColor = AmberGold
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .onFocusChanged { isCardFocused = it.isFocused }
                .focusable(interactionSource = cardInteraction)
                .onKeyEvent { event ->
                    if (
                        event.type == KeyEventType.KeyUp &&
                        (event.key == Key.DirectionCenter ||
                            event.key == Key.Enter ||
                            event.key == Key.NumPadEnter)
                    ) {
                        onOpen()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = cardInteraction,
                    indication = ripple(color = AmberGlow),
                    onClickLabel = stringResource(R.string.open_document_cd, document.title),
                    onClick = onOpen
                )
                .testTag("recent_doc_card_${document.title}")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Page 1 Thumbnail Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.78f)
                        .background(SurfaceDark)
                ) {
                    if (thumbnailBitmap != null) {
                        Image(
                            bitmap = thumbnailBitmap!!.asImageBitmap(),
                            contentDescription = stringResource(R.string.pdf_thumbnail_cd, document.title),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(SurfaceHighlight, SurfaceDark)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = AmberGold.copy(alpha = 0.65f),
                                modifier = Modifier.size(52.dp)
                            )
                        }
                    }

                    // Bottom gradient scrim for crisp progress badge legibility
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.92f))
                                )
                            )
                    )

                    // Monospace page progress pill
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.page_progress_format,
                                document.lastPage + 1,
                                document.totalPages
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Progress bar at bottom edge of thumbnail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.BottomCenter)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(document.progressFraction)
                                .height(4.dp)
                                .background(AmberGold)
                        )
                    }
                }

                // Title & metadata block
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.percent_complete_format, document.progressPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }

        // Focusable Remove button in top-right corner
        Surface(
            shape = CircleShape,
            color = if (isRemoveFocused) AmberGold else ObsidianBg.copy(alpha = 0.78f),
            contentColor = if (isRemoveFocused) ObsidianBg else TextSecondary,
            border = BorderStroke(
                width = if (isRemoveFocused) 2.5.dp else 1.dp,
                color = if (isRemoveFocused) Color.White else BorderSubtle
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(48.dp)
                .scale(if (isRemoveFocused) 1.08f else 0.78f)
                .clip(CircleShape)
                .onFocusChanged { isRemoveFocused = it.isFocused }
                .focusable(interactionSource = removeInteraction)
                .onKeyEvent { event ->
                    if (
                        event.type == KeyEventType.KeyUp &&
                        (event.key == Key.DirectionCenter ||
                            event.key == Key.Enter ||
                            event.key == Key.NumPadEnter)
                    ) {
                        onRemove()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = removeInteraction,
                    indication = ripple(bounded = true, color = AmberGlow),
                    onClickLabel = stringResource(R.string.remove_recent_cd),
                    onClick = onRemove
                )
                .testTag("remove_doc_button_${document.title}")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.remove_recent_cd),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * D-pad navigable TV Remote Control Guide & Creator Credits dialog (Garvit Gupta).
 */
@Composable
fun RemoteGuideCreditsDialog(
    onDismiss: () -> Unit
) {
    val closeButtonFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { closeButtonFocus.requestFocus() }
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
                .widthIn(max = 640.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = AmberGlow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.guide_dialog_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                RemoteShortcutRow(
                    keyLabel = stringResource(R.string.guide_key_next_prev),
                    description = stringResource(R.string.guide_desc_next_prev)
                )
                RemoteShortcutRow(
                    keyLabel = stringResource(R.string.guide_key_ok),
                    description = stringResource(R.string.guide_desc_ok)
                )
                RemoteShortcutRow(
                    keyLabel = stringResource(R.string.guide_key_back),
                    description = stringResource(R.string.guide_desc_back)
                )
                RemoteShortcutRow(
                    keyLabel = stringResource(R.string.guide_key_media),
                    description = stringResource(R.string.guide_desc_media)
                )

                HorizontalDivider(color = BorderSubtle)

                // Prominent Creator Attribution Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AmberGold,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.credits_role_title).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                            Text(
                                text = stringResource(R.string.credits_author_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.credits_engine_note),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvFocusButton(
                        text = stringResource(R.string.dialog_done),
                        onClick = onDismiss,
                        isPrimary = true,
                        testTag = "guide_dialog_done_button",
                        modifier = Modifier.focusRequester(closeButtonFocus)
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteShortcutRow(
    keyLabel: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardCommandKey,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = keyLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}
