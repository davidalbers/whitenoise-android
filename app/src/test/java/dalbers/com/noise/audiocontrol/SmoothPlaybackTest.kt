package dalbers.com.noise.audiocontrol

import android.os.Looper
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.WavesIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
class SmoothPlaybackTest {
    private val tracks = FakeTrackFactory()
    private val controller = testAudioController(AudioPlayerImpl(tracks, Looper.getMainLooper()))
    private val white = tracks.track(NoiseType.WHITE.soundFile)

    private fun idleFor(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun assertNoJumps(track: FakeTrack) =
        track.heard.zipWithNext { a, b ->
            // waves change by up to .045 per tick
            assertTrue("jumped from $a to $b", abs(b - a) <= 0.05f)
        }

    private fun playToBottomOfWave() {
        controller.setWavesIntensity(WavesIntensity.HIGH)
        controller.play()
        idleFor(4_000L)
        assertEquals(WavesIntensity.HIGH.minVolumePercent, white.currentVolume, 0.05f)
    }

    @Test
    fun `turning waves off rises gradually to full volume`() {
        playToBottomOfWave()

        controller.toggleWaves()

        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertEquals(0.55f, white.currentVolume, 0.05f)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2 + FADE_STEP_MILLIS)
        assertEquals(1f, white.currentVolume)
        assertNoJumps(white)
    }

    @Test
    fun `turning waves off with the sleep fade on is still gradual`() {
        controller.setFade(true)
        playToBottomOfWave()

        controller.toggleWaves()
        idleFor(PLAY_PAUSE_FADE_MILLIS * 2)

        assertTrue(white.currentVolume > 0.9f)
        assertNoJumps(white)
    }

    @Test
    fun `turning waves on starts from the current volume`() {
        controller.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS)

        controller.setWavesIntensity(WavesIntensity.HIGH)
        idleFor(2_000L)

        assertTrue(white.currentVolume < 0.7f)
        assertNoJumps(white)
    }

    @Test
    fun `quickly toggling waves never jumps`() {
        playToBottomOfWave()

        repeat(6) {
            controller.toggleWaves()
            idleFor(300L)
        }

        assertNoJumps(white)
    }

    @Test
    fun `switching to less intense waves at the bottom of a wave rises gradually`() {
        playToBottomOfWave()

        controller.setWavesIntensity(WavesIntensity.LOW)
        idleFor(6_000L)

        assertTrue(white.currentVolume > 0.5f)
        assertNoJumps(white)
    }

    @Test
    fun `pausing at the bottom of a wave fades out without getting louder`() {
        playToBottomOfWave()
        val atPause = white.currentVolume
        val heardBefore = white.heard.size

        controller.pause()
        idleFor(PLAY_PAUSE_FADE_MILLIS)

        assertTrue(white.heard.drop(heardBefore).all { it <= atPause })
        assertFalse(white.playing)
    }

    @Test
    fun `changing sound during a wave carries on the wave`() {
        playToBottomOfWave()

        controller.setNoiseType(NoiseType.RAIN)
        idleFor(CROSSFADE_MILLIS + FADE_STEP_MILLIS)

        val rain = tracks.track(NoiseType.RAIN.soundFile)
        assertTrue(white.released)
        assertTrue(rain.heard.max() < 0.4f)
        assertNoJumps(white)
        assertNoJumps(rain)
    }

    @Test
    fun `the timer ending fades out`() {
        controller.setNewTimer(5_000L)
        controller.play()
        idleFor(5_000L + PLAY_PAUSE_FADE_MILLIS / 2)

        assertFalse(controller.stateFlow.value.playing)
        assertTrue(white.playing)
        idleFor(PLAY_PAUSE_FADE_MILLIS)
        assertFalse(white.playing)
        assertNoJumps(white)
    }
}
