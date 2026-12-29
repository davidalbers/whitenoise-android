package dalbers.com.noise.audiocontrol

import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.math.abs
import kotlin.math.sqrt

private const val RAIN = 1
private const val FIRE = 2
private const val PINK = 3

private const val MAX_SMOOTH_CHANGE = 0.05f
private const val TOLERANCE = 0.03f

@RunWith(RobolectricTestRunner::class)
class AudioPlayerImplTest {
    private val tracks = FakeTrackFactory()
    private val player = AudioPlayerImpl(tracks, Looper.getMainLooper()).apply { setFile(RAIN) }
    private val rain = tracks.track(RAIN)

    private fun idleFor(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun playAtFullVolume() {
        player.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS)
        assertEquals(1f, rain.audibleVolume)
    }

    private fun assertSmooth(track: FakeTrack) {
        assertTrue("expected some volume changes", track.heard.size > 2)
        track.heard.zipWithNext { a, b ->
            assertTrue("jumped from $a to $b", abs(b - a) <= MAX_SMOOTH_CHANGE)
        }
    }

    @Test
    fun `play fades in from silence`() {
        player.play()

        assertTrue(rain.playing)
        assertEquals(0f, rain.currentVolume)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertEquals(0.5f, rain.currentVolume, TOLERANCE)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertEquals(1f, rain.currentVolume)
        assertSmooth(rain)
    }

    @Test
    fun `pause fades out and only then stops the track`() {
        playAtFullVolume()

        player.pause()

        assertFalse(player.isPlaying())
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertTrue(rain.playing)
        assertEquals(0.5f, rain.currentVolume, TOLERANCE)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertFalse(rain.playing)
        assertEquals(0f, rain.heard.last(), TOLERANCE)
        assertSmooth(rain)
    }

    @Test
    fun `pause without a fade stops right away`() {
        playAtFullVolume()

        player.pause(fade = false)

        assertFalse(rain.playing)
    }

    @Test
    fun `playing again during a fade out carries on from the current volume`() {
        playAtFullVolume()
        player.pause()
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)

        player.play()

        assertEquals(0.5f, rain.currentVolume, TOLERANCE)
        idleFor(PLAY_PAUSE_FADE_MILLIS * 2)
        assertTrue(rain.playing)
        assertEquals(1f, rain.currentVolume)
        assertSmooth(rain)
    }

    @Test
    fun `pausing during a fade in fades out from the current volume`() {
        player.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)

        player.pause()

        assertEquals(0.5f, rain.currentVolume, TOLERANCE)
        idleFor(PLAY_PAUSE_FADE_MILLIS)
        assertFalse(rain.playing)
        assertSmooth(rain)
    }

    @Test
    fun `changing sound crossfades at a constant loudness then releases the old sound`() {
        playAtFullVolume()

        player.setFile(FIRE)
        val fire = tracks.track(FIRE)

        assertTrue(fire.playing)
        assertEquals(0f, fire.currentVolume)
        repeat((CROSSFADE_MILLIS / FADE_STEP_MILLIS).toInt() - 1) {
            idleFor(FADE_STEP_MILLIS)
            assertTrue(rain.playing && fire.playing)
            val power = sqrt(rain.audibleVolume * rain.audibleVolume + fire.audibleVolume * fire.audibleVolume)
            assertEquals(1f, power, 0.001f)
        }
        idleFor(FADE_STEP_MILLIS * 2)
        assertTrue(rain.released)
        assertEquals(1f, fire.audibleVolume)
        assertSmooth(rain)
        assertSmooth(fire)
    }

    @Test
    fun `changing sound twice quickly ends with only the last sound`() {
        playAtFullVolume()
        player.setFile(FIRE)
        idleFor(CROSSFADE_MILLIS / 2)
        player.setFile(PINK)
        idleFor(CROSSFADE_MILLIS * 2)

        assertTrue(rain.released)
        assertTrue(tracks.track(FIRE).released)
        assertEquals(1f, tracks.track(PINK).audibleVolume)
        tracks.created.forEach { (_, track) -> assertSmooth(track) }
    }

    @Test
    fun `going back to a sound that is still fading out reuses it`() {
        playAtFullVolume()
        player.setFile(FIRE)
        idleFor(CROSSFADE_MILLIS / 2)
        player.setFile(RAIN)
        idleFor(CROSSFADE_MILLIS * 2)

        assertEquals(2, tracks.created.size)
        assertEquals(1f, rain.audibleVolume)
        assertTrue(tracks.track(FIRE).released)
        assertSmooth(rain)
    }

    @Test
    fun `changing sound while paused is silent and play fades the new sound in`() {
        player.setFile(FIRE)
        val fire = tracks.track(FIRE)
        idleFor(CROSSFADE_MILLIS)

        assertTrue(rain.released)
        assertTrue(rain.heard.isEmpty() && fire.heard.isEmpty())

        player.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS)
        assertEquals(1f, fire.audibleVolume)
        assertSmooth(fire)
    }

    @Test
    fun `changing sound during a fade out does not play the new sound`() {
        playAtFullVolume()
        player.pause()
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)

        player.setFile(FIRE)
        idleFor(PLAY_PAUSE_FADE_MILLIS)

        assertTrue(rain.released)
        assertTrue(tracks.track(FIRE).heard.isEmpty())
        assertSmooth(rain)
    }

    @Test
    fun `pausing during a crossfade fades out both sounds`() {
        playAtFullVolume()
        player.setFile(FIRE)
        idleFor(CROSSFADE_MILLIS / 2)

        player.pause()
        idleFor(PLAY_PAUSE_FADE_MILLIS * 2)

        assertTrue(rain.released)
        assertFalse(tracks.track(FIRE).playing)
        assertSmooth(rain)
        assertSmooth(tracks.track(FIRE))
    }

    @Test
    fun `volume changes apply immediately unless asked to fade`() {
        playAtFullVolume()

        player.setVolume(0.4f)
        assertEquals(0.4f, rain.currentVolume)

        player.setVolume(1f, fade = true)
        assertEquals(0.4f, rain.currentVolume)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertEquals(0.7f, rain.currentVolume, TOLERANCE)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)
        assertEquals(1f, rain.currentVolume)
    }

    @Test
    fun `a big volume change during a small fade is not slowed down by it`() {
        playAtFullVolume()
        player.setVolume(0.98f)
        player.setVolume(1f, fade = true)
        idleFor(PLAY_PAUSE_FADE_MILLIS / 2)

        player.setVolume(0.2f)
        idleFor(PLAY_PAUSE_FADE_MILLIS + FADE_STEP_MILLIS)

        assertEquals(0.2f, rain.currentVolume)
        assertSmooth(rain)
    }

    @Test
    fun `volume set during a fade out is not heard until playing again`() {
        player.setVolume(0.2f)
        player.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS)

        player.pause()
        player.setVolume(1f)
        idleFor(PLAY_PAUSE_FADE_MILLIS)

        assertTrue(rain.heard.max() <= 0.2f)
        player.play()
        idleFor(PLAY_PAUSE_FADE_MILLIS)
        assertEquals(1f, rain.currentVolume)
        assertSmooth(rain)
    }

    @Test
    fun `nothing runs once fades are finished`() {
        playAtFullVolume()
        player.setFile(FIRE)
        idleFor(CROSSFADE_MILLIS * 2)
        val fire = tracks.track(FIRE)
        val changes = fire.heard.size

        idleFor(5_000L)

        assertEquals(changes, fire.heard.size)
    }
}
