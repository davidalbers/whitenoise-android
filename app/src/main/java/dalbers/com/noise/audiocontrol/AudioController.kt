package dalbers.com.noise.audiocontrol

import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import dalbers.com.noise.playerscreen.view.defaultOptions
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

/**
 * This is the interval at which the volume timer updates.
 * There doesn't seem to be a performance hit at this interval
 * and it's fast enough that I can't hear it.
 */
const val TICK_PERIOD: Long = 100

/**
 * Use this instead of decreaseLength if no timer exists.
 */
val DEFAULT_DECREASE_LENGTH = TimeUnit.HOURS.toMillis(1)

/**
 * If using fade, the min volume will be the max multiplied by this value.
 * Waves use [WavesIntensity.minVolumePercent] instead.
 */
const val FADE_MIN_VOLUME_PERCENT = .2f

data class SoundState(
    val fadeEnabled: Boolean,
    val wavesIntensity: WavesIntensity,
    val timerMillisLeft: Long,
    val noiseType: NoiseType,
    val playing: Boolean,
    val volume: Float,
    val timerLengthMillis: Long = 0L,
    val customTimerMillis: Long? = null,
) {
    companion object {
        val default =
            SoundState(
                fadeEnabled = false,
                wavesIntensity = WavesIntensity.OFF,
                timerMillisLeft = 0L,
                noiseType = NoiseType.WHITE,
                playing = false,
                volume = 1f,
            )
    }
}

