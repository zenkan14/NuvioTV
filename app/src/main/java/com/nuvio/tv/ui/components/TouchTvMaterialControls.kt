@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardGlow
import androidx.tv.material3.CardScale
import androidx.tv.material3.CardShape
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceGlow
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.Glow
import androidx.tv.material3.SelectableSurfaceBorder
import androidx.tv.material3.SelectableSurfaceColors
import androidx.tv.material3.SelectableSurfaceGlow
import androidx.tv.material3.SelectableSurfaceScale
import androidx.tv.material3.SelectableSurfaceShape
import androidx.tv.material3.SurfaceColors
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.TabColors
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRowScope
import androidx.tv.material3.Button as TvButton
import androidx.tv.material3.Card as TvCard
import androidx.tv.material3.IconButton as TvIconButton
import androidx.tv.material3.Surface as TvSurface
import androidx.tv.material3.Tab as TvTab

@Composable
fun TouchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = androidx.tv.material3.ButtonDefaults.scale(),
    glow: ButtonGlow = androidx.tv.material3.ButtonDefaults.glow(),
    shape: ButtonShape = androidx.tv.material3.ButtonDefaults.shape(),
    colors: ButtonColors = androidx.tv.material3.ButtonDefaults.colors(),
    tonalElevation: Dp = 0.dp,
    border: ButtonBorder = androidx.tv.material3.ButtonDefaults.border(),
    contentPadding: PaddingValues = androidx.tv.material3.ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    TvButton(
        onClick = onClick,
        modifier = modifier.touchAction(enabled, onClick, onLongClick),
        onLongClick = onLongClick,
        enabled = enabled,
        scale = scale,
        glow = glow,
        shape = shape,
        colors = colors,
        tonalElevation = tonalElevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TouchCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: CardShape = androidx.tv.material3.CardDefaults.shape(),
    colors: CardColors = androidx.tv.material3.CardDefaults.colors(),
    scale: CardScale = androidx.tv.material3.CardDefaults.scale(),
    border: CardBorder = androidx.tv.material3.CardDefaults.border(),
    glow: CardGlow = androidx.tv.material3.CardDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    TvCard(
        onClick = onClick,
        modifier = modifier.touchAction(true, onClick, onLongClick),
        onLongClick = onLongClick,
        shape = shape,
        colors = colors,
        scale = scale,
        border = border,
        glow = glow,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TouchIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = androidx.tv.material3.IconButtonDefaults.scale(),
    glow: ButtonGlow = androidx.tv.material3.IconButtonDefaults.glow(),
    shape: ButtonShape = androidx.tv.material3.IconButtonDefaults.shape(),
    colors: ButtonColors = androidx.tv.material3.IconButtonDefaults.colors(),
    border: ButtonBorder = androidx.tv.material3.IconButtonDefaults.border(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) {
    TvIconButton(
        onClick = onClick,
        modifier = modifier.touchAction(enabled, onClick, onLongClick),
        onLongClick = onLongClick,
        enabled = enabled,
        scale = scale,
        glow = glow,
        shape = shape,
        colors = colors,
        border = border,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TouchSurface(
    modifier: Modifier = Modifier,
    tonalElevation: Dp = 0.dp,
    shape: Shape = SurfaceDefaults.shape,
    colors: SurfaceColors = SurfaceDefaults.colors(),
    border: Border = SurfaceDefaults.border,
    glow: Glow = SurfaceDefaults.glow,
    content: @Composable BoxScope.() -> Unit
) {
    TvSurface(
        modifier = modifier,
        tonalElevation = tonalElevation,
        shape = shape,
        colors = colors,
        border = border,
        glow = glow,
        content = content
    )
}

@Composable
fun TouchSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    tonalElevation: Dp = 0.dp,
    shape: ClickableSurfaceShape = androidx.tv.material3.ClickableSurfaceDefaults.shape(),
    colors: ClickableSurfaceColors = androidx.tv.material3.ClickableSurfaceDefaults.colors(),
    scale: ClickableSurfaceScale = androidx.tv.material3.ClickableSurfaceDefaults.scale(),
    border: ClickableSurfaceBorder = androidx.tv.material3.ClickableSurfaceDefaults.border(),
    glow: ClickableSurfaceGlow = androidx.tv.material3.ClickableSurfaceDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) {
    TvSurface(
        onClick = onClick,
        modifier = modifier.touchAction(enabled, onClick, onLongClick),
        onLongClick = onLongClick,
        enabled = enabled,
        tonalElevation = tonalElevation,
        shape = shape,
        colors = colors,
        scale = scale,
        border = border,
        glow = glow,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TouchSurface(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    tonalElevation: Dp = 0.dp,
    shape: SelectableSurfaceShape = androidx.tv.material3.SelectableSurfaceDefaults.shape(),
    colors: SelectableSurfaceColors = androidx.tv.material3.SelectableSurfaceDefaults.colors(),
    scale: SelectableSurfaceScale = androidx.tv.material3.SelectableSurfaceDefaults.scale(),
    border: SelectableSurfaceBorder = androidx.tv.material3.SelectableSurfaceDefaults.border(),
    glow: SelectableSurfaceGlow = androidx.tv.material3.SelectableSurfaceDefaults.glow(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit
) {
    TvSurface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.touchAction(enabled, onClick, onLongClick),
        enabled = enabled,
        onLongClick = onLongClick,
        tonalElevation = tonalElevation,
        shape = shape,
        colors = colors,
        scale = scale,
        border = border,
        glow = glow,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun TabRowScope.TouchTab(
    selected: Boolean,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    colors: TabColors = TabDefaults.pillIndicatorTabColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    TvTab(
        selected = selected,
        onFocus = onFocus,
        modifier = modifier.touchAction(enabled, onClick, null),
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

private fun Modifier.touchAction(
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
): Modifier = pointerInput(enabled, onClick, onLongClick) {
    if (enabled) {
        detectTapGestures(
            onTap = { onClick() },
            onLongPress = onLongClick?.let { callback -> { _ -> callback() } }
        )
    }
}
