@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import dalbers.com.noise.R
import dalbers.com.noise.service.AudioPlayerService
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.defaultNoiseTypes
import dalbers.com.noise.widget.PauseAction
import dalbers.com.noise.widget.WidgetState

internal val CompactMaxSize = 150.dp

private val CompactMinButtonLength = 52.dp
private val CompactGap = 6.dp

fun compactNoiseTypes(
    current: NoiseType,
    count: Int,
): List<NoiseType> {
    val shown = defaultNoiseTypes.take(count)
    return if (current in shown || current !in defaultNoiseTypes) shown else shown.dropLast(1) + current
}

@Composable
internal fun CompactContent(
    state: WidgetState,
    width: Dp,
    height: Dp,
) {
    val context = LocalContext.current
    val vertical = height > width
    val length = if (vertical) height else width
    val thickness = if (vertical) width else height
    val padding = (thickness * 0.06f).coerceIn(4.dp, 8.dp)
    val fits = ((length - padding * 2 + CompactGap) / (CompactMinButtonLength + CompactGap)).toInt()
    val noiseTypes = compactNoiseTypes(state.noiseType, fits.coerceIn(3, defaultNoiseTypes.size))
    val buttonLength = (length - padding * 2 - CompactGap * (noiseTypes.size - 1)) / noiseTypes.size
    val iconBasis = min(thickness - padding * 2, buttonLength)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(padding),
    ) {
        FilledLine(noiseTypes, vertical, CompactGap) { noiseType, modifier ->
            val current = noiseType == state.noiseType
            val playing = current && state.playing
            NoiseButton(
                noiseType = noiseType,
                selected = current,
                height = iconBasis,
                showPause = playing,
                action =
                    if (playing) {
                        actionRunCallback<PauseAction>()
                    } else {
                        actionStartService(
                            AudioPlayerService.widgetPlayIntent(context, noiseType),
                            isForegroundService = true,
                        )
                    },
                modifier = modifier,
            )
        }
    }
}
