@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import dalbers.com.noise.R
import dalbers.com.noise.shared.NoiseType

private val NoiseRingInset = 5.dp

internal val ButtonCornerRadius = 24.dp

@Composable
internal fun NoiseButton(
    noiseType: NoiseType,
    selected: Boolean,
    height: Dp,
    action: Action,
    modifier: GlanceModifier,
    showPause: Boolean = false,
) {
    val context = LocalContext.current
    val label = context.getString(noiseType.label)
    val outer =
        modifier
            .clickable(action)
            .semantics {
                contentDescription =
                    when {
                        showPause -> context.getString(R.string.widget_pause_sound, label)
                        selected -> context.getString(R.string.widget_selected, label)
                        else -> label
                    }
            }
    Box(
        modifier =
            if (selected) {
                outer
                    .background(
                        ImageProvider(R.drawable.widget_ring),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                    ).padding(NoiseRingInset)
            } else {
                outer
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(noiseType.orbColor())
                    .cornerRadius(if (selected) ButtonCornerRadius - NoiseRingInset else ButtonCornerRadius),
        ) {
            val icon = if (showPause) R.drawable.widget_ic_pause else noiseType.iconDrawable()
            icon?.let {
                Image(
                    provider = ImageProvider(it),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(noiseType.iconColor()),
                    modifier = GlanceModifier.size(height * 0.36f),
                )
            }
        }
    }
}
