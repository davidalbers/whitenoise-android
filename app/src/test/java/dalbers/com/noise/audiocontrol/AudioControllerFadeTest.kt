package dalbers.com.noise.audiocontrol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioControllerFadeTest {
    private val player = FakePlayer()
    private lateinit var controller: AudioController

    @Before
    fun setup() {
        controller = testAudioController(player)
        controller.setVolume(1f)
    }

    private fun tick(times: Int) = repeat(times) { controller.tick() }

    @Test
    fun `fade reaches its minimum exactly as the timer ends`() {
        controller.setNewTimer(10 * TICK_PERIOD)
        controller.setFade(true)
        controller.play()

        tick(5)
        assertEquals(0.6f, player.currentVolume, 0.001f)
        tick(5)
        assertEquals(FADE_MIN_VOLUME_PERCENT, player.currentVolume, 0.001f)
    }

    @Test
    fun `fade works after the timer is turned off`() {
        controller.setNewTimer(0)
        controller.setFade(true)
        controller.play()

        tick(100)

        assertTrue(player.currentVolume < 1f)
        assertTrue(player.currentVolume > FADE_MIN_VOLUME_PERCENT)
    }

    @Test
    fun `turning fade on partway through a timer still finishes at the minimum`() {
        controller.setNewTimer(20 * TICK_PERIOD)
        controller.play()
        tick(10)

        controller.setNewTimer(10 * TICK_PERIOD) // what the countdown reports halfway through
        controller.setFade(true)
        tick(10)

        assertEquals(FADE_MIN_VOLUME_PERCENT, player.currentVolume, 0.001f)
    }

    @Test
    fun `lengthening the timer mid fade slows the fade from where it is`() {
        controller.setNewTimer(10 * TICK_PERIOD)
        controller.setFade(true)
        controller.play()
        tick(5)
        val halfway = player.currentVolume

        controller.setNewTimer(20 * TICK_PERIOD)
        tick(10)
        assertEquals((halfway + FADE_MIN_VOLUME_PERCENT) / 2, player.currentVolume, 0.001f)
        tick(10)
        assertEquals(FADE_MIN_VOLUME_PERCENT, player.currentVolume, 0.001f)
    }

    @Test
    fun `pausing restores full volume`() {
        controller.setNewTimer(10 * TICK_PERIOD)
        controller.setFade(true)
        controller.play()
        tick(5)

        controller.pause()

        assertEquals(1f, player.currentVolume, 0.001f)
    }
}
