package com.mamxanh.app.core.components.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.bp

enum class ForestSetting { HOME, GARDEN, TREE }

/** Lightweight botanical gradient backdrop without legacy full-bleed bitmap resources. */
@Composable
fun GardenForestScene(
    modifier: Modifier = Modifier,
    showStream: Boolean = true,
    @Suppress("UNUSED_PARAMETER") setting: ForestSetting = if (showStream) ForestSetting.HOME else ForestSetting.TREE,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bp.bg, bp.surface))),
    )
}

@Preview(name = "Reference forest environment", widthDp = 360, heightDp = 800)
@Composable
fun GardenForestScenePreview() {
    GardenForestScene(Modifier.fillMaxSize())
}
