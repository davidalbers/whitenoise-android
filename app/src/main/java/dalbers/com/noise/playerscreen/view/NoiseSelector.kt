package dalbers.com.noise.playerscreen.view

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.ThemePreviews
import dalbers.com.noise.shared.WhiteNoiseTheme
import dalbers.com.noise.shared.WhiteNoiseTypography
import dalbers.com.noise.shared.defaultNoiseTypes
import dalbers.com.noise.shared.isWhiteNoiseDarkTheme
import kotlinx.coroutines.flow.first

private val OrbSize = 64.dp
private val RingWidth = 3.75.dp
private val RingGap = 0.5.dp

private val RingSize = OrbSize + (RingGap + RingWidth) * 2
private val OrbFrameSize = 74.dp
private val ItemSpacing = 24.dp
private val EdgeFadeWidth = 64.dp

@Composable
fun NoiseSelector(
    state: NoiseType,
    modifier: Modifier = Modifier,
    noiseTypes: List<NoiseType> = defaultNoiseTypes,
    onChange: (NoiseType) -> Unit,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    // Keep the selected noise centered
    LaunchedEffect(state) {
        val index = noiseTypes.indexOf(state)
        if (index < 0) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.viewportSize.width }.first { it > 0 }
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            listState.animateScrollToItem(index)
        }
        listState.animateScrollBy(listState.centeringDelta(index))
    }

    val startFade by animateFloatAsState(
        targetValue = if (listState.canScrollBackward) 1f else 0f,
        animationSpec = tween(200),
        label = "startFade",
    )
    val endFade by animateFloatAsState(
        targetValue = if (listState.canScrollForward) 1f else 0f,
        animationSpec = tween(200),
        label = "endFade",
    )

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(ItemSpacing, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = ItemSpacing),
        modifier =
            modifier
                .fillMaxWidth()
                .selectableGroup()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawEdgeFade(startFade, atStart = true)
                    drawEdgeFade(endFade, atStart = false)
                },
    ) {
        itemsIndexed(noiseTypes, key = { _, type -> type.name }) { _, noiseType ->
            val selected = state == noiseType
            NoiseOrb(
                noiseType = noiseType,
                selected = selected,
                modifier =
                    Modifier.selectable(
                        selected = selected,
                        interactionSource = null,
                        indication = null,
                        role = Role.RadioButton,
                    ) {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onChange(noiseType)
                        }
                    },
            )
        }
    }
}

@Composable
private fun NoiseOrb(
    noiseType: NoiseType,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = noiseType.orbColors(isWhiteNoiseDarkTheme())
    val ringWidth by animateDpAsState(
        targetValue = if (selected) RingWidth else 0.dp,
        animationSpec = tween(200),
        label = "ringWidth",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(OrbFrameSize),
        ) {
            if (ringWidth > 0.dp) {
                Box(
                    Modifier
                        .size(RingSize)
                        .border(ringWidth, colors.ring, CircleShape),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(OrbSize)
                        .dropShadow(
                            shape = CircleShape,
                            shadow =
                                Shadow(
                                    radius = 8.dp,
                                    color = colors.ring.copy(alpha = 0.15f),
                                    offset = DpOffset(2.dp, 4.dp),
                                ),
                        ).drawBehind {
                            val start = 6.dp.toPx()
                            val end = 37.dp.toPx()
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        (start / end) to colors.highlight,
                                        1f to colors.base,
                                        center = Offset(size.width * 0.38f, size.height * 0.32f),
                                        radius = end,
                                    ),
                            )
                        },
            ) {
                noiseType.icon()?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        Text(
            text = stringResource(id = noiseType.label),
            style = WhiteNoiseTypography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun DrawScope.drawEdgeFade(
    fade: Float,
    atStart: Boolean,
) {
    if (fade <= 0f) return
    val fadeWidth = EdgeFadeWidth.toPx().coerceAtMost(size.width / 2)
    val left = if (atStart) 0f else size.width - fadeWidth
    val edge = Color.Black.copy(alpha = 1f - fade)
    drawRect(
        brush =
            Brush.horizontalGradient(
                0f to if (atStart) edge else Color.Black,
                1f to if (atStart) Color.Black else edge,
                startX = left,
                endX = left + fadeWidth,
            ),
        topLeft = Offset(left, 0f),
        size = size.copy(width = fadeWidth),
        blendMode = BlendMode.DstIn,
    )
}

private fun LazyListState.centeringDelta(index: Int): Float {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return 0f
    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    return item.offset + item.size / 2f - viewportCenter
}

private data class OrbColors(
    val highlight: Color,
    val base: Color,
    val ring: Color,
)

private fun NoiseType.orbColors(dark: Boolean): OrbColors =
    when (this) {
        NoiseType.WHITE -> OrbColors(Color(0xFFE2E4E4), Color(0xFFC6C9C9), Color(0xFFBEC0C0))
        NoiseType.PINK ->
            if (dark) {
                OrbColors(Color(0xFFFFECEB), Color(0xFFFFCFCB), Color(0xFFFFCFCB))
            } else {
                OrbColors(Color(0xFFFFB8D1), Color(0xFFFF98BC), Color(0xFFFF98BC))
            }
        NoiseType.BROWN ->
            if (dark) {
                OrbColors(Color(0xFFCFBCB6), Color(0xFFA1887F), Color(0xFFA1887F))
            } else {
                OrbColors(Color(0xFFC4A690), Color(0xFF967861), Color(0xFF967861))
            }
        NoiseType.NATURE ->
            if (dark) {
                OrbColors(Color(0xFF56D667), Color(0xFF2E9E3D), Color(0xFF2E9E3D))
            } else {
                OrbColors(Color(0xFF48BD5A), Color(0xFF248533), Color(0xFF248533))
            }
        NoiseType.FIRE ->
            if (dark) {
                OrbColors(Color(0xFFFF8632), Color(0xFFF27319), Color(0xFFF2731A))
            } else {
                OrbColors(Color(0xFFFF7726), Color(0xFFD9590D), Color(0xFFD9590D))
            }
        NoiseType.RAIN ->
            if (dark) {
                OrbColors(Color(0xFF5DA2FF), Color(0xFF408CF2), Color(0xFF408CF2))
            } else {
                OrbColors(Color(0xFF5096FF), Color(0xFF2E73D9), Color(0xFF2E73D9))
            }
        NoiseType.NONE -> OrbColors(Color.Transparent, Color.Transparent, Color.Transparent)
    }

private fun NoiseType.icon(): ImageVector? =
    when (this) {
        NoiseType.NATURE -> Icons.Filled.Park
        NoiseType.FIRE -> Icons.Filled.LocalFireDepartment
        NoiseType.RAIN -> Icons.Filled.WaterDrop
        else -> null
    }

@ThemePreviews
@Composable
private fun NoiseSelectorPreview() {
    WhiteNoiseTheme {
        Surface {
            NoiseSelector(state = NoiseType.NATURE) {}
        }
    }
}

@ThemePreviews
@Composable
private fun NoiseSelectorWhiteSelectedPreview() {
    WhiteNoiseTheme {
        Surface {
            NoiseSelector(state = NoiseType.WHITE) {}
        }
    }
}
