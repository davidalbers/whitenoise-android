@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dalbers.com.noise.R
import dalbers.com.noise.widget.WidgetState

@Composable
internal fun TimerPill(
    state: WidgetState,
    height: Dp,
    buttonHeight: Dp,
) {
    val context = LocalContext.current
    val fontSize = (buttonHeight.value * 0.3f).coerceIn(12f, 22f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            GlanceModifier
                .fillMaxWidth()
                .height(height)
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(height / 2),
    ) {
        StepperButton(
            icon = R.drawable.widget_ic_remove,
            description = context.getString(R.string.widget_timer_decrease),
            direction = -1,
            size = height,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier.defaultWeight(),
        ) {
            val endsAt = state.timerEndsAtElapsedMillis
            if (endsAt != null) {
                Countdown(endsAt, fontSize)
            } else {
                val millisLeft = state.pausedMillisLeft
                val text =
                    if (millisLeft > 0L) {
                        DateUtils.formatElapsedTime(millisLeft / 1000)
                    } else {
                        context.getString(R.string.widget_no_timer)
                    }
                Text(
                    text = text,
                    maxLines = 1,
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = fontSize.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        StepperButton(
            icon = R.drawable.widget_ic_add,
            description = context.getString(R.string.widget_timer_increase),
            direction = 1,
            size = height,
        )
    }
}
