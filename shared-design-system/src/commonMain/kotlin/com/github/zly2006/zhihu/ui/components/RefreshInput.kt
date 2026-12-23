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

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

private val NoOpMouseRefreshConnection = object : NestedScrollConnection {}
private const val MOUSE_PULL_DRAG_MULTIPLIER = 2f
private val MOUSE_PULL_THRESHOLD_DP = 80.dp

/** 兼容 Android 外接鼠标/触控板按下时 `buttonState == 0` 的情况，同时排除右键、中键与侧键。 */
fun PointerEvent.isMousePrimaryActive(change: PointerInputChange): Boolean =
    change.pressed && (
        buttons.isPrimaryPressed ||
            (!buttons.isSecondaryPressed && !buttons.isTertiaryPressed && !buttons.isBackPressed && !buttons.isForwardPressed)
    )

fun PointerEvent.isMousePrimaryRelease(change: PointerInputChange): Boolean =
    !change.pressed && type == PointerEventType.Release && change.changedToUp() && !buttons.isPrimaryPressed

internal class MouseRefreshGestureToken {
    var triggered = false
    var suppressRefresh = false
}

internal class MouseRefreshGestureGuard {
    private var activeToken: MouseRefreshGestureToken? = null

    fun begin(): MouseRefreshGestureToken = MouseRefreshGestureToken().also {
        activeToken = it
    }

    fun isActive(token: MouseRefreshGestureToken): Boolean = activeToken === token

    fun end(token: MouseRefreshGestureToken) {
        if (activeToken === token) activeToken = null
    }

    fun tryTrigger(action: () -> Unit) {
        val token = activeToken
        if (token != null) {
            if (token.suppressRefresh || token.triggered) return
            token.triggered = true
        }
        action()
    }
}

/** M3 的 UserInput 还包含滚轮、键盘；只让一次接触或有起止的原生 Pan 积累下拉距离。 */
@Composable
internal fun Modifier.filterIndirectRefreshScroll(allowMouseDrag: Boolean = false): Modifier {
    val gate = remember {
        object : NestedScrollConnection {
            var direct = false

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (!direct && source == NestedScrollSource.UserInput && available.y > 0f) Offset(0f, available.y) else Offset.Zero
        }
    }
    val currentAllowMouseDrag by rememberUpdatedState(allowMouseDrag)
    return nestedScroll(gate)
        .onPreviewKeyEvent {
            gate.direct = false
            false
        }.pointerInput(gate) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> gate.direct = event.changes.any { it.pressed && (currentAllowMouseDrag || it.type != PointerType.Mouse) }
                        PointerEventType.PanStart -> gate.direct = true
                        PointerEventType.Scroll -> gate.direct = false
                    }
                }
            }
        }
}

/**
 * 列表容器默认忽略鼠标左键拖拽；开启外接鼠标拖动刷新后，
 * 仅在列表位于顶部、窗口聚焦且主键按下时把未消费的纵向拖拽桥接到当前皮肤的原生下拉刷新连接。
 */
