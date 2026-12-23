@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import dalbers.com.noise.audiocontrol.AudioController
import dalbers.com.noise.audiocontrol.SoundState
import dalbers.com.noise.shared.NoiseType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class WidgetState(
    val noiseType: NoiseType,
    val wavesEnabled: Boolean,
    val fadeEnabled: Boolean,
    val playing: Boolean,
    val timerEndsAtElapsedMillis: Long?,
    val pausedMillisLeft: Long,
)

fun SoundState.toWidgetState() =
    WidgetState(
        noiseType = noiseType,
        wavesEnabled = wavesIntensity.enabled,
        fadeEnabled = fadeEnabled,
        playing = playing,
        timerEndsAtElapsedMillis = timerEndsAtElapsedMillis,
        pausedMillisLeft = if (timerEndsAtElapsedMillis == null) timerMillisLeft else 0L,
    )

@Singleton
class WidgetController @Inject constructor(
    @ApplicationContext private val context: Context,
    val audioController: AudioController,
    private val coroutineScope: CoroutineScope,
) {
    private var syncing = false

    val soundState: StateFlow<SoundState> get() = audioController.stateFlow

    fun startSyncing() {
        if (syncing) return
        syncing = true
        coroutineScope.launch {
            audioController.stateFlow
                .map { it.toWidgetState() }
                .distinctUntilChanged()
                .drop(1)
                .collect { NoiseWidget().updateAll(context) }
        }
    }
}
