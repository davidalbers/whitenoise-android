@file:RequiresApi(Build.VERSION_CODES.S)

package dalbers.com.noise.widget.view

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.GlanceModifier
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size

@Composable
internal fun <T> FilledLine(
    items: List<T>,
    vertical: Boolean,
    gap: Dp,
    content: @Composable (T, GlanceModifier) -> Unit,
) {
    if (!vertical) {
        Row(modifier = GlanceModifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val (before, after) = gapSplit(index, items.size, gap)
                Box(GlanceModifier.defaultWeight().fillMaxHeight().padding(start = before, end = after)) {
                    content(item, GlanceModifier.fillMaxSize())
                }
            }
        }
    } else {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val (before, after) = gapSplit(index, items.size, gap)
                Box(GlanceModifier.defaultWeight().fillMaxWidth().padding(top = before, bottom = after)) {
                    content(item, GlanceModifier.fillMaxSize())
                }
            }
        }
    }
}

/**
 * Evenly space items in a row/column. Glance only allows 10 items and adding spacers will push you
 * over the edge easily. Use this as a workaround.
 */
private fun gapSplit(
    index: Int,
    count: Int,
    gap: Dp,
): Pair<Dp, Dp> = gap * index / count to gap * (count - 1 - index) / count

@Composable
internal fun <T> FilledRow(
    items: List<T>,
    height: Dp,
    gap: Dp = height * 0.2f,
    content: @Composable (T, GlanceModifier) -> Unit,
) {
    // Glance more than 10 items, so use gaps as padding rather than Spacers.
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        items.forEachIndexed { index, item ->
            val (before, after) = gapSplit(index, items.size, gap)
            Box(GlanceModifier.defaultWeight().height(height).padding(start = before, end = after)) {
                content(item, GlanceModifier.fillMaxSize())
            }
        }
    }
}
