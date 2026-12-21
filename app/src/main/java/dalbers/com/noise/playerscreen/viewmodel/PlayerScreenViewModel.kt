package dalbers.com.noise.playerscreen.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dalbers.com.noise.audiocontrol.AudioController
import dalbers.com.noise.audiocontrol.SoundState
import dalbers.com.noise.playerscreen.model.PlayerScreenState
import dalbers.com.noise.playerscreen.view.TimerPickerState
import dalbers.com.noise.playerscreen.view.TimerState
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerScreenViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val audioController: AudioController,
) : ViewModel() {
    private var _playerScreenState = MutableLiveData(PlayerScreenState.default)
    val playerScreenState: LiveData<PlayerScreenState> = _playerScreenState

    init {
        audioController.restoreSavedTimer()

        viewModelScope.launch {
            audioController.stateFlow.collect {
                _playerScreenState.value = mapSoundStateToPlayerScreenState(it)
            }
        }
    }

    private fun mapSoundStateToPlayerScreenState(soundState: SoundState): PlayerScreenState {
        val previous = _playerScreenState.value ?: PlayerScreenState.default
        return previous.copy(
            noiseType = soundState.noiseType,
            fadeEnabled = soundState.fadeEnabled,
            playing = soundState.playing,
            wavesIntensity = soundState.wavesIntensity,
            volume = soundState.volume,
            customTimerMillis = soundState.customTimerMillis,
            timerState =
                if (soundState.timerMillisLeft > 0L) {
                    TimerState.Set(
                        durationMillis = soundState.timerLengthMillis,
                        displayedTime = soundState.timerMillisLeft.millisToTimerState(),
                    )
                } else {
                    TimerState.Off
                },
        )
    }

    fun changeNoiseType(noiseType: NoiseType) = audioController.setNoiseType(noiseType)

    fun toggleFade(enabled: Boolean) = audioController.setFade(enabled)

    fun changeWavesIntensity(intensity: WavesIntensity) = audioController.setWavesIntensity(intensity)

    fun changeVolume(newVolume: Float) = audioController.setVolume(newVolume)

    fun updateTimer(timerChange: Int) {
        val timerTimeState = _playerScreenState.value?.timerPickerState ?: return
        val oldTimerMinutes =
            timerTimeState.minutes +
                timerTimeState.minutesTens * 10 +
                timerTimeState.hours * 60
        val newTimerMinutes = oldTimerMinutes + timerChange
        if (newTimerMinutes < 0) return
        _playerScreenState.value =
            _playerScreenState.value?.copy(
                timerPickerState = newTimerMinutes.minutesToTimerPickerState(),
            )
    }

    fun selectTimerPreset(durationMillis: Long?) = audioController.setNewTimer(durationMillis?.coerceAtLeast(0L) ?: 0L)

    fun openCustomTimer() {
        _playerScreenState.value =
            _playerScreenState.value?.copy(
                showTimerPicker = true,
                timerPickerState = userPreferences.lastTimerTimeMillis.millisToTimerPickerState(),
            )
    }

    fun setTimer() {
        if (_playerScreenState.value?.showTimerPicker != true) return
        val durationMillis = _playerScreenState.value?.timerPickerState?.toMillis() ?: return
        _playerScreenState.value = _playerScreenState.value?.copy(showTimerPicker = false)
        audioController.setNewTimer(durationMillis)
    }

    fun dismissTimerPicker() {
        _playerScreenState.value = _playerScreenState.value?.copy(showTimerPicker = false)
    }

    fun togglePlay(playing: Boolean) {
        if (playing) {
            audioController.play()
        } else {
            audioController.pause()
        }
    }
}

private fun Long.millisToTimerState(): String {
    val seconds = (this / 1000).toInt()
    return seconds.secondsToString()
}

private fun Long.millisToTimerPickerState(): TimerPickerState = (this / 60000L).toInt().minutesToTimerPickerState()

private fun Int.minutesToTimerPickerState(): TimerPickerState =
    TimerPickerState(
        hours = this / 60,
        minutesTens = this % 60 / 10,
        minutes = this % 60 % 10,
    )

private fun TimerPickerState.toMillis(): Long =
    (
        hours * 60 * 60L +
            minutesTens * 10 * 60L +
            minutes * 60L
    ) * 1000

private fun Int.secondsToString(): String {
    val hours = this / 60 / 60
    val minutes = (this / 60) % 60
    val seconds = (this % 60) % 60
    return "$hours:${minutes.withTensPadding()}:${seconds.withTensPadding()}"
}

private fun Int.withTensPadding(): String = if (this < 10) "0$this" else toString()
