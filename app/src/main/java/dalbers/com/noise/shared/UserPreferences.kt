package dalbers.com.noise.shared

import android.content.SharedPreferences
import javax.inject.Inject
import androidx.core.content.edit

@Deprecated("Used in an older version of the app")
const val PREF_USE_DARK_MODE_KEY_LEGACY = "pref_use_dark_mode"
const val PREF_USE_DARK_MODE_KEY = "pref_use_dark_mode_v2"

@Deprecated("Used in an older version of the app")
const val PREF_WAVE_INTERVAL_KEY_LEGACY = "pref_oscillate_interval"
const val PREF_WAVE_INTERVAL_KEY = "pref_wave_interval"
const val PREF_PLAY_OVER = "pref_play_over"
const val PREF_LAST_USED_COLOR = "last_used_color"
const val PREF_LAST_VOLUME = "last_volume"

@Deprecated("Replaced by PREF_WAVES_INTENSITY")
const val PREF_LAST_USED_WAVY = "last_used_wavy"

const val PREF_WAVES_INTENSITY = "waves_intensity"
const val PREF_LAST_ENABLED_WAVES_INTENSITY = "last_enabled_waves_intensity"
const val PREF_LAST_USED_FADE = "last_used_fade"
const val PREF_LAST_TIMER_TIME = "last_timer_time"
const val PREF_TIMER_ENABLED = "PREF_TIMER_ENABLED"
const val PREF_CUSTOM_TIMER_TIME = "custom_timer_time"

enum class DarkModeSetting(
    val key: Int,
) {
    AUTO(0),
    LIGHT(1),
    DARK(2),
}

interface UserPreferences {
    fun playOver(): Boolean

    fun waveIntervalMillis(): Int

    var lastUsedColor: NoiseType
    var lastUsedVolume: Float
    var wavesIntensity: WavesIntensity

    val lastEnabledWavesIntensity: WavesIntensity
    var lastUsedFade: Boolean
    var lastTimerTimeMillis: Long
    var customTimerMillis: Long
    var timerEnabled: Boolean

    fun migrateLegacyPreferences()
}

class UserPreferencesImpl @Inject constructor(
    private val sharedPreferences: SharedPreferences,
) : UserPreferences {
    override fun playOver(): Boolean = sharedPreferences.getBoolean(PREF_PLAY_OVER, false)

    override fun waveIntervalMillis(): Int =
        when (sharedPreferences.getInt(PREF_WAVE_INTERVAL_KEY, 0)) {
            0 -> 8000
            1 -> 10000
            2 -> 12000
            3 -> 15000
            4 -> 30000
            else -> error("Unexpected preference")
        }

    override var lastUsedColor: NoiseType
        get() {
            val prefString = sharedPreferences.getString(PREF_LAST_USED_COLOR, NoiseType.WHITE.prefValue)
            return NoiseType.fromPrefValue(prefString ?: NoiseType.WHITE.prefValue)
        }
        set(value) {
            sharedPreferences.edit().putString(PREF_LAST_USED_COLOR, value.prefValue).apply()
        }

    override var lastUsedVolume: Float
        get() {
            return sharedPreferences.getFloat(PREF_LAST_VOLUME, 1.0f)
        }
        set(value) {
            sharedPreferences.edit().putFloat(PREF_LAST_VOLUME, value).apply()
        }

    override var wavesIntensity: WavesIntensity
        get() {
            WavesIntensity.fromPrefValue(sharedPreferences.getString(PREF_WAVES_INTENSITY, null))?.let { return it }
            // Older versions stored waves as an on/off toggle
            @Suppress("DEPRECATION")
            val legacyWavesEnabled = sharedPreferences.getBoolean(PREF_LAST_USED_WAVY, false)
            return if (legacyWavesEnabled) WavesIntensity.MEDIUM else WavesIntensity.OFF
        }
        set(value) {
            sharedPreferences
                .edit {
                    putString(PREF_WAVES_INTENSITY, value.prefValue)
                    if (value.enabled) putString(PREF_LAST_ENABLED_WAVES_INTENSITY, value.prefValue)
                }
        }

    override val lastEnabledWavesIntensity: WavesIntensity
        get() =
            WavesIntensity
                .fromPrefValue(sharedPreferences.getString(PREF_LAST_ENABLED_WAVES_INTENSITY, null))
                ?.takeIf { it.enabled }
                ?: wavesIntensity.takeIf { it.enabled }
                ?: WavesIntensity.MEDIUM

    override var lastUsedFade: Boolean
        get() {
            return sharedPreferences.getBoolean(PREF_LAST_USED_FADE, false)
        }
        set(value) {
            sharedPreferences.edit().putBoolean(PREF_LAST_USED_FADE, value).apply()
        }

    override var lastTimerTimeMillis: Long
        get() {
            return sharedPreferences.getLong(PREF_LAST_TIMER_TIME, 0)
        }
        set(value) {
            sharedPreferences.edit().putLong(PREF_LAST_TIMER_TIME, value).apply()
        }

    override var timerEnabled: Boolean
        get() {
            return sharedPreferences.getBoolean(PREF_TIMER_ENABLED, false)
        }
        set(value) {
            sharedPreferences.edit().putBoolean(PREF_TIMER_ENABLED, value).apply()
        }

    override var customTimerMillis: Long
        get() {
            return sharedPreferences.getLong(PREF_CUSTOM_TIMER_TIME, 0)
        }
        set(value) {
            sharedPreferences.edit().putLong(PREF_CUSTOM_TIMER_TIME, value).apply()
        }

    override fun migrateLegacyPreferences() {
        val legacyWavePrefString = sharedPreferences.getString(PREF_WAVE_INTERVAL_KEY_LEGACY, "") ?: ""
        if (legacyWavePrefString.isNotEmpty()) {
            val newWavePref =
                when (Integer.parseInt(legacyWavePrefString)) {
                    8 -> 0
                    10 -> 1
                    12 -> 2
                    15 -> 3
                    30 -> 4
                    else -> 0
                }
            sharedPreferences.edit().putInt(PREF_WAVE_INTERVAL_KEY, newWavePref).apply()
        }
        val legacyUsedDarkMode = sharedPreferences.getBoolean(PREF_USE_DARK_MODE_KEY_LEGACY, false)
        if (legacyUsedDarkMode) {
            sharedPreferences.edit().putInt(PREF_USE_DARK_MODE_KEY, DarkModeSetting.DARK.key).apply()
        }
    }
}