@Composable
internal fun Modifier.mouseDragPullToRefresh(
    enabled: Boolean,
    isRefreshing: Boolean,
    isAtTop: () -> Boolean,
    gestureGuard: MouseRefreshGestureGuard,
    onPullProgressChange: ((Float) -> Unit)? = null,
    onFallbackRefresh: () -> Unit,
): Modifier {
    if (!enabled) return this
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val mouseSlopPx = with(density) { AppDimens.Space6.toPx() }
    val thresholdPx = with(density) { MOUSE_PULL_THRESHOLD_DP.toPx() }
    val scope = rememberCoroutineScope()
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    val currentIsAtTop by rememberUpdatedState(isAtTop)
    val currentOnPullProgressChange by rememberUpdatedState(onPullProgressChange)
    val currentOnFallbackRefresh by rememberUpdatedState(onFallbackRefresh)
    val dispatcher = remember { NestedScrollDispatcher() }
    return nestedScroll(NoOpMouseRefreshConnection, dispatcher)
        .pointerInput(dispatcher, window.isWindowFocused) {
            if (!window.isWindowFocused) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    if (down.type != PointerType.Mouse ||
                        currentEvent.type != PointerEventType.Press ||
                        !currentEvent.isMousePrimaryActive(down) ||
                        !window.isWindowFocused ||
                        currentIsRefreshing
                    ) {
                        continue
                    }

                    var dragging = false
                    var rejected = false
                    var released = false
                    var pulledPx = 0f
                    var token: MouseRefreshGestureToken? = null
                    try {
                        while (true) {
                            val pass = if (dragging) PointerEventPass.Initial else PointerEventPass.Main
                            val event = awaitPointerEvent(pass)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!window.isWindowFocused) {
                                if (dragging) change.consume()
                                break
                            }
                            if (!change.pressed) {
                                released = event.isMousePrimaryRelease(change)
                                if (dragging) change.consume()
                                break
                            }
                            if (!event.isMousePrimaryActive(change)) {
                                if (dragging) change.consume()
                                break
                            }
                            if (rejected) continue
                            if (!dragging && change.isConsumed) {
                                rejected = true
                                continue
                            }
                            if (event.type != PointerEventType.Move) continue

                            if (!dragging) {
                                val totalDx = change.position.x - down.position.x
                                val totalDy = change.position.y - down.position.y
                                if (abs(totalDy) <= mouseSlopPx && abs(totalDx) <= mouseSlopPx) {
                                    continue
                                }
                                if (abs(totalDx) >= abs(totalDy) || totalDy <= 0f || currentIsRefreshing || !currentIsAtTop()) {
                                    rejected = true
                                    continue
                                }
                                dragging = true
                                token = gestureGuard.begin()
                                change.consume()
                                val dragDelta = totalDy - mouseSlopPx
                                pulledPx = (pulledPx + dragDelta).coerceAtLeast(0f)
                                if (thresholdPx > 0f) {
                                    currentOnPullProgressChange?.invoke((pulledPx / thresholdPx).coerceIn(0f, 1.25f))
                                }
                                val scaledDelta = dragDelta * MOUSE_PULL_DRAG_MULTIPLIER
                                val pre = dispatcher.dispatchPreScroll(Offset(0f, scaledDelta), NestedScrollSource.UserInput)
                                dispatcher.dispatchPostScroll(pre, Offset(0f, scaledDelta - pre.y), NestedScrollSource.UserInput)
                            } else {
                                val deltaY = change.positionChange().y
                                change.consume()
                                if (deltaY != 0f) {
                                    pulledPx = (pulledPx + deltaY).coerceAtLeast(0f)
                                    if (thresholdPx > 0f) {
                                        currentOnPullProgressChange?.invoke((pulledPx / thresholdPx).coerceIn(0f, 1.25f))
                                    }
                                    val scaledDelta = deltaY * MOUSE_PULL_DRAG_MULTIPLIER
                                    val pre = dispatcher.dispatchPreScroll(Offset(0f, scaledDelta), NestedScrollSource.UserInput)
                                    dispatcher.dispatchPostScroll(pre, Offset(0f, scaledDelta - pre.y), NestedScrollSource.UserInput)
                                }
                            }
                        }
                    } finally {
                        if (dragging) {
                            currentOnPullProgressChange?.invoke(0f)
                        }
                        val activeToken = token
                        if (dragging && activeToken != null) {
                            val shouldTrigger = released && window.isWindowFocused && pulledPx >= thresholdPx
                            if (!shouldTrigger) {
                                activeToken.suppressRefresh = true
                                // 失焦、取消或未达阈值时清掉已拉出的距离，避免原生下拉刷新误提交。
                                dispatcher.dispatchPreScroll(Offset(0f, -10_000f), NestedScrollSource.UserInput)
                            }
                            scope.launch {
                                try {
                                    val preFling = dispatcher.dispatchPreFling(Velocity.Zero)
                                    dispatcher.dispatchPostFling(preFling, Velocity.Zero)
                                    if (shouldTrigger &&
                                        window.isWindowFocused &&
                                        !activeToken.triggered &&
                                        gestureGuard.isActive(activeToken)
                                    ) {
                                        dispatcher.dispatchPreScroll(Offset(0f, -10_000f), NestedScrollSource.UserInput)
                                        currentOnFallbackRefresh()
                                    }
                                } finally {
                                    gestureGuard.end(activeToken)
                                }
                            }
                        } else if (activeToken != null) {
                            gestureGuard.end(activeToken)
                        }
                    }
                }
            }
        }
}
