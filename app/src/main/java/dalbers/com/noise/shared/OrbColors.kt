package dalbers.com.noise.shared

import androidx.compose.ui.graphics.Color

/** Shared by the player screen and the widget, so the two show the same colors. */
data class OrbColors(
    val highlight: Color,
    val base: Color,
    val ring: Color,
)

fun NoiseType.orbColors(dark: Boolean): OrbColors =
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
