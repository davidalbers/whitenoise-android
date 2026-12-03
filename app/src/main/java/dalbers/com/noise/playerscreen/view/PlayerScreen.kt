@file:JvmName("PlayerKt")

package dalbers.com.noise.playerscreen.view

import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.playerscreen.model.PlayerScreenState
import dalbers.com.noise.playerscreen.viewmodel.PlayerScreenViewModel
import dalbers.com.noise.shared.whiteNoiseTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerScreenViewModel,
    onSettingsClicked: () -> Unit,
) {
    val state = viewModel.playerScreenState.observeAsState(initial = PlayerScreenState.default)

    Scaffold(
        topBar = {
            PlayerTopAppBar(onSettingsClicked = onSettingsClicked)
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            Player(
                state = state.value,
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(top = 16.dp, bottom = 140.dp),
                noiseTypeChanged = { viewModel.changeNoiseType(it) },
                fadeChanged = { viewModel.toggleFade(it) },
                wavesChanged = { viewModel.changeWavesIntensity(it) },
                volumeChanged = { viewModel.changeVolume(it) },
                onTimerPresetSelected = { viewModel.selectTimerPreset(it) },
                onCustomTimerClicked = { viewModel.openCustomTimer() },
            )
            val timerState = state.value.timerState
            PlayButton(
                playing = state.value.playing,
                timerText = (timerState as? TimerState.Set)?.displayedTime,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                onClick = { viewModel.togglePlay(!state.value.playing) },
            )
        }
    }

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
