@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.widget.view.NoiseWidgetContent
import dalbers.com.noise.widget.view.WidgetTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class NoiseWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(setOf(DpSize(170.dp, 190.dp), DpSize(260.dp, 290.dp)))

    override suspend fun providePreview(
        context: Context,
        widgetCategory: Int,
    ) {
        provideContent {
            WidgetTheme {
                NoiseWidgetContent(
                    state =
                        WidgetState(
                            noiseType = NoiseType.PINK,
                            wavesEnabled = false,
                            fadeEnabled = false,
                            playing = false,
                            timerEndsAtElapsedMillis = null,
                            pausedMillisLeft = TimeUnit.MINUTES.toMillis(30),
                        ),
                )
            }
        }
    }

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val controller =
            withContext(Dispatchers.Main) {
                // Created on the main thread since it owns the audio player.
                context.widgetController().apply { startSyncing() }
            }
        val initialState = controller.soundState.value.toWidgetState()
        provideContent {
            val stateFlow =
                remember {
                    controller.soundState.map { it.toWidgetState() }.distinctUntilChanged()
                }
            val state by stateFlow.collectAsState(initialState)
            WidgetTheme { NoiseWidgetContent(state) }
        }
    }
}
