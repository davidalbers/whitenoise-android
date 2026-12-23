package dalbers.com.noise.widget

import dalbers.com.noise.audiocontrol.SoundState
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetStateTest {
    @Test
    fun `countdown ticks don't change the widget state`() {
        val counting = SoundState.default.copy(playing = true, timerMillisLeft = 60_000L, timerEndsAtElapsedMillis = 100_000L)

        assertEquals(counting.toWidgetState(), counting.copy(timerMillisLeft = 59_000L).toWidgetState())
    }

    @Test
    fun `a paused timer shows its time left`() {
        val paused = SoundState.default.copy(timerMillisLeft = 60_000L)

        assertEquals(60_000L, paused.toWidgetState().pausedMillisLeft)
    }
}
