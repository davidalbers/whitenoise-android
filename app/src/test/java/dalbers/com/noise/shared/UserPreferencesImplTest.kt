package dalbers.com.noise.shared

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UserPreferencesImplTest {
    private val sharedPreferences =
        RuntimeEnvironment
            .getApplication()
            .getSharedPreferences("test", Context.MODE_PRIVATE)
    private val preferences = UserPreferencesImpl(sharedPreferences)

    @Test
    fun `last enabled waves intensity defaults to medium`() {
        assertEquals(WavesIntensity.MEDIUM, preferences.lastEnabledWavesIntensity)
    }

    @Test
    fun `last enabled waves intensity survives turning waves off`() {
        preferences.wavesIntensity = WavesIntensity.HIGH
        preferences.wavesIntensity = WavesIntensity.OFF

        assertEquals(WavesIntensity.OFF, preferences.wavesIntensity)
        assertEquals(WavesIntensity.HIGH, preferences.lastEnabledWavesIntensity)
    }

    @Test
    fun `last enabled waves intensity falls back to the current intensity when never saved`() {
        // Saved before last_enabled_waves_intensity existed
        sharedPreferences.edit().putString(PREF_WAVES_INTENSITY, WavesIntensity.LOW.prefValue).commit()

        assertEquals(WavesIntensity.LOW, preferences.lastEnabledWavesIntensity)
    }
}
