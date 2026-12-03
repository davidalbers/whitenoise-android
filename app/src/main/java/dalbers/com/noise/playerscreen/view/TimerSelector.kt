package dalbers.com.noise.playerscreen.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.WhiteNoiseTypography

private const val MINUTE_MILLIS = 60_000L
private const val HOUR_MILLIS = 60 * MINUTE_MILLIS
val defaultOptions: List<Long> =
    listOf(15 * MINUTE_MILLIS, 30 * MINUTE_MILLIS, HOUR_MILLIS, 4 * HOUR_MILLIS)

sealed interface TimerState {
    data object Off : TimerState

    data class Set(
        val durationMillis: Long,
        val displayedTime: String,
    ) : TimerState
}

@Composable
fun TimerSelector(
    timerState: TimerState,
    customTimerMillis: Long?,
    modifier: Modifier = Modifier,
    onSelectPreset: (Long?) -> Unit,
    onCustomClicked: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val selectedMillis = (timerState as? TimerState.Set)?.durationMillis
    val customChipMillis =
        listOfNotNull(selectedMillis, customTimerMillis)
            .firstOrNull { it > 0 && it !in defaultOptions }

    fun select(millis: Long?) {
        if (millis != selectedMillis) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onSelectPreset(millis)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(id = R.string.timer_label),
                style = WhiteNoiseTypography.titleLarge,
            )
            if (timerState is TimerState.Set) {
                Text(
                    text = timerState.displayedTime,
                    style = WhiteNoiseTypography.titleLarge,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            SelectableChip(
                label = stringResource(id = R.string.timer_off),
                selected = selectedMillis == null,
            ) { select(null) }
            defaultOptions.forEach { millis ->
                SelectableChip(
                    label = timerPresetLabel(millis),
                    selected = selectedMillis == millis,
                ) { select(millis) }
            }
            if (customChipMillis != null) {
                SelectableChip(
                    label = timerPresetLabel(customChipMillis),
                    selected = selectedMillis == customChipMillis,
                ) { select(customChipMillis) }
            }
            SelectableChip(
                label = stringResource(id = R.string.timer_custom),
                selected = false,
            ) { onCustomClicked() }
        }
    }
}

@Composable
private fun timerPresetLabel(millis: Long): String {
    val totalMinutes = (millis / MINUTE_MILLIS).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> stringResource(R.string.timer_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(R.string.timer_hours, hours)
        else -> stringResource(R.string.timer_minutes, minutes)
    }
}

@ThemePreviews
@Composable
private fun TimerSelectorOffPreview() {
    WhiteNoiseTheme {
        Surface {
            TimerSelector(
                timerState = TimerState.Off,
                customTimerMillis = null,
                onSelectPreset = {},
                onCustomClicked = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TimerSelectorCustomPreview() {
    WhiteNoiseTheme {
        Surface {
            TimerSelector(
                timerState = TimerState.Set(durationMillis = 90 * MINUTE_MILLIS, displayedTime = "1:23:45"),
                customTimerMillis = 90 * MINUTE_MILLIS,
                onSelectPreset = {},
                onCustomClicked = {},
            )
        }
    }
}
