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
    var lastPauseFaded: Boolean? = null

    override fun setFile(resource: Int) = Unit

    override fun play() {
        playing = true
    }

    override fun pause(fade: Boolean) {
        playing = false
        lastPauseFaded = fade
    }

    override fun isPlaying() = playing

    override fun setVolume(
        volume: Float,
        fade: Boolean,
    ) {
        currentVolume = volume
        volumeUpdates++
    }
}

class FakeTrack : LoopingTrack {
    var playing = false
    var released = false
    var currentVolume = 1f
    val heard = mutableListOf<Float>()
    val audibleVolume get() = if (playing && !released) currentVolume else 0f

    override fun play() {
        playing = true
        heard += currentVolume
    }

    override fun pause() {
        playing = false
    }

    override fun setVolume(volume: Float) {
        currentVolume = volume
        if (playing) heard += volume
    }

    override fun release() {
        check(!released) { "released twice" }
        released = true
    }
}

class FakeTrackFactory : LoopingTrackFactory {
    val created = mutableListOf<Pair<Int, FakeTrack>>()

    fun track(resource: Int): FakeTrack = created.last { it.first == resource }.second

    override fun create(resource: Int): LoopingTrack = FakeTrack().also { created += resource to it }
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
    focusState: MutableStateFlow<AudioFocusState> = MutableStateFlow(AudioFocusState.FOCUS_GAINED),
): AudioController {
    val focusManager: AudioFocusManager =
        mockk(relaxed = true) {
            every { this@mockk.focusState } returns focusState
        }
    return AudioController(player, focusManager, Looper.getMainLooper(), preferences, CoroutineScope(Dispatchers.Unconfined))
}
