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
    fun `init applies saved preferences to the audio controller`() {
        every { userPreferences.lastUsedColor } returns NoiseType.PINK
        every { userPreferences.lastUsedVolume } returns 0.5f
        every { userPreferences.wavesIntensity } returns WavesIntensity.HIGH
        every { userPreferences.lastUsedFade } returns true

        createViewModel()

        verify { audioController.setNoiseType(NoiseType.PINK) }
        verify { audioController.setVolume(0.5f) }
        verify { audioController.setWavesIntensity(WavesIntensity.HIGH) }
        verify { audioController.setFade(true) }
    }

    @Test
    fun `init resumes a saved timer when timer was enabled`() {
        every { userPreferences.lastTimerTimeMillis } returns 60_000L
        every { userPreferences.timerEnabled } returns true

        createViewModel()

        verify { audioController.setTimer(60_000L) }
    }

    @Test
    fun `init does not set a timer when no timer was saved`() {
        every { userPreferences.lastTimerTimeMillis } returns 0L
        every { userPreferences.timerEnabled } returns true

        createViewModel()

        verify(exactly = 0) { audioController.setTimer(any()) }
    }

    @Test
    fun `init does not set a timer when timer was disabled`() {
        every { userPreferences.lastTimerTimeMillis } returns 60_000L
        every { userPreferences.timerEnabled } returns false

        createViewModel()

        verify(exactly = 0) { audioController.setTimer(any()) }
    }

    @Test
    fun `init shows a restored timer as saved`() {
        every { userPreferences.lastTimerTimeMillis } returns 60_000L
        every { userPreferences.timerEnabled } returns true
        every { audioController.setTimer(60_000L) } answers {
            audioControllerStateFlow.value = audioControllerStateFlow.value.copy(millisLeft = 60_000L)
        }

        val viewModel = createViewModel()

        assertEquals(TimerState.Set(60_000L, "0:01:00"), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `init keeps a timer that is already running instead of restarting it`() {
        every { userPreferences.lastTimerTimeMillis } returns 60_000L
        every { userPreferences.timerEnabled } returns true

        val viewModel = createViewModel(SoundState.default.copy(playing = true, millisLeft = 30_000L))

        verify(exactly = 0) { audioController.setTimer(any()) }
        assertEquals(TimerState.Set(60_000L, "0:00:30"), viewModel.playerScreenState.value?.timerState)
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
                millisLeft = 5_000L,
            )

        val state = viewModel.playerScreenState.value
        assertEquals(NoiseType.BROWN, state?.noiseType)
        assertTrue(state?.playing == true)
        assertEquals(0.3f, state?.volume)
        assertEquals(WavesIntensity.LOW, state?.wavesIntensity)
        assertTrue(state?.fadeEnabled == true)
    }

    @Test
    fun `changeNoiseType persists the preference and updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeNoiseType(NoiseType.BROWN)

        verify { userPreferences.lastUsedColor = NoiseType.BROWN }
        verify { audioController.setNoiseType(NoiseType.BROWN) }
    }

    @Test
    fun `toggleFade persists the preference and updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.toggleFade(true)

        verify { userPreferences.lastUsedFade = true }
        verify { audioController.setFade(true) }
    }

    @Test
    fun `changeWavesIntensity persists the preference and updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeWavesIntensity(WavesIntensity.MEDIUM)

        verify { userPreferences.wavesIntensity = WavesIntensity.MEDIUM }
        verify { audioController.setWavesIntensity(WavesIntensity.MEDIUM) }
    }

    @Test
    fun `changeVolume persists the preference and updates the audio controller`() {
        val viewModel = createViewModel()

        viewModel.changeVolume(0.7f)

        verify { userPreferences.lastUsedVolume = 0.7f }
        verify { audioController.setVolume(0.7f) }
    }

    @Test
    fun `init loads the saved custom timer`() {
        every { userPreferences.customTimerMillis } returns (90 * 60_000L)

        val viewModel = createViewModel()

        assertEquals(90 * 60_000L, viewModel.playerScreenState.value?.customTimerMillis)
    }

    @Test
    fun `selectTimerPreset starts the timer and persists it`() {
        val viewModel = createViewModel()

        viewModel.selectTimerPreset(15 * 60_000L)

        verify { audioController.setTimer(15 * 60_000L) }
        verify { userPreferences.lastTimerTimeMillis = 15 * 60_000L }
        verify { userPreferences.timerEnabled = true }
        assertEquals(TimerState.Set(15 * 60_000L, "0:15:00"), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `selectTimerPreset null turns the timer off`() {
        val viewModel = createViewModel()
        viewModel.selectTimerPreset(15 * 60_000L)

        viewModel.selectTimerPreset(null)

        verify { audioController.setTimer(0) }
        verify { userPreferences.timerEnabled = false }
        assertEquals(TimerState.Off, viewModel.playerScreenState.value?.timerState)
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
    fun `setTimer commits a custom value, saves it as the custom chip, and hides the picker`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()
        viewModel.updateTimer(45)

        viewModel.setTimer()

        val state = viewModel.playerScreenState.value
        assertFalse(state?.showTimerPicker == true)
        assertEquals(TimerState.Set(45 * 60_000L, "0:45:00"), state?.timerState)
        assertEquals(45 * 60_000L, state?.customTimerMillis)
        verify { audioController.setTimer(45 * 60_000L) }
        verify { userPreferences.lastTimerTimeMillis = 45 * 60_000L }
        verify { userPreferences.customTimerMillis = 45 * 60_000L }
        verify { userPreferences.timerEnabled = true }
    }

    @Test
    fun `setTimer with a standard duration does not replace the custom chip`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()
        viewModel.updateTimer(30)

        viewModel.setTimer()

        verify(exactly = 0) { userPreferences.customTimerMillis = any() }
        assertEquals(TimerState.Set(30 * 60_000L, "0:30:00"), viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `setTimer with zero minutes turns the timer off`() {
        val viewModel = createViewModel()
        viewModel.openCustomTimer()

        viewModel.setTimer()

        verify { userPreferences.timerEnabled = false }
        assertEquals(TimerState.Off, viewModel.playerScreenState.value?.timerState)
    }

    @Test
    fun `setTimer does nothing when the picker is not open`() {
        val viewModel = createViewModel()

        viewModel.setTimer()

        verify(exactly = 0) { audioController.setTimer(any()) }
    }

    @Test
    fun `dismissTimerPicker hides the picker and leaves the timer alone`() {
        val viewModel = createViewModel()
        viewModel.selectTimerPreset(15 * 60_000L)
        viewModel.openCustomTimer()

        viewModel.dismissTimerPicker()

        val state = viewModel.playerScreenState.value
        assertFalse(state?.showTimerPicker == true)
        assertEquals(TimerState.Set(15 * 60_000L, "0:15:00"), state?.timerState)
        verify(exactly = 0) { userPreferences.timerEnabled = false }
    }

    @Test
    fun `timer display counts down with the audio controller and resets when it finishes`() {
        val viewModel = createViewModel()
        viewModel.selectTimerPreset(60_000L)

        audioControllerStateFlow.value = audioControllerStateFlow.value.copy(millisLeft = 59_000L)
        assertEquals(TimerState.Set(60_000L, "0:00:59"), viewModel.playerScreenState.value?.timerState)

        audioControllerStateFlow.value = audioControllerStateFlow.value.copy(millisLeft = 0L)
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