@Singleton
class AudioController @Inject constructor(
    private val player: AudioPlayer,
    private val audioFocusManager: AudioFocusManager,
    private val looper: Looper,
    private val userPreferences: UserPreferences,
    private val coroutineScope: CoroutineScope,
) {
    private var _stateFlow = MutableStateFlow(SoundState.default)
    var stateFlow: StateFlow<SoundState> = _stateFlow
    private var volume = 1f
    private var oscillatingDown = true
    private var countDownTimer: CountDownTimer? = null

    /**
     * If the player loses focus and it was playing, then set this true.
     * When and if we regain focus, you know to start playing again if this is true.
     */
    private var startPlayingWhenFocusRegained = false
    private val handler = Handler(looper)

    fun setNoiseType(noiseType: NoiseType) {
        userPreferences.lastUsedColor = noiseType
        applyNoiseType(noiseType)
    }

    fun setFade(enabled: Boolean) {
        userPreferences.lastUsedFade = enabled
        applyFade(enabled)
    }

    fun setWavesIntensity(intensity: WavesIntensity) {
        userPreferences.wavesIntensity = intensity
        applyWavesIntensity(intensity)
    }

    fun setVolume(volume: Float) {
        userPreferences.lastUsedVolume = volume
        applyVolume(volume)
    }

    fun setNewTimer(millis: Long) {
        userPreferences.timerEnabled = millis > 0L
        if (millis > 0L) {
            userPreferences.lastTimerTimeMillis = millis
            if (millis !in defaultOptions) {
                userPreferences.customTimerMillis = millis
                _stateFlow.value = _stateFlow.value.copy(customTimerMillis = millis)
            }
        }
        applyTimer(millis)
    }

    fun restoreSavedTimer() {
        val state = _stateFlow.value
        if (state.timerMillisLeft == 0L && !state.playing && userPreferences.timerEnabled) {
            applyTimer(userPreferences.lastTimerTimeMillis)
        }
    }

    private fun restoreSavedSettings() {
        applyNoiseType(userPreferences.lastUsedColor)
        applyVolume(userPreferences.lastUsedVolume)
        applyWavesIntensity(userPreferences.wavesIntensity)
        applyFade(userPreferences.lastUsedFade)
        _stateFlow.value =
            _stateFlow.value.copy(customTimerMillis = userPreferences.customTimerMillis.takeIf { it > 0L })
        restoreSavedTimer()
    }

    private fun applyNoiseType(noiseType: NoiseType) {
        _stateFlow.value = _stateFlow.value.copy(noiseType = noiseType)
        setFile(noiseType)
    }

    private fun applyFade(fadeEnabled: Boolean) {
        _stateFlow.value = _stateFlow.value.copy(fadeEnabled = fadeEnabled)
        if (!fadeEnabled) {
            if (!_stateFlow.value.wavesIntensity.enabled) {
                volume = _stateFlow.value.volume
                player.setVolume(volume)
            }
            maxVolume = _stateFlow.value.volume
        }
    }

    private fun applyWavesIntensity(intensity: WavesIntensity) {
        _stateFlow.value = _stateFlow.value.copy(wavesIntensity = intensity)
        waveMinVolume = _stateFlow.value.volume * intensity.minVolumePercent
        if (!intensity.enabled) {
            volume = min(_stateFlow.value.volume, maxVolume)
            player.setVolume(volume)
        }
    }

    /**
     * One complete oscillation from left to right will happen in this interval.
     */
    private var oscillatePeriod: Int = 8000

    /**
     * Value for how long the sound will be decreasing.
     * It should go from max to min in this time period.
     * Ideally, this is == timer time.
     */
    private var decreaseLength: Long = -1

    /**
     * Value for the maximum allowable volume given the current state.
     * If you're only using oscillate, this should be == initialVolume.
     * If you're using decrease, this will decrease over time.
     */
    private var maxVolume = 1.0f

    private fun applyVolume(volume: Float) {
        maxVolume = volume
        this.volume = volume
        fadeMinVolume = volume * FADE_MIN_VOLUME_PERCENT
        waveMinVolume = volume * _stateFlow.value.wavesIntensity.minVolumePercent
        oscillatingDown = true
        _stateFlow.value = _stateFlow.value.copy(volume = volume)
        player.setVolume(maxVolume)
    }

    private var fadeMinVolume = FADE_MIN_VOLUME_PERCENT

    private var waveMinVolume = 1f

    init {
        val volumeChangerTimer = Timer()
        volumeChangerTimer.schedule(
            object : TimerTask() {
                override fun run() {
                    handler.post { tick() }
                }
            },
            0,
            TICK_PERIOD,
        )
        coroutineScope.launch {
            audioFocusManager.focusState.collect {
                onAudioFocusChange(it)
            }
        }
        restoreSavedSettings()
    }

    fun tick() {
        oscillatePeriod = userPreferences.waveIntervalMillis()
        val state = _stateFlow.value
        if (player.isPlaying()) {
            when {
                state.wavesIntensity.enabled && state.fadeEnabled -> waveAndFadeForTick()
                state.wavesIntensity.enabled -> waveForTick()
                state.fadeEnabled -> fadeForTick()
            }
            player.setVolume(volume)
        }
    }

    private fun setFile(noiseType: NoiseType) {
        player.setFile(noiseType.soundFile)
        player.setVolume(maxVolume)
    }

    fun pause() {
        player.pause()
        _stateFlow.value = _stateFlow.value.copy(playing = false)
        volume = _stateFlow.value.volume
        maxVolume = volume
        player.setVolume(maxVolume)
        audioFocusManager.abandon()
    }

    fun play() {
        player.play()
        countDownTimer?.start()
        _stateFlow.value = _stateFlow.value.copy(playing = true)
        if (!userPreferences.playOver()) {
            // every time we start playing, we have to request audio focus and listen for other
            // apps also listening for focus with the focusChangeListener
            audioFocusManager.request()
        }
    }

    fun resumeTimer() {
        applyTimer(_stateFlow.value.timerMillisLeft, _stateFlow.value.timerLengthMillis)
    }

    /**
     * Set a CountDownTimer for playing audio.
     * @param millis time to play audio, in ms
     */
    private fun applyTimer(
        millis: Long,
        lengthMillis: Long = millis,
    ) {
        _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = millis, timerLengthMillis = lengthMillis)
        decreaseLength = millis
        countDownTimer?.cancel()
        if (millis == 0L) return
        countDownTimer =
            object : CountDownTimer(millis, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = millisUntilFinished)
                }

                override fun onFinish() {
                    _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = 0)
                    pause()
                }
            }.apply {
                if (_stateFlow.value.playing) {
                    start()
                }
            }
    }

    /**
     * Cancel timer, but don't clear any data about it (e.g. time left).
     */
    fun cancelTimer() {
        countDownTimer?.cancel()
    }

    /**
     * Cancel timer and clear any data about it (e.g. time left).
     */
    fun stopTimer() {
        cancelTimer()
        decreaseLength = -1
        _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = 0)
    }

    private fun fadeForTick() {
        fadeMaxVolumeForTick()
        volume = maxVolume
    }

    /**
     * Based on the minimum volume and clock interval, decrease the volume the appropriate amount
     * for this clock tick.
     */
    private fun fadeMaxVolumeForTick() {
        if (maxVolume > fadeMinVolume) {
            val actualDecreaseLength = if (decreaseLength == -1L) DEFAULT_DECREASE_LENGTH else decreaseLength
            if (actualDecreaseLength == 0L) return
            val delta = -1 * (_stateFlow.value.volume - fadeMinVolume) / (actualDecreaseLength / TICK_PERIOD)
            maxVolume += delta
        }
    }

    private fun waveAndFadeForTick() {
        fadeMaxVolumeForTick()
        waveForTick()
    }

    /**
     * Oscillate volume from maxVolume to [waveMinVolume].
     * Going from max to min to max takes 'oscillatePeriod' milliseconds.
     */
    private fun waveForTick() {
        // maxVolume can be less than waveMinVolume due to fade
        val trough = min(waveMinVolume, maxVolume)
        var delta = (maxVolume - trough) / (oscillatePeriod / 2 / TICK_PERIOD)
        if (oscillatingDown) {
            delta *= -1
        }
        volume += delta
        if (volume <= trough) {
            volume = trough
            oscillatingDown = false
        }
        if (volume >= maxVolume) {
            volume = maxVolume
            oscillatingDown = true
        }
    }

    /**
     * Handles audio focus changes. By default, the app will pause when it looses focus and start
     * again when it regains focus (when lost for a short period). The user has the ability to
     * disable this functionality.
     */
    private fun onAudioFocusChange(focusState: AudioFocusState) {
        if (focusState == AudioFocusState.FOCUS_GAINED && startPlayingWhenFocusRegained) {
            play()
            startPlayingWhenFocusRegained = false
        } else if (!userPreferences.playOver() && focusState != AudioFocusState.FOCUS_GAINED && _stateFlow.value.playing) {
            // we lost audio focus, stop playing
            pause()
            if (focusState == AudioFocusState.FOCUS_LOST_TRANSIENT) {
                // in these cases, we can expect to get audio back soon
                startPlayingWhenFocusRegained = true
            }
        }
    }
}
