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
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import dalbers.com.noise.R
import dalbers.com.noise.service.AudioPlayerService
import dalbers.com.noise.widget.PauseAction
import dalbers.com.noise.widget.ToggleFadeAction
import dalbers.com.noise.widget.ToggleWavesAction
import dalbers.com.noise.widget.WidgetState

@Composable
internal fun ControlsRow(
    state: WidgetState,
    height: Dp,
) {
    val context = LocalContext.current
    FilledRow(listOf(0, 1, 2), height) { index, modifier ->
        when (index) {
            0 ->
                ControlButton(
                    icon = R.drawable.widget_ic_waves,
                    filled = state.wavesEnabled,
                    description = context.toggleDescription(R.string.wave_label, state.wavesEnabled),
                    action = actionRunCallback<ToggleWavesAction>(),
                    iconSize = height * 0.46f,
                    modifier = modifier,
                )
            1 ->
                ControlButton(
                    icon = R.drawable.widget_ic_fade,
                    filled = state.fadeEnabled,
                    description = context.toggleDescription(R.string.fade_label, state.fadeEnabled),
                    action = actionRunCallback<ToggleFadeAction>(),
                    iconSize = height * 0.46f,
                    modifier = modifier,
                )
            else ->
                ControlButton(
                    icon = if (state.playing) R.drawable.widget_ic_pause else R.drawable.widget_ic_play,
                    filled = true,
                    description = context.getString(if (state.playing) R.string.audio_pause else R.string.audio_play),
                    action =
                        if (state.playing) {
                            actionRunCallback<PauseAction>()
                        } else {
                            actionStartService(
                                AudioPlayerService.widgetPlayIntent(context),
                                isForegroundService = true,
                            )
                        },
                    iconSize = height * 0.46f,
                    modifier = modifier,
                )
        }
    }
}

@Composable
private fun ControlButton(
    @DrawableRes icon: Int,
    filled: Boolean,
    description: String,
    action: Action,
    iconSize: Dp,
    modifier: GlanceModifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .background(if (filled) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer)
                .cornerRadius(ButtonCornerRadius)
                .clickable(action)
                .semantics { contentDescription = description },
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(if (filled) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurface),
            modifier = GlanceModifier.size(iconSize),
        )
    }
}
