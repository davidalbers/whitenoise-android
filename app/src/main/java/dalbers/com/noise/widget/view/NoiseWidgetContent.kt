@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.DynamicThemeColorProviders
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dalbers.com.noise.R
import dalbers.com.noise.shared.MainActivity
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.widget.SelectNoiseAction
import dalbers.com.noise.widget.WidgetState

private val WidgetNoiseRows =
    listOf(
        listOf(NoiseType.WHITE, NoiseType.PINK, NoiseType.BROWN),
        listOf(NoiseType.NATURE, NoiseType.FIRE, NoiseType.RAIN),
    )

@Composable
internal fun WidgetTheme(content: @Composable () -> Unit) = GlanceTheme(colors = DynamicThemeColorProviders, content = content)

private class WidgetDimensions(
    width: Dp,
    height: Dp,
) {
    val padding = (min(width, height) * 0.08f).coerceIn(10.dp, 20.dp)
    val buttonHeight: Dp
    val pillHeight: Dp
    val titleFontSize: Float

    init {
        val titleHeight = (height * 0.09f).coerceIn(14.dp, 26.dp)
        titleFontSize = titleHeight.value * 0.75f
        val availableWidth = width - padding * 2
        val availableHeight = height - padding * 2 - titleHeight
        buttonHeight = min(min(availableWidth / 3.5f, availableHeight / 4.7f), 76.dp)
        pillHeight = buttonHeight * 0.82f
    }
}

@Composable
internal fun NoiseWidgetContent(state: WidgetState) {
    val size = LocalSize.current
    if (size.height < CompactMaxSize || size.width < CompactMaxSize) {
        CompactContent(state, size.width, size.height)
        return
    }
    val dimensions = WidgetDimensions(size.width, size.height)
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .padding(dimensions.padding),
    ) {
        Text(
            text = LocalContext.current.getString(R.string.widget_title),
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = dimensions.titleFontSize.sp,
                    fontWeight = FontWeight.Medium,
                ),
            maxLines = 1,
            modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
        )
        Spacer(GlanceModifier.defaultWeight())
        WidgetNoiseRows.forEach { row ->
            FilledRow(row, dimensions.buttonHeight) { noiseType, modifier ->
                NoiseButton(
                    noiseType = noiseType,
                    selected = noiseType == state.noiseType,
                    height = dimensions.buttonHeight,
                    action =
                        actionRunCallback<SelectNoiseAction>(
                            actionParametersOf(SelectNoiseAction.noiseTypeKey to noiseType.name),
                        ),
                    modifier = modifier,
                )
            }
            Spacer(GlanceModifier.defaultWeight())
        }
        ControlsRow(state, dimensions.buttonHeight)
        Spacer(GlanceModifier.defaultWeight())
        TimerPill(state, dimensions.pillHeight, dimensions.buttonHeight)
    }
}
