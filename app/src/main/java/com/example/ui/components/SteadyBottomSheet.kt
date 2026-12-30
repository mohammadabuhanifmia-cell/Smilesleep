package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Monochrome text selection handle & highlight colors — eliminates default blue tear-drop handles.
 */
@Composable
fun ProvideMonoTextSelection(
    mono: MonoPalette = rememberMonoPalette(),
    content: @Composable () -> Unit,
) {
    val selectionColors = remember(mono.ink) {
        TextSelectionColors(
            handleColor = mono.ink,
            backgroundColor = mono.ink.copy(alpha = 0.16f),
        )
    }
    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        content()
    }
}

@Composable
fun monoTextFieldColors(mono: MonoPalette = rememberMonoPalette()): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = mono.ink,
        unfocusedBorderColor = mono.divider,
        focusedTextColor = mono.ink,
        unfocusedTextColor = mono.ink,
        focusedLabelColor = mono.ink,
        unfocusedLabelColor = mono.muted,
        focusedLeadingIconColor = mono.ink,
        unfocusedLeadingIconColor = mono.muted,
        focusedTrailingIconColor = mono.ink,
        unfocusedTrailingIconColor = mono.muted,
        focusedPlaceholderColor = mono.muted,
        unfocusedPlaceholderColor = mono.muted,
        focusedSupportingTextColor = mono.muted,
        unfocusedSupportingTextColor = mono.muted,
        cursorColor = mono.ink,
        selectionColors = TextSelectionColors(
            handleColor = mono.ink,
            backgroundColor = mono.ink.copy(alpha = 0.16f),
        ),
    )

@Composable
fun monoSwitchColors(mono: MonoPalette = rememberMonoPalette()): SwitchColors =
    SwitchDefaults.colors(
        checkedThumbColor = mono.accentFg,
        checkedTrackColor = mono.accentBg,
        checkedBorderColor = mono.accentBg,
        uncheckedThumbColor = mono.muted,
        uncheckedTrackColor = mono.pill,
        uncheckedBorderColor = mono.divider,
    )

@Composable
fun monoFilterChipColors(mono: MonoPalette = rememberMonoPalette()): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = mono.pill,
        labelColor = mono.ink,
        iconColor = mono.ink,
        selectedContainerColor = mono.accentBg,
        selectedLabelColor = mono.accentFg,
        selectedLeadingIconColor = mono.accentFg,
    )

@Composable
fun monoSliderColors(mono: MonoPalette = rememberMonoPalette()): SliderColors =
    SliderDefaults.colors(
        thumbColor = mono.ink,
        activeTrackColor = mono.ink,
        inactiveTrackColor = mono.divider,
        activeTickColor = mono.accentFg,
        inactiveTickColor = mono.muted,
    )

/**
 * Steady, non-bouncing bottom sheet overlay.
 * - Slides smoothly from the bottom without bounce/jiggle.
 * - Blocks outside-tap and back-button dismissal; closes strictly via the explicit Close button.
 * - Uses strict monochrome luxury styling (zero blue).
 */
@Composable
fun SteadyBottomSheetOverlay(
    visible: Boolean,
    title: String,
    subtitle: String? = null,
    headerIcon: ImageVector? = null,
    testTag: String,
    closeButtonTestTag: String = "${testTag}_close_button",
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!visible) return

    val mono = rememberMonoPalette()
    val scope = rememberCoroutineScope()
    var innerVisible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        innerVisible = true
    }

    val requestClose: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            innerVisible = false
            scope.launch {
                delay(210L)
                onClose()
            }
        }
    }

    Dialog(
        onDismissRequest = { /* Intentionally blocked: Close button only */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler(enabled = true) {
            // Intentionally blocked: sheet closes only via the Close button
        }

        ProvideMonoTextSelection(mono = mono) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Consume outside taps; Close button only */ },
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val maxSheetHeight = maxHeight * 0.88f

                AnimatedVisibility(
                    visible = innerVisible,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    ) + fadeIn(tween(durationMillis = 180)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    ) + fadeOut(tween(durationMillis = 150)),
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                        color = mono.bg,
                        border = BorderStroke(1.dp, mono.divider),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .heightIn(max = maxSheetHeight)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .testTag(testTag),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding()
                                .navigationBarsPadding(),
                        ) {
                            // Fixed Header Bar with explicit Close button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(mono.card)
                                    .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (headerIcon != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(mono.pill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = headerIcon,
                                            contentDescription = null,
                                            tint = mono.ink,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = requestClose,
                                    modifier = Modifier.testTag(closeButtonTestTag),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close $title",
                                        tint = mono.ink,
                                    )
                                }
                            }
                            HorizontalDivider(color = mono.divider)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                content()
                                Spacer(Modifier.size(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
