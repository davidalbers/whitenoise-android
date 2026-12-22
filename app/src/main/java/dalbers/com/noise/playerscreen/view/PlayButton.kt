package dalbers.com.noise.playerscreen.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.WhiteNoiseTypography

private const val PULSE_SCALE = 1.05f

/**
 * Large round play/pause button with the timer countdown underneath, matching iOS.
 * The button gently pulses while playing. [countdownText] fades in and out as it becomes set or null.
 */
@Composable
fun PlayButton(
    playing: Boolean,
    countdownText: String?,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(playing) {
        if (playing) {
            pulse.animateTo(
                targetValue = PULSE_SCALE,
                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            )
        } else {
            pulse.animateTo(1f, tween(300))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        Surface(
            onClick = {
                haptics.performHapticFeedback(
                    if (playing) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                )
                onClick()
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier =
                Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = pulse.value
                        scaleY = pulse.value
                    },
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = playing,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                    label = "playIcon",
                ) { isPlaying ->
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription =
                            stringResource(id = if (isPlaying) R.string.audio_pause else R.string.play_audio),
                        modifier = Modifier.size(size * 4 / 7),
                    )
                }
            }
        }
        AnimatedContent(
            targetState = countdownText,
            contentKey = { it != null },
            transitionSpec = { (fadeIn(tween(400)) togetherWith fadeOut(tween(400))).using(null) },
            contentAlignment = Alignment.Center,
            label = "countdown",
            modifier = Modifier.height(20.dp),
        ) { text ->
            Text(
                text = text.orEmpty(),
                style = WhiteNoiseTypography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun PlayButtonPausedPreview() {
    WhiteNoiseTheme {
        Surface {
            PlayButton(playing = false, countdownText = null) {}
        }
    }
}

@ThemePreviews
@Composable
private fun PlayButtonPlayingPreview() {
    WhiteNoiseTheme {
        Surface {
            PlayButton(playing = true, countdownText = "0:14:59") {}
        }
    }
}
