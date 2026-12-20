// Material 3 navigation bar following m3.material.io.
// - Default: standard M3 NavigationBar (80dp, surfaceContainer, secondaryContainer indicator).
// - Floating: expressive floating pill using the Miuix liquid-glass capsule recolored with
//   Material 3 tokens.

package com.jiansao.lite

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor

data class MaterialBarItem(
    val label: String,
    val icon: ImageVector,
    val iconPath: String? = null,
)

@Composable
fun MaterialBottomBar(
    items: List<MaterialBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    floating: Boolean,
    backdrop: Backdrop?,
    enableProgressiveBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val index = selectedIndex.coerceIn(0, items.lastIndex)
    if (floating) {
        if (backdrop == null) return
        LiquidMaterialBottomBar(
            items = items,
            selectedIndex = index,
            onSelect = onSelect,
            backdrop = backdrop,
            progressiveBlur = enableProgressiveBlur && isRuntimeShaderSupported(),
            modifier = modifier,
        )
        return
    }

    val scheme = MaterialTheme.colorScheme
    NavigationBar(
        modifier = modifier,
        containerColor = scheme.surfaceContainer.copy(alpha = customBackgroundSurfaceAlpha()),
        tonalElevation = 0.dp,
    ) {
        items.forEachIndexed { itemIndex, item ->
            val selected = itemIndex == index
            NavigationBarItem(
                selected = selected,
                onClick = { if (itemIndex != index) onSelect(itemIndex) },
                icon = {
                    BottomBarIconContent(
                        icon = item.icon,
                        iconPath = item.iconPath,
                        contentDescription = item.label,
                        tint = LocalContentColor.current,
                        size = 20.dp,
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onSecondaryContainer,
                    selectedTextColor = scheme.onSurface,
                    indicatorColor = scheme.secondaryContainer,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun LiquidMaterialBottomBar(
    items: List<MaterialBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    progressiveBlur: Boolean,
    modifier: Modifier,
) {
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        .let { inset -> if (inset != 0.dp) 8.dp + inset else 28.dp }
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        FloatingBottomBar(
            selectedIndex = selectedIndex,
            onSelected = onSelect,
            backdrop = backdrop,
            tabsCount = items.size,
            isBlurEnabled = isRuntimeShaderSupported(),
            progressiveBlur = progressiveBlur,
            accentColor = scheme.primary,
            tabContentColor = scheme.onSurface,
            surfaceContainer = scheme.surfaceContainerHigh,
        ) { activateTab ->
            items.forEachIndexed { itemIndex, item ->
                val selected = selectedIndex == itemIndex
                FloatingBottomBarItem(
                    selected = selected,
                    onClick = { activateTab(itemIndex) },
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp)
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides MiuixLocalContentColor.current
                    ) {
                        BottomBarIconContent(
                            icon = item.icon,
                            iconPath = item.iconPath,
                            contentDescription = item.label,
                            tint = LocalContentColor.current,
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
        }
    }
}

