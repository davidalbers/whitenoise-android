package dalbers.com.noise.audiocontrol

import android.os.Looper
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import io.mockk.every
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class AudioControllerTest {
    private val player = FakePlayer()
    private val preferences: UserPreferences = testPreferences()
    private val controller by lazy { testAudioController(player, preferences) }
    private val state get() = controller.stateFlow.value

    private fun minutes(minutes: Int) = minutes * 60_000L

    private fun idleFor(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    @Test
    fun `starts with the saved settings`() {
        every { preferences.lastUsedColor } returns NoiseType.PINK
        every { preferences.lastUsedVolume } returns 0.5f
        every { preferences.wavesIntensity } returns WavesIntensity.HIGH
        every { preferences.lastUsedFade } returns true
        every { preferences.customTimerMillis } returns minutes(90)

        assertEquals(NoiseType.PINK, state.noiseType)
        assertEquals(0.5f, state.volume)
        assertEquals(WavesIntensity.HIGH, state.wavesIntensity)
        assertTrue(state.fadeEnabled)
        assertEquals(minutes(90), state.customTimerMillis)
    }

    @Test
    fun `starts with the saved timer when the timer is enabled`() {
        every { preferences.timerEnabled } returns true
        every { preferences.lastTimerTimeMillis } returns minutes(30)

        assertEquals(minutes(30), state.timerMillisLeft)
        assertEquals(minutes(30), state.timerLengthMillis)
    }

    @Test
    fun `starts with no timer when the timer is disabled`() {
        every { preferences.timerEnabled } returns false
        every { preferences.lastTimerTimeMillis } returns minutes(30)

        assertEquals(0L, state.timerMillisLeft)
        assertNull(state.customTimerMillis)
    }

    @Test
    fun `setters save the choice and apply it`() {
        controller.setNoiseType(NoiseType.RAIN)
        controller.setFade(true)
        controller.setWavesIntensity(WavesIntensity.LOW)
        controller.setVolume(0.7f)

        verify { preferences.lastUsedColor = NoiseType.RAIN }
        verify { preferences.lastUsedFade = true }
        verify { preferences.wavesIntensity = WavesIntensity.LOW }
        verify { preferences.lastUsedVolume = 0.7f }
        assertEquals(NoiseType.RAIN, state.noiseType)
        assertTrue(state.fadeEnabled)
        assertEquals(WavesIntensity.LOW, state.wavesIntensity)
        assertEquals(0.7f, state.volume)
    }

    @Test
    fun `restoring saved settings does not write them back`() {
        controller.stateFlow.value

        verify(exactly = 0) { preferences.lastUsedColor = any() }
        verify(exactly = 0) { preferences.lastUsedVolume = any() }
        verify(exactly = 0) { preferences.wavesIntensity = any() }
        verify(exactly = 0) { preferences.lastUsedFade = any() }
        verify(exactly = 0) { preferences.timerEnabled = any() }
    }

    @Test
    fun `setting a preset timer saves it without changing the custom timer`() {
        controller.setNewTimer(minutes(30))

        assertEquals(minutes(30), state.timerMillisLeft)
        assertEquals(minutes(30), state.timerLengthMillis)
        verify { preferences.lastTimerTimeMillis = minutes(30) }
        verify { preferences.timerEnabled = true }
        verify(exactly = 0) { preferences.customTimerMillis = any() }
    }

    @Test
    fun `setting a non preset timer also saves it as the custom timer`() {
        controller.setNewTimer(minutes(45))

        verify { preferences.customTimerMillis = minutes(45) }
        assertEquals(minutes(45), state.customTimerMillis)
    }

    @Test
    fun `setting the timer to zero turns it off`() {
        controller.setNewTimer(minutes(30))

        controller.setNewTimer(0L)

        assertEquals(0L, state.timerMillisLeft)
        verify { preferences.timerEnabled = false }
        verify(exactly = 0) { preferences.lastTimerTimeMillis = 0L }
    }

    @Test
    fun `pausing holds the timer and playing resumes it`() {
        controller.setNewTimer(minutes(10))
        controller.play()
        idleFor(minutes(2))
        val leftWhenPaused = state.timerMillisLeft

        controller.pause()
        idleFor(minutes(2))
        assertEquals(leftWhenPaused, state.timerMillisLeft)
        assertEquals(minutes(10), state.timerLengthMillis)

        controller.play()
        idleFor(minutes(1))
        assertTrue(state.timerMillisLeft < leftWhenPaused)
        assertEquals(minutes(10), state.timerLengthMillis)
    }

    @Test
    fun `when the timer finishes it pauses and resets to the saved timer`() {
        every { preferences.timerEnabled } returns true
        every { preferences.lastTimerTimeMillis } returns minutes(5)
        controller.play()

        idleFor(minutes(6))

        assertFalse(state.playing)
        assertFalse(player.playing)
        assertEquals(minutes(5), state.timerMillisLeft)
    }

    @Test
    fun `resetting the timer goes back to the saved timer`() {
        controller.setNewTimer(minutes(30))
        controller.play()
        idleFor(minutes(8))
        every { preferences.timerEnabled } returns true
        every { preferences.lastTimerTimeMillis } returns minutes(30)

        controller.resetTimer()

        assertEquals(minutes(30), state.timerMillisLeft)
    }

    @Test
    fun `resetting the timer with the timer disabled turns it off`() {
        controller.setNewTimer(minutes(10))
        every { preferences.timerEnabled } returns false

        controller.resetTimer()

        assertEquals(0L, state.timerMillisLeft)
    }
}
