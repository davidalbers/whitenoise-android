package dalbers.com.noise.audiocontrol

import android.os.Looper
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow

class FakePlayer : AudioPlayer {
    var playing = false
    var currentVolume = 1f
    var volumeUpdates = 0

    override fun setFile(resource: Int) = Unit

    override fun play() {
        playing = true
    }

    override fun pause() {
        playing = false
    }

    override fun isPlaying() = playing

    override fun setVolume(volume: Float) {
        currentVolume = volume
        volumeUpdates++
    }
}

fun testPreferences(): UserPreferences =
    mockk(relaxed = true) {
        every { playOver() } returns true
        every { waveIntervalMillis() } returns 8000
        every { lastUsedColor } returns NoiseType.WHITE
        every { lastUsedVolume } returns 1f
        every { wavesIntensity } returns WavesIntensity.OFF
        every { lastEnabledWavesIntensity } returns WavesIntensity.MEDIUM
        every { lastUsedFade } returns false
        every { timerEnabled } returns false
        every { lastTimerTimeMillis } returns 0L
        every { customTimerMillis } returns 0L
    }

/** Needs Robolectric for the main looper. */
fun testAudioController(
    player: AudioPlayer = FakePlayer(),
    preferences: UserPreferences = testPreferences(),
): AudioController {
    val focusManager: AudioFocusManager =
        mockk(relaxed = true) {
            every { focusState } returns MutableStateFlow(AudioFocusState.FOCUS_GAINED)
        }
    return AudioController(player, focusManager, Looper.getMainLooper(), preferences, CoroutineScope(Dispatchers.Unconfined))
}
