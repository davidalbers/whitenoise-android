package dalbers.com.noise.audiocontrol

import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import dalbers.com.noise.playerscreen.view.defaultOptions
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * This is the interval at which the volume timer updates.
 * There doesn't seem to be a performance hit at this interval
 * and it's fast enough that I can't hear it.
 */
const val TICK_PERIOD: Long = 100

val DEFAULT_FADE_LENGTH = TimeUnit.HOURS.toMillis(1)

val TIMER_STEP_MILLIS = TimeUnit.MINUTES.toMillis(5)
val MAX_TIMER_MILLIS = TimeUnit.HOURS.toMillis(12)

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
    val timerEndsAtElapsedMillis: Long? = null,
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
    private var ticking = false
    private val tickRunnable =
        object : Runnable {
            override fun run() {
                tick()
                handler.postDelayed(this, TICK_PERIOD)
            }
        }

    fun setNoiseType(noiseType: NoiseType) {
        userPreferences.lastUsedColor = noiseType
        applyNoiseType(noiseType)
    }

    fun setFade(enabled: Boolean) {
        userPreferences.lastUsedFade = enabled
        applyFade(enabled)
    }

    fun toggleFade() = setFade(!_stateFlow.value.fadeEnabled)

    fun setWavesIntensity(intensity: WavesIntensity) {
        userPreferences.wavesIntensity = intensity
        applyWavesIntensity(intensity)
    }

    fun toggleWaves() =
        setWavesIntensity(
            if (_stateFlow.value.wavesIntensity.enabled) WavesIntensity.OFF else userPreferences.lastEnabledWavesIntensity,
        )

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

    fun stepTimer(direction: Int) {
        val current = _stateFlow.value.timerMillisLeft
        val rounded = (current + TIMER_STEP_MILLIS / 2) / TIMER_STEP_MILLIS * TIMER_STEP_MILLIS
        val newMillis = (rounded + direction.sign * TIMER_STEP_MILLIS).coerceIn(0L, MAX_TIMER_MILLIS)
        if (newMillis != current) setNewTimer(newMillis)
    }

    fun resetTimer() {
        applyTimer(if (userPreferences.timerEnabled) userPreferences.lastTimerTimeMillis else 0L)
    }

    private fun restoreSavedSettings() {
        applyNoiseType(userPreferences.lastUsedColor)
        applyVolume(userPreferences.lastUsedVolume)
        applyWavesIntensity(userPreferences.wavesIntensity)
        applyFade(userPreferences.lastUsedFade)
        _stateFlow.value =
            _stateFlow.value.copy(customTimerMillis = userPreferences.customTimerMillis.takeIf { it > 0L })
        resetTimer()
    }

    private fun applyNoiseType(noiseType: NoiseType) {
        _stateFlow.value = _stateFlow.value.copy(noiseType = noiseType)
        player.setFile(noiseType.soundFile)
    }

    private fun applyFade(fadeEnabled: Boolean) {
        _stateFlow.value = _stateFlow.value.copy(fadeEnabled = fadeEnabled)
        resetFade()
        if (!fadeEnabled) {
            if (!_stateFlow.value.wavesIntensity.enabled) {
                volume = _stateFlow.value.volume
                player.setVolume(volume, fade = true)
            }
            maxVolume = _stateFlow.value.volume
        }
        updateTicking()
    }

    private fun applyWavesIntensity(intensity: WavesIntensity) {
        _stateFlow.value = _stateFlow.value.copy(wavesIntensity = intensity)
        waveMinVolume = _stateFlow.value.volume * intensity.minVolumePercent
        if (!intensity.enabled) {
            volume = min(_stateFlow.value.volume, maxVolume)
            player.setVolume(volume, fade = true)
        }
        updateTicking()
    }

    /**
     * One complete oscillation from left to right will happen in this interval.
     */
    private var oscillatePeriod: Int = 8000

    private var fadeTicksLeft = 0L

    /**
     *  TODO: Figure out a better solution to this.
     *  This is needed because we use ticks for fade and CountDownTimer for the timer.
     */
    private var fadeSyncedAtTimerMillisLeft: Long? = null

    private fun resetFade() {
        fadeSyncedAtTimerMillisLeft = null
    }

    /**
     * Value for the maximum allowable volume given the current state.
     * If you're only using oscillate, this should be == initialVolume.
     * If you're using decrease, this will decrease over time.
     */
    private var maxVolume = 1.0f

    private fun applyVolume(volume: Float) {
        maxVolume = volume
        this.volume = volume
        resetFade()
        fadeMinVolume = volume * FADE_MIN_VOLUME_PERCENT
        waveMinVolume = volume * _stateFlow.value.wavesIntensity.minVolumePercent
        oscillatingDown = true
        _stateFlow.value = _stateFlow.value.copy(volume = volume)
        player.setVolume(maxVolume)
    }

    private var fadeMinVolume = FADE_MIN_VOLUME_PERCENT

    private var waveMinVolume = 1f

    init {
        coroutineScope.launch {
            audioFocusManager.focusState.collect {
                onAudioFocusChange(it)
            }
        }
        restoreSavedSettings()
    }

    /**
     * Only tick when audio is playing with fade and waves enabled.
     * Otherwise, tick() is constantly run on the main thread.
     */
    private fun updateTicking() {
        val state = _stateFlow.value
        val shouldTick = state.playing && (state.wavesIntensity.enabled || state.fadeEnabled)
        if (shouldTick == ticking) return
        ticking = shouldTick
        if (shouldTick) {
            handler.postDelayed(tickRunnable, TICK_PERIOD)
        } else {
            handler.removeCallbacks(tickRunnable)
        }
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

    fun pause() = pause(fade = true)

    private fun pause(fade: Boolean) {
        player.pause(fade)
        _stateFlow.value = _stateFlow.value.copy(playing = false)
        volume = _stateFlow.value.volume
        maxVolume = volume
        player.setVolume(maxVolume)
        resetFade()
        updateTicking()
        stopCountdown()
        audioFocusManager.abandon()
    }

    fun play() {
        player.play()
        _stateFlow.value = _stateFlow.value.copy(playing = true)
        updateTicking()
        startCountdown()
        if (!userPreferences.playOver()) {
            // every time we start playing, we have to request audio focus and listen for other
            // apps also listening for focus with the focusChangeListener
            audioFocusManager.request()
        }
    }

    private fun applyTimer(millis: Long) {
        _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = millis, timerLengthMillis = millis)
        if (_stateFlow.value.playing) startCountdown() else stopCountdown()
    }

    private fun startCountdown() {
        stopCountdown()
        val millisLeft = _stateFlow.value.timerMillisLeft
        if (millisLeft == 0L) return
        _stateFlow.value = _stateFlow.value.copy(timerEndsAtElapsedMillis = SystemClock.elapsedRealtime() + millisLeft)
        countDownTimer =
            object : CountDownTimer(millisLeft, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    _stateFlow.value = _stateFlow.value.copy(timerMillisLeft = millisUntilFinished)
                }

                override fun onFinish() {
                    pause()
                    resetTimer()
                }
            }.start()
    }

    private fun stopCountdown() {
        countDownTimer?.cancel()
        countDownTimer = null
        _stateFlow.value = _stateFlow.value.copy(timerEndsAtElapsedMillis = null)
    }

    private fun fadeForTick() {
        fadeMaxVolumeForTick()
        volume = maxVolume
    }

    private fun fadeMaxVolumeForTick() {
        val millisLeft = _stateFlow.value.timerMillisLeft
        if (millisLeft != fadeSyncedAtTimerMillisLeft) {
            fadeTicksLeft = (if (millisLeft > 0L) millisLeft else DEFAULT_FADE_LENGTH) / TICK_PERIOD
            fadeSyncedAtTimerMillisLeft = millisLeft
        }
        if (maxVolume <= fadeMinVolume) return
        maxVolume =
            if (fadeTicksLeft <= 1L) {
                fadeMinVolume
            } else {
                maxVolume - (maxVolume - fadeMinVolume) / fadeTicksLeft
            }
        fadeTicksLeft--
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
        // volume can start below the trough after switching to less intense waves
        val lowest = min(volume, trough)
        volume += delta
        if (volume <= trough) {
            volume = max(volume, lowest)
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
            pause(fade = false)
            if (focusState == AudioFocusState.FOCUS_LOST_TRANSIENT) {
                // in these cases, we can expect to get audio back soon
                startPlayingWhenFocusRegained = true
            }
        }
    }
}
