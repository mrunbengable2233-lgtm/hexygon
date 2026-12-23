/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.github.zly2006.zhihu.ui.platform

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

private const val ANDROID_SYSTEM_GESTURE_EXCLUSION_MAX_HEIGHT_DP = 200

@OptIn(ExperimentalLayoutApi::class)
@Composable
actual fun isSoftwareKeyboardVisible(): Boolean = WindowInsets.isImeVisible

actual fun Modifier.exportTestTagsForUiAutomation(): Modifier = semantics { testTagsAsResourceId = true }

/** Android 每条系统边缘最多允许排除 200dp；高度超出时居中排除，避免右侧进度条误触返回手势。 */
@Composable
actual fun Modifier.readerEdgeGestureExclusion(): Modifier {
    val maxHeightPx = with(LocalDensity.current) { ANDROID_SYSTEM_GESTURE_EXCLUSION_MAX_HEIGHT_DP.dp.toPx() }
    val exclusion = remember(maxHeightPx) {
        { coordinates: LayoutCoordinates ->
            val width = coordinates.size.width.toFloat()
            val height = coordinates.size.height.toFloat()
            if (height <= maxHeightPx) {
                Rect(0f, 0f, width, height)
            } else {
                val top = (height - maxHeightPx) / 2f
                Rect(0f, top, width, top + maxHeightPx)
            }
        }
    }
    return systemGestureExclusion(exclusion)
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) = BackHandler(enabled = enabled, onBack = onBack)

@Composable
actual fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (Float) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) = PredictiveBackHandler(enabled = enabled) { progress ->
    try {
        progress.collect { backEvent ->
            onProgress(backEvent.progress)
        }
        onBack()
    } catch (e: CancellationException) {
        onCancel()
        throw e
    }
}
