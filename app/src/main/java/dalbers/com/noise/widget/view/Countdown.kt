@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import dalbers.com.noise.R

/** Use an AndroidView so the widget doesn't need to redraw every second. */
@Composable
internal fun Countdown(
    endsAtElapsedMillis: Long,
    fontSize: Float,
) {
    val context = LocalContext.current
    val textColor = GlanceTheme.colors.onSurface
    val remoteViews =
        RemoteViews(context.packageName, R.layout.widget_timer_chronometer).apply {
            val id = R.id.widget_timer_chronometer
            setColorInt(
                id,
                "setTextColor",
                textColor.getColor(context.withNightMode(false)).toArgb(),
                textColor.getColor(context.withNightMode(true)).toArgb(),
            )
            setChronometer(R.id.widget_timer_chronometer, endsAtElapsedMillis, null, true)
            setChronometerCountDown(R.id.widget_timer_chronometer, true)
            setTextViewTextSize(R.id.widget_timer_chronometer, TypedValue.COMPLEX_UNIT_SP, fontSize)
        }
    AndroidRemoteViews(remoteViews)
}
