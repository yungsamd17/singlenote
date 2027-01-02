package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * Expanded-width settings: the hub stays on the left and the open section
 * fills the rest. Compact windows keep the existing push navigation.
 */
@Composable
fun SettingsTwoPane(
    hub: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        BoxPane(
            modifier =
                Modifier
                    .width(SettingsListPaneWidth)
                    .fillMaxHeight()
                    .testTag("settings_list_pane"),
            content = hub,
        )
        BoxPane(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("settings_detail_pane"),
            content = detail,
        )
    }
}

@Composable
private fun BoxPane(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        content()
    }
}
