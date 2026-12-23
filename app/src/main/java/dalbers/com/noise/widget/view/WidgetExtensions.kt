@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.unit.ColorProvider
import dalbers.com.noise.R
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.orbColors
import androidx.glance.color.ColorProvider as DayNightColorProvider

internal fun Context.toggleDescription(
    labelRes: Int,
    on: Boolean,
): String = getString(if (on) R.string.widget_toggle_on else R.string.widget_toggle_off, getString(labelRes))

internal fun Context.withNightMode(night: Boolean): Context {
    val config = Configuration(resources.configuration)
    val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
    return createConfigurationContext(config)
}

@Composable
internal fun NoiseType.orbColor(): ColorProvider =
    if (this == NoiseType.NONE) {
        GlanceTheme.colors.secondaryContainer
    } else {
        DayNightColorProvider(day = orbColors(dark = false).base, night = orbColors(dark = true).base)
    }

internal fun NoiseType.iconColor(): ColorProvider =
    when (this) {
        NoiseType.WHITE, NoiseType.PINK -> ColorProvider(Color(0xFF1F1B18))
        else -> ColorProvider(Color.White)
    }

@DrawableRes
internal fun NoiseType.iconDrawable(): Int? =
    when (this) {
        NoiseType.NATURE -> R.drawable.widget_ic_park
        NoiseType.FIRE -> R.drawable.widget_ic_fire
        NoiseType.RAIN -> R.drawable.widget_ic_water_drop
        else -> null
    }
