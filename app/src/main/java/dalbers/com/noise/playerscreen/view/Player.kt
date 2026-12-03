// kept getting a compiler error "Duplicate JVM class name"
// this is the only thing that would fix it
@file:JvmName("PlayerUnique")

package dalbers.com.noise.playerscreen.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.playerscreen.model.PlayerScreenState
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WavesIntensity
import dalbers.com.noise.shared.WhiteNoiseTheme

@Composable
fun Player(
    state: PlayerScreenState,
    modifier: Modifier = Modifier,
    noiseTypeChanged: (NoiseType) -> Unit,
    fadeChanged: (Boolean) -> Unit,
    wavesChanged: (WavesIntensity) -> Unit,
    volumeChanged: (Float) -> Unit,
    onTimerPresetSelected: (Long?) -> Unit,
    onCustomTimerClicked: () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NoiseSelector(state = state.noiseType) {
            noiseTypeChanged(it)
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            PlayerControls(state, fadeChanged, wavesChanged, volumeChanged, onTimerPresetSelected, onCustomTimerClicked)
        }
    }
}

@Composable
private fun PlayerControls(
    state: PlayerScreenState,
    fadeChanged: (Boolean) -> Unit,
    wavesChanged: (WavesIntensity) -> Unit,
    volumeChanged: (Float) -> Unit,
    onTimerPresetSelected: (Long?) -> Unit,
    onCustomTimerClicked: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PlayerSection {
            WavesSelector(
                intensity = state.wavesIntensity,
                onChange = wavesChanged,
            )
        }
        PlayerSection {
            NoiseStateToggle(
                text = stringResource(id = R.string.fade_label),
                checked = state.fadeEnabled,
            ) {
                fadeChanged(it)
            }
        }
        PlayerSection {
            VolumeControl(value = state.volume) {
                volumeChanged(it)
            }
        }
        PlayerSection {
            TimerSelector(
                timerState = state.timerState,
                customTimerMillis = state.customTimerMillis,
                onSelectPreset = onTimerPresetSelected,
                onCustomClicked = onCustomTimerClicked,
            )
        }
    }
}

@Composable
private fun PlayerSection(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(20.dp),
                ).padding(horizontal = 16.dp, vertical = 8.dp),
        content = content,
    )
}

@ThemePreviews
@Composable
private fun PlayerPreview() {
    WhiteNoiseTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Player(
                state =
                    PlayerScreenState.default.copy(
                        noiseType = NoiseType.PINK,
                        wavesIntensity = WavesIntensity.LOW,
                        fadeEnabled = true,
                        volume = 0.7f,
                        timerState = TimerState.Set(durationMillis = 30 * 60_000L, displayedTime = "29:59"),
                    ),
                modifier = Modifier.padding(vertical = 16.dp),
                noiseTypeChanged = {},
                fadeChanged = {},
                wavesChanged = {},
                volumeChanged = {},
                onTimerPresetSelected = {},
                onCustomTimerClicked = {},
            )
        }
    }
}
