package com.ljyh.mei.ui.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.ui.GlasmioSearchToolbar

@Composable
internal fun searchToolbarSurfaceHeight(): Dp = 48.dp

@Composable
internal fun rememberMeiloXSearchProgress(visible: Boolean): State<Float> =
    animateFloatAsState(if (visible) 1f else 0f, spring(dampingRatio = 1f, stiffness = 195f), label = "Search")

internal fun rememberMeiloXSearchSideMargin(): Density.() -> Dp = { 20.dp }

@Composable
internal fun MeiloXSearchToolbar(
    visible: Boolean,
    progress: State<Float>,
    @Suppress("UNUSED_PARAMETER") sideMargin: Density.() -> Dp,
    @Suppress("UNUSED_PARAMETER") sourceBounds: androidx.compose.runtime.State<androidx.compose.ui.geometry.Rect?>,
    @Suppress("UNUSED_PARAMETER") horizontal: Boolean,
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: (String) -> Unit,
    onCancel: () -> Unit,
    cancelLabel: String,
    placeholder: String,
    focusRequester: FocusRequester,
    autoFocus: Boolean,
    topAligned: Boolean,
    modifier: Modifier,
) {
    if (!visible && progress.value <= 0f) return
    GlasmioSearchToolbar(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = onSearch,
        onCancel = onCancel,
        cancelLabel = cancelLabel,
        placeholder = placeholder,
        focusRequester = focusRequester,
        autoFocus = visible && autoFocus,
        modifier = modifier.fillMaxWidth().padding(horizontal = if (topAligned) 8.dp else 20.dp)
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) },
    )
}
