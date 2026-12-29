package dalbers.com.noise.audiocontrol

import kotlin.math.abs
import kotlin.math.max

/** Many small float changes can add up to just short of the target. */
private const val ROUNDING_ERROR = 0.0001f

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

    /** Moves at a rate that covers [distance] in [durationMillis]. */
    fun moveTo(
        newTarget: Float,
        durationMillis: Long,
        distance: Float = abs(newTarget - value),
    ) {
        target = newTarget
        changePerMilli = distance / durationMillis
    }

    /** Redirects a move that's underway. It can speed up to arrive in [durationMillis], but never slows down. */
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
