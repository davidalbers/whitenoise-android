package dalbers.com.noise.playerscreen.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import dalbers.com.noise.audiocontrol.AudioController
import dalbers.com.noise.audiocontrol.SoundState
import dalbers.com.noise.playerscreen.view.TimerPickerState
import dalbers.com.noise.playerscreen.view.TimerState
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.UserPreferences
import dalbers.com.noise.shared.WavesIntensity
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerScreenViewModelTest {
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val userPreferences: UserPreferences = mockk(relaxed = true)
    private val audioController: AudioController = mockk(relaxed = true)
    private lateinit var audioControllerStateFlow: MutableStateFlow<SoundState>

    private fun createViewModel(initialSoundState: SoundState = SoundState.default): PlayerScreenViewModel {
        audioControllerStateFlow = MutableStateFlow(initialSoundState)
        every { audioController.stateFlow } returns audioControllerStateFlow
        return PlayerScreenViewModel(userPreferences, audioController)
    }

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { userPreferences.lastUsedColor } returns NoiseType.WHITE
        every { userPreferences.lastUsedVolume } returns 1f
        every { userPreferences.wavesIntensity } returns WavesIntensity.OFF
        every { userPreferences.lastUsedFade } returns false
        every { userPreferences.lastTimerTimeMillis } returns 0L
        every { userPreferences.timerEnabled } returns false
        every { userPreferences.customTimerMillis } returns 0L
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows a timer with its full length and time left`() {
        val viewModel =
            createViewModel(SoundState.default.copy(timerMillisLeft = 30_000L, timerLengthMillis = 60_000L))

        assertEquals(TimerState.Set(60_000L), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `a timer set elsewhere shows up with its new length`() {
        val viewModel = createViewModel(SoundState.default.copy(timerMillisLeft = 60_000L, timerLengthMillis = 60_000L))

        audioControllerStateFlow.value =
            audioControllerStateFlow.value.copy(timerMillisLeft = 35 * 60_000L, timerLengthMillis = 35 * 60_000L)

        assertEquals(TimerState.Set(35 * 60_000L), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `shows the custom timer from the audio controller`() {
        val viewModel = createViewModel(SoundState.default.copy(customTimerMillis = 90 * 60_000L))

        assertEquals(90 * 60_000L, viewModel.playerScreenState.value?.customTimerMillis)
    }

    @Test
    fun `playerScreenState reflects audio controller state changes`() {
        val viewModel = createViewModel()

        audioControllerStateFlow.value =
            audioControllerStateFlow.value.copy(
                noiseType = NoiseType.BROWN,
                playing = true,
                volume = 0.3f,
                wavesIntensity = WavesIntensity.LOW,
                fadeEnabled = true,
                timerMillisLeft = 5_000L,
            )

        val state = viewModel.playerScreenState.value
        assertEquals(NoiseType.BROWN, state?.noiseType)
        assertTrue(state?.playing == true)
        assertEquals(0.3f, state?.volume)
        assertEquals(WavesIntensity.LOW, state?.wavesIntensity)
        assertTrue(state?.fadeEnabled == true)
    }

    @Test
    fun `changeNoiseType updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeNoiseType(NoiseType.BROWN)

        verify { audioController.setNoiseType(NoiseType.BROWN) }
    }

    @Test
    fun `toggleFade updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.toggleFade(true)

        verify { audioController.setFade(true) }
    }

    @Test
    fun `changeWavesIntensity updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeWavesIntensity(WavesIntensity.MEDIUM)

        verify { audioController.setWavesIntensity(WavesIntensity.MEDIUM) }
    }

    @Test
    fun `changeVolume updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeVolume(0.7f)

        verify { audioController.setVolume(0.7f) }
    }

    @Test
    fun `selectTimerPreset sets the timer`() {
        val viewModel = createViewModel()

        viewModel.selectTimerPreset(15 * 60_000L)

        verify { audioController.setNewTimer(15 * 60_000L) }
    }

    @Test
    fun `selectTimerPreset null turns the timer off`() {
        val viewModel = createViewModel()

        viewModel.selectTimerPreset(null)

        verify { audioController.setNewTimer(0L) }
    }

    @Test
    fun `openCustomTimer shows the picker seeded from the saved timer`() {
        every { userPreferences.lastTimerTimeMillis } returns (90 * 60_000L)
        val viewModel = createViewModel()

        viewModel.openCustomTimer()

        val state = viewModel.playerScreenState.value
        assertTrue(state?.showTimerPicker == true)
        assertEquals(TimerPickerState(hours = 1, minutesTens = 3, minutes = 0), state?.timerPickerState)
    }

    @Test
    fun `updateTimer increases the picker minutes`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()

        viewModel.updateTimer(5)

        assertEquals(TimerPickerState(hours = 0, minutesTens = 0, minutes = 5), viewModel.playerScreenState.value?.timerPickerState)
    }

    @Test
    fun `updateTimer ignores changes that would go negative`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()
        val before = viewModel.playerScreenState.value?.timerPickerState

        viewModel.updateTimer(-5)

        assertEquals(before, viewModel.playerScreenState.value?.timerPickerState)
    }

    @Test
    fun `setTimer commits the picked value and hides the picker`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()
        viewModel.updateTimer(45)

        viewModel.setTimer()

        assertFalse(viewModel.playerScreenState.value?.showTimerPicker == true)
        verify { audioController.setNewTimer(45 * 60_000L) }
    }

    @Test
    fun `setTimer with zero minutes turns the timer off`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()

        viewModel.setTimer()

        verify { audioController.setNewTimer(0L) }
    }

    @Test
    fun `setTimer does nothing when the picker is not open`() {
        val viewModel = createViewModel()

        viewModel.setTimer()

        verify(exactly = 0) { audioController.setNewTimer(any()) }
    }

    @Test
    fun `dismissTimerPicker hides the picker and leaves the timer alone`() {
        val viewModel = createViewModel(SoundState.default.copy(timerMillisLeft = 15 * 60_000L, timerLengthMillis = 15 * 60_000L))
        viewModel.openCustomTimer()

        viewModel.dismissTimerPicker()

        val state = viewModel.playerScreenState.value
        assertFalse(state?.showTimerPicker == true)
        assertEquals(TimerState.Set(15 * 60_000L), state?.timerState)
        verify(exactly = 0) { audioController.setNewTimer(any()) }
    }

    @Test
    fun `countdown counts down while playing`() {
        val viewModel =
            createViewModel(SoundState.default.copy(playing = true, timerMillisLeft = 60_000L, timerLengthMillis = 60_000L))
        assertEquals("0:01:00", viewModel.playerScreenState.value?.countdownText)

        audioControllerStateFlow.value = audioControllerStateFlow.value.copy(timerMillisLeft = 59_000L)

        assertEquals("0:00:59", viewModel.playerScreenState.value?.countdownText)
        assertEquals(TimerState.Set(60_000L), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `no countdown while paused, even with a timer set`() {
        val viewModel =
            createViewModel(SoundState.default.copy(playing = true, timerMillisLeft = 30_000L, timerLengthMillis = 60_000L))

        audioControllerStateFlow.value = audioControllerStateFlow.value.copy(playing = false)

        assertNull(viewModel.playerScreenState.value?.countdownText)
        assertEquals(TimerState.Set(60_000L), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `no countdown while playing without a timer`() {
        val viewModel = createViewModel(SoundState.default.copy(playing = true))

        assertNull(viewModel.playerScreenState.value?.countdownText)
        assertEquals(TimerState.Off, viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `togglePlay true plays the audio`() {
        val viewModel = createViewModel()

        viewModel.togglePlay(true)

        verify { audioController.play() }
        verify(exactly = 0) { audioController.pause() }
    }

    @Test
    fun `togglePlay false pauses the audio`() {
        val viewModel = createViewModel()

        viewModel.togglePlay(false)

        verify { audioController.pause() }
        verify(exactly = 0) { audioController.play() }
    }
}
