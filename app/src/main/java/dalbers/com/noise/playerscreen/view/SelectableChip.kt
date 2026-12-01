package dalbers.com.noise.playerscreen.view

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.WhiteNoiseTypography

private val ChipShape = RoundedCornerShape(12.dp)

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.onSurface else colors.surfaceContainerHigh,
        animationSpec = tween(150),
        label = "chipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.surface else colors.onSurface,
        animationSpec = tween(150),
        label = "chipContent",
    )
    Surface(
        selected = selected,
        onClick = onClick,
        shape = ChipShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.12f)),
        modifier = modifier.semantics { role = Role.RadioButton },
    ) {
        Text(
            text = label,
            style = WhiteNoiseTypography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@ThemePreviews
@Composable
private fun SelectableChipPreview() {
    WhiteNoiseTheme {
        Surface {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectableChip(label = "Selected", selected = true) {}
                SelectableChip(label = "Unselected", selected = false) {}
            }
        }
    }
}
