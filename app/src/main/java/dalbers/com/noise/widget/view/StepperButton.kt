@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import dalbers.com.noise.widget.StepTimerAction

@Composable
internal fun StepperButton(
    @DrawableRes icon: Int,
    description: String,
    direction: Int,
    size: Dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            GlanceModifier
                .size(size)
                .clickable(
                    actionRunCallback<StepTimerAction>(
                        actionParametersOf(StepTimerAction.directionKey to direction),
                    ),
                ).semantics { contentDescription = description },
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
            modifier = GlanceModifier.size(size * 0.45f),
        )
    }
}
