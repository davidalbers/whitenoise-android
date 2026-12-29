package dalbers.com.noise.audiocontrol

import kotlin.math.abs
import kotlin.math.max

private const val ROUNDING_ERROR = 0.0001f

/**
 * The math behind smooth volume changes. Calculates the changes for a given target.
 */
class Ramp(
    initialValue: Float,
) {
    var value = initialValue
        private set
    private var target = initialValue
    private var changePerMilli = 0f

    val isMoving: Boolean get() = value != target

    fun snapTo(newValue: Float) {
        value = newValue
        target = newValue
    }

    fun stop() = snapTo(value)

    fun moveTo(
        newTarget: Float,
        durationMillis: Long,
        distance: Float = abs(newTarget - value),
    ) {
        target = newTarget
        changePerMilli = distance / durationMillis
    }

    fun retarget(
        newTarget: Float,
        durationMillis: Long,
    ) {
        target = newTarget
        changePerMilli = max(changePerMilli, abs(newTarget - value) / durationMillis)
    }

    fun advance(millis: Long) {
        val maxChange = changePerMilli * millis
        val remaining = target - value
        value = if (abs(remaining) <= maxChange + ROUNDING_ERROR) target else value + remaining.coerceIn(-maxChange, maxChange)
    }
}
