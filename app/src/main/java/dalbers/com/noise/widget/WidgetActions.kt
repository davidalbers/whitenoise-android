@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dalbers.com.noise.audiocontrol.AudioController
import dalbers.com.noise.shared.NoiseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NoiseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = NoiseWidget()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetController(): WidgetController
}

fun Context.widgetController(): WidgetController =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java).widgetController()

private suspend fun Context.withController(block: AudioController.() -> Unit) {
    withContext(Dispatchers.Main) {
        val controller = widgetController()
        controller.startSyncing()
        controller.audioController.block()
    }
    NoiseWidget().updateAll(this)
}

class SelectNoiseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val noiseType = parameters[noiseTypeKey]?.let { name -> NoiseType.entries.firstOrNull { it.name == name } } ?: return
        context.withController { setNoiseType(noiseType) }
    }

    companion object {
        val noiseTypeKey = ActionParameters.Key<String>("noiseType")
    }
}

class ToggleWavesAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) = context.withController { toggleWaves() }
}

class ToggleFadeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) = context.withController { toggleFade() }
}

class PauseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) = context.withController { pause() }
}

class StepTimerAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val direction = parameters[directionKey] ?: return
        context.withController { stepTimer(direction) }
    }

    companion object {
        val directionKey = ActionParameters.Key<Int>("direction")
    }
}
