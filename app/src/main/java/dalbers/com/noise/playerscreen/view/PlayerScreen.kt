@file:JvmName("PlayerKt")

package dalbers.com.noise.playerscreen.view

import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.playerscreen.model.PlayerScreenState
import dalbers.com.noise.playerscreen.viewmodel.PlayerScreenViewModel
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.WavesIntensity
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.whiteNoiseTopAppBarColors

// Window-size breakpoints, matching Material's compact height / expanded-ish width classes.
private val CompactHeight = 480.dp
private val ExpandedWidth = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerScreenViewModel,
    onSettingsClicked: () -> Unit,
) {
    val state = viewModel.playerScreenState.observeAsState(initial = PlayerScreenState.default)

    PlayerScreenContent(
        state = state.value,
        onSettingsClicked = onSettingsClicked,
        noiseTypeChanged = { viewModel.changeNoiseType(it) },
        fadeChanged = { viewModel.toggleFade(it) },
        wavesChanged = { viewModel.changeWavesIntensity(it) },
        volumeChanged = { viewModel.changeVolume(it) },
        onTimerPresetSelected = { viewModel.selectTimerPreset(it) },
        onCustomTimerClicked = { viewModel.openCustomTimer() },
        onPlayClicked = { viewModel.togglePlay(!state.value.playing) },
    )

    if (state.value.showTimerPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissTimerPicker() },
            sheetState = sheetState,
        ) {
            TimerPicker(
                pickerState = state.value.timerPickerState,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(16.dp),
                onChange = { viewModel.updateTimer(it) },
                onSet = { viewModel.setTimer() },
                onCancel = { viewModel.dismissTimerPicker() },
            )
        }
    }
}

@Composable
private fun PlayerScreenContent(
    state: PlayerScreenState,
    onSettingsClicked: () -> Unit,
    noiseTypeChanged: (NoiseType) -> Unit,
    fadeChanged: (Boolean) -> Unit,
    wavesChanged: (WavesIntensity) -> Unit,
    volumeChanged: (Float) -> Unit,
    onTimerPresetSelected: (Long?) -> Unit,
    onCustomTimerClicked: () -> Unit,
    onPlayClicked: () -> Unit,
) {
    Scaffold(
        topBar = {
            PlayerTopAppBar(onSettingsClicked = onSettingsClicked)
        },
    ) { innerPadding ->
        BoxWithConstraints(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            val layout =
                when {
                    maxHeight < CompactHeight -> PlayerLayout.CompactLandscape
                    maxWidth >= ExpandedWidth -> PlayerLayout.Expanded
                    else -> PlayerLayout.Compact
                }
            val timerText = (state.timerState as? TimerState.Set)?.displayedTime
            Player(
                state = state,
                layout = layout,
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (layout == PlayerLayout.Expanded) 16.dp else 0.dp)
                        .padding(top = 16.dp, bottom = 140.dp),
                noiseTypeChanged = noiseTypeChanged,
                fadeChanged = fadeChanged,
                wavesChanged = wavesChanged,
                volumeChanged = volumeChanged,
                onTimerPresetSelected = onTimerPresetSelected,
                onCustomTimerClicked = onCustomTimerClicked,
            )
            PlayButton(
                playing = state.playing,
                timerText = timerText,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (layout == PlayerLayout.CompactLandscape) 4.dp else 24.dp),
                size = if (layout == PlayerLayout.CompactLandscape) 64.dp else 84.dp,
                onClick = onPlayClicked,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerTopAppBar(onSettingsClicked: () -> Unit) {
    TopAppBar(
        colors = whiteNoiseTopAppBarColors(),
        title = {
            Text(stringResource(id = R.string.app_name))
        },
        actions = {
            IconButton({
                onSettingsClicked()
            }) {
                Icon(Icons.Default.Settings, "")
            }
        },
    )
}

// Sizes are window sizes in dp; each one lands in a different PlayerLayout branch.
@Preview(name = "Phone portrait", widthDp = 411, heightDp = 891, showBackground = true)
@Preview(name = "Phone landscape", widthDp = 891, heightDp = 411, showBackground = true)
@Preview(
    name = "Phone landscape dark",
    widthDp = 891,
    heightDp = 411,
    showBackground = true,
    backgroundColor = 0xFF000000,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "Foldable", widthDp = 673, heightDp = 841, showBackground = true)
@Preview(name = "Tablet landscape", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun PlayerScreenLayoutsPreview() {
    WhiteNoiseTheme {
        PlayerScreenContent(
            state =
                PlayerScreenState.default.copy(
                    noiseType = NoiseType.NATURE,
                    wavesIntensity = WavesIntensity.LOW,
                    fadeEnabled = true,
                    volume = 0.7f,
                    timerState = TimerState.Set(durationMillis = 15 * 60_000L, displayedTime = "14:59"),
                ),
            onSettingsClicked = {},
            noiseTypeChanged = {},
            fadeChanged = {},
            wavesChanged = {},
            volumeChanged = {},
            onTimerPresetSelected = {},
            onCustomTimerClicked = {},
            onPlayClicked = {},
        )
    }
}
