package com.mochaive.voteit.feature.feed.card

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Question

private const val ShownKey = "direction_guide_shown"
private const val NudgeMillis = 200

internal class DirectionGuide {
    private val motion = Animatable(Offset.Zero, Offset.VectorConverter)
    private var running by mutableStateOf(false)
    var stopped by mutableStateOf(false)
        private set

    val offset: Offset get() = if (running && !stopped) motion.value else Offset.Zero

    /** 안내가 움직이는 중인지. 이동안 선택지를 보여 줍니다 (PRD 5.6). */
    val playing: Boolean get() = running && !stopped

    suspend fun play(question: Question) {
        running = true
        try {
            question.options.forEach { option ->
                val target = when (option.direction) {
                    Direction.LEFT -> Offset(-HIGHLIGHT_START_DP, 0f)
                    Direction.RIGHT -> Offset(HIGHLIGHT_START_DP, 0f)
                    Direction.UP -> Offset(0f, -HIGHLIGHT_START_DP)
                    Direction.DOWN -> Offset(0f, HIGHLIGHT_START_DP)
                }
                motion.animateTo(target, tween(NudgeMillis))
                motion.animateTo(Offset.Zero, tween(NudgeMillis))
            }
        } finally {
            running = false
        }
    }

    fun stop() {
        if (running) stopped = true
    }

    fun touchModifier(): Modifier = if (running && !stopped) {
        Modifier.pointerInput(this) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                stop()
            }
        }
    } else Modifier
}

@Composable
internal fun rememberDirectionGuide(question: Question?): DirectionGuide {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("feed", Context.MODE_PRIVATE) }
    val guide = remember(preferences) { DirectionGuide() }
    LaunchedEffect(guide, question?.id, guide.stopped) {
        if (question != null && !guide.stopped && !preferences.getBoolean(ShownKey, false)) {
            preferences.edit().putBoolean(ShownKey, true).apply()
            guide.play(question)
        }
    }
    return guide
}
