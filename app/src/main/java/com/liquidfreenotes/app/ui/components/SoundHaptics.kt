package com.liquidfreenotes.app.ui.components

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Ultra-low-overhead sound & haptic feedback controller using Android's
 * system SoundEffectConstants & HapticFeedbackConstants (no heavy audio
 * buffers running in background, respects device ringer & user toggles).
 */
class FeedbackController(
    private val view: View,
    private val soundEnabled: () -> Boolean,
    private val hapticsEnabled: () -> Boolean
) {
    fun tap() {
        if (soundEnabled()) view.playSoundEffect(SoundEffectConstants.CLICK)
        if (hapticsEnabled()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm() {
        if (soundEnabled()) view.playSoundEffect(SoundEffectConstants.CLICK)
        if (hapticsEnabled()) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun toggle() {
        if (hapticsEnabled()) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }
}

@Composable
fun rememberFeedbackController(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean
): FeedbackController {
    val view = LocalView.current
    return remember(view, soundEnabled, hapticsEnabled) {
        FeedbackController(
            view = view,
            soundEnabled = { soundEnabled },
            hapticsEnabled = { hapticsEnabled }
        )
    }
}
