package dalbers.com.noise.shared

import androidx.annotation.StringRes
import dalbers.com.noise.R

/**
 * How deep the volume dips while waves are on. [minVolumePercent] is the trough of each wave
 * as a fraction of the current max volume. Values match the iOS app.
 */
enum class WavesIntensity(
    val prefValue: String,
    @StringRes val label: Int,
    val minVolumePercent: Float,
) {
    OFF("off", R.string.waves_off, 1f),
    LOW("low", R.string.waves_low, 0.5f),
    MEDIUM("medium", R.string.waves_medium, 0.3f),
    HIGH("high", R.string.waves_high, 0.1f),
    ;

    val enabled: Boolean get() = this != OFF

    companion object {
        fun fromPrefValue(prefValue: String?): WavesIntensity? = entries.firstOrNull { it.prefValue == prefValue }
    }
}
