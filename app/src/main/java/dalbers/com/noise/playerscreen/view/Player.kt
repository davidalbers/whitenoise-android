// kept getting a compiler error "Duplicate JVM class name"
// this is the only thing that would fix it
@file:JvmName("PlayerUnique")

package dalbers.com.noise.playerscreen.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.playerscreen.model.PlayerScreenState
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.WavesIntensity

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
    Column {
        NoiseStateToggle(
            text = stringResource(id = R.string.fade_label),
            checked = state.fadeEnabled,
        ) {
            fadeChanged(it)
        }
        WavesSelector(
            intensity = state.wavesIntensity,
            onChange = wavesChanged,
        )
        VolumeControl(value = state.volume) {
            volumeChanged(it)
        }
        TimerSelector(
            timerState = state.timerState,
            customTimerMillis = state.customTimerMillis,
            onSelectPreset = onTimerPresetSelected,
            onCustomClicked = onCustomTimerClicked,
        )
    }
}
