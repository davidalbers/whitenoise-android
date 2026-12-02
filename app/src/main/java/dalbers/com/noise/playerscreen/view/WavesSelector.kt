package dalbers.com.noise.playerscreen.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dalbers.com.noise.R
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WavesIntensity
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.WhiteNoiseTypography

@Composable
fun WavesSelector(
    intensity: WavesIntensity,
    modifier: Modifier = Modifier,
    onChange: (WavesIntensity) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Text(
            text = stringResource(id = R.string.wave_label),
            style = WhiteNoiseTypography.titleLarge,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            WavesIntensity.entries.forEach { level ->
                SelectableChip(
                    label = stringResource(id = level.label),
                    selected = intensity == level,
                ) {
                    if (intensity != level) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onChange(level)
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun WavesSelectorPreview() {
    WhiteNoiseTheme {
        Surface {
            WavesSelector(intensity = WavesIntensity.MEDIUM) {}
        }
    }
}
