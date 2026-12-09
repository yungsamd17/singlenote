package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Center-aligned top app bar whose container color follows the theme in the
 * same frame as the rest of the screen.
 *
 * Material3's [CenterAlignedTopAppBar] animates its container color with a
 * ~300 ms spring, so on a theme switch the toolbar keeps the old theme while
 * the content repaints instantly. Painting the container here and keeping the
 * bar itself transparent removes that animation without changing the bar's
 * layout or its content colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.centerAlignedTopAppBarColors(),
) {
    Box(Modifier.fillMaxWidth().background(colors.containerColor)) {
        CenterAlignedTopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            colors = colors.copy(containerColor = Color.Transparent),
        )
    }
}
