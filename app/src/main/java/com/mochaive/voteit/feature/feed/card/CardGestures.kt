package com.mochaive.voteit.feature.feed.card

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput

@Composable
internal fun Modifier.cardGestures(
    enabled: Boolean,
    onDrag: (Offset, Offset) -> Unit,
    onRelease: (Offset) -> Unit,
    onCancel: () -> Unit,
    onLongPress: () -> Unit,
): Modifier {
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)
    val cancel by rememberUpdatedState(onCancel)
    val longPress by rememberUpdatedState(onLongPress)

    if (!enabled) return this
    return pointerInput(Unit) {
        awaitEachGesture {
            // 내부 버튼의 탭은 그대로 두고, 이동이나 길게 누르기로 판정된 입력만 가져옵니다.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var change = down
            var delta = Offset.Zero
            val isDrag = withTimeoutOrNull(LONG_PRESS_MILLIS) {
                do {
                    change = nextChange(down.id) ?: return@withTimeoutOrNull false
                    if (!change.pressed || change.isConsumed) return@withTimeoutOrNull false
                    delta = (change.position - down.position) / density
                } while (!exceedsTouchSlop(delta.x, delta.y))
                true
            }

            when (isDrag) {
                null -> {
                    longPress()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
                true -> {
                    var previous = Offset.Zero
                    while (!change.isConsumed) {
                        change.consume()
                        if (delta != previous) drag(previous, delta)
                        if (!change.pressed) {
                            release(delta)
                            return@awaitEachGesture
                        }
                        previous = delta
                        change = nextChange(down.id) ?: break
                        delta = (change.position - down.position) / density
                    }
                    cancel()
                }
                false -> Unit
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.nextChange(id: PointerId): PointerInputChange? =
    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == id }
