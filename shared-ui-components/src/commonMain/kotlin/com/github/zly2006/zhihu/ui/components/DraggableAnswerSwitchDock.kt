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

package com.github.zly2006.zhihu.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.zly2006.zhihu.i18n.ContentStrings
import com.github.zly2006.zhihu.runtime.platform.rememberSettingsStore
import com.github.zly2006.zhihu.ui.rememberObservedSetting
import com.github.zly2006.zhihu.ui.subscreens.DEFAULT_FAB_OPACITY
import com.github.zly2006.zhihu.ui.subscreens.PREF_FAB_OPACITY

/** 计算贴边上下切换回答双胶囊的总高度，供正文页同步避让留白。 */
fun answerSwitchDockHeight(scale: Float): Dp = floatingControlTouchSize(scale) * 2 + AppDimens.DividerThickness

/**
 * 贴边吸附的上下切换回答双胶囊：松手自动贴合左右边框并收平贴边侧圆角，拖动时恢复完整胶囊形态。
 * 视觉宽度紧凑的同时通过外层热区保证至少 48dp 点击范围。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DraggableAnswerSwitchDock(
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    navigatingToPrevious: Boolean,
    navigatingToNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    preferenceName: String = "buttonSkipAnswer",
    initiallyOnLeft: Boolean = false,
    defaultBottomGap: Dp = 0.dp,
    onDoubleClickNext: (() -> Unit)? = null,
) {
    val settings = rememberSettingsStore()
    val scale = rememberFloatingControlScale()
    val opacityFraction by rememberObservedSetting(settings, PREF_FAB_OPACITY) {
        getInt(PREF_FAB_OPACITY, DEFAULT_FAB_OPACITY).coerceIn(10, 100) / 100f
    }
    val cornerRadius = AppDimens.Space20 * scale
    val visualWidth = (AppDimens.Space40 * scale).coerceAtLeast(36.dp)
    val hitWidth = maxOf(AppDimens.TouchTarget, AppDimens.Space40 * scale)
    val slotHeight = floatingControlTouchSize(scale)
    val totalHeight = answerSwitchDockHeight(scale)
    val iconSize = AppDimens.IconSizeMedium * scale
    val previousInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }

    DraggableFloatingPlacement(
        modifier = modifier,
        preferenceName = preferenceName,
        initiallyOnLeft = initiallyOnLeft,
        animateSnap = true,
        defaultBottomGap = defaultBottomGap,
        edgeMargin = AppDimens.Space16,
        horizontalEdgeMargin = 0.dp,
    ) { draggableModifier, dockedOnRight, isDragging ->
        // 物理左右坐标不随 RTL 镜像，圆角与对齐同步按物理边处理，避免贴边侧圆角反转。
        val shape = when {
            isDragging -> {
                RoundedCornerShape(cornerRadius)
            }

            dockedOnRight -> {
                AbsoluteRoundedCornerShape(
                    topLeft = cornerRadius,
                    bottomLeft = cornerRadius,
                    topRight = 0.dp,
                    bottomRight = 0.dp,
                )
            }

            else -> {
                AbsoluteRoundedCornerShape(
                    topLeft = 0.dp,
                    bottomLeft = 0.dp,
                    topRight = cornerRadius,
                    bottomRight = cornerRadius,
                )
            }
        }
        val dockAlignment = when {
            isDragging -> Alignment.Center
            dockedOnRight -> AbsoluteAlignment.CenterRight
            else -> AbsoluteAlignment.CenterLeft
        }
        val visualContent: @Composable () -> Unit = {
            val contentColor = LocalContentColor.current
            val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f * opacityFraction)
            val slotIndication = contentClickFeedback()
            Column(modifier = Modifier.fillMaxSize().clip(shape)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(slotHeight)
                        .indication(previousInteractionSource, slotIndication),
                    contentAlignment = Alignment.Center,
                ) {
                    if (navigatingToPrevious) {
                        AppSpinner(size = AppDimens.InlineSpinnerSize, color = contentColor)
                    } else {
                        AppVerticalChevron(
                            up = true,
                            contentDescription = null,
                            tint = if (canGoPrevious) contentColor else contentColor.copy(alpha = contentColor.alpha * 0.35f),
                            size = iconSize,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AppDimens.DividerThickness)
                        .background(dividerColor),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(slotHeight)
                        .indication(nextInteractionSource, slotIndication),
                    contentAlignment = Alignment.Center,
                ) {
                    if (navigatingToNext) {
                        AppSpinner(size = AppDimens.InlineSpinnerSize, color = contentColor)
                    } else {
                        AppVerticalChevron(
                            up = false,
                            contentDescription = null,
                            tint = if (canGoNext) contentColor else contentColor.copy(alpha = contentColor.alpha * 0.35f),
                            size = iconSize,
                        )
                    }
                }
            }
        }

        Box(
            modifier = draggableModifier
                .width(hitWidth)
                .height(totalHeight),
        ) {
            val surfaceModifier = Modifier
                .align(dockAlignment)
                .width(visualWidth)
                .fillMaxHeight()
            if (settingSkinIsMiuix()) {
                MiuixFloatingControlSurface(
                    modifier = surfaceModifier,
                    shape = shape,
                    opacityFraction = opacityFraction,
                    content = visualContent,
                )
            } else {
                val containerColor = FloatingActionButtonDefaults.containerColor.copy(alpha = opacityFraction)
                val contentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = opacityFraction)
                Surface(
                    modifier = surfaceModifier.appGlassBlur(shape = shape, tint = containerColor),
                    shape = shape,
                    color = appGlassContainerColor(containerColor),
                    contentColor = contentColor,
                    shadowElevation = if (opacityFraction < 1f) AppDimens.ElevationNone else AppDimens.Space4,
                    content = visualContent,
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(slotHeight)
                        .testTag("answer_switch_previous_button")
                        .semantics { contentDescription = ContentStrings.previousAnswer }
                        .clickable(
                            interactionSource = previousInteractionSource,
                            indication = null,
                            enabled = canGoPrevious && !navigatingToPrevious,
                            role = Role.Button,
                            onClick = onPrevious,
                        ),
                )
                Spacer(Modifier.height(AppDimens.DividerThickness))
                val nextSlotModifier = Modifier
                    .fillMaxWidth()
                    .height(slotHeight)
                    .testTag("answer_switch_next_button")
                    .semantics { contentDescription = ContentStrings.nextAnswer }
                Box(
                    modifier = if (onDoubleClickNext != null) {
                        nextSlotModifier.combinedClickable(
                            interactionSource = nextInteractionSource,
                            indication = null,
                            enabled = canGoNext && !navigatingToNext,
                            role = Role.Button,
                            onClick = onNext,
                            onDoubleClick = onDoubleClickNext,
                        )
                    } else {
                        nextSlotModifier.clickable(
                            interactionSource = nextInteractionSource,
                            indication = null,
                            enabled = canGoNext && !navigatingToNext,
                            role = Role.Button,
                            onClick = onNext,
                        )
                    },
                )
            }
        }
    }
}
