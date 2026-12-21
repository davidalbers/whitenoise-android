package dalbers.com.noise.audiocontrol

import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import io.mockk.every
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioControllerTest {
    private val player = FakePlayer()
    private val preferences: UserPreferences = testPreferences()
    private val controller by lazy { testAudioController(player, preferences) }
    private val state get() = controller.stateFlow.value

    private fun minutes(minutes: Int) = minutes * 60_000L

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
    fun `restoring the saved timer when idle brings back a finished timer`() {
        controller.setNewTimer(minutes(30))
        controller.stopTimer()
        every { preferences.timerEnabled } returns true
        every { preferences.lastTimerTimeMillis } returns minutes(30)

        controller.restoreSavedTimer()

        assertEquals(minutes(30), state.timerMillisLeft)
    }

    @Test
    fun `restoring the saved timer leaves a running timer alone`() {
        controller.setNewTimer(minutes(10))
        every { preferences.timerEnabled } returns true
        every { preferences.lastTimerTimeMillis } returns minutes(30)

        controller.restoreSavedTimer()

        assertEquals(minutes(10), state.timerMillisLeft)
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
    fun `resuming the timer keeps its length and does not save it`() {
        controller.setNewTimer(minutes(30))

        controller.resumeTimer()

        assertEquals(minutes(30), state.timerLengthMillis)
        verify(exactly = 1) { preferences.lastTimerTimeMillis = any() }
    }
}
