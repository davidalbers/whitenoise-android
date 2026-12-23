package dalbers.com.noise.widget.view

import dalbers.com.noise.shared.NoiseType
import dalbers.com.noise.shared.NoiseType.BROWN
import dalbers.com.noise.shared.NoiseType.FIRE
import dalbers.com.noise.shared.NoiseType.NATURE
import dalbers.com.noise.shared.NoiseType.PINK
import dalbers.com.noise.shared.NoiseType.RAIN
import dalbers.com.noise.shared.NoiseType.WHITE
import org.junit.Assert.assertEquals
import org.junit.Test

class CompactNoiseTypesTest {
    @Test
    fun `three slots show white, pink, and the last sound used`() {
        assertEquals(listOf(WHITE, PINK, RAIN), compactNoiseTypes(RAIN, 3))
        assertEquals(listOf(WHITE, PINK, BROWN), compactNoiseTypes(BROWN, 3))
    }

    @Test
    fun `three slots show brown when white or pink was used last`() {
        assertEquals(listOf(WHITE, PINK, BROWN), compactNoiseTypes(WHITE, 3))
        assertEquals(listOf(WHITE, PINK, BROWN), compactNoiseTypes(PINK, 3))
    }

    @Test
    fun `more slots fill in order and keep the last sound used`() {
        assertEquals(listOf(WHITE, PINK, BROWN, NATURE), compactNoiseTypes(PINK, 4))
        assertEquals(listOf(WHITE, PINK, BROWN, NATURE, RAIN), compactNoiseTypes(RAIN, 5))
        assertEquals(listOf(WHITE, PINK, BROWN, NATURE, FIRE, RAIN), compactNoiseTypes(FIRE, 6))
    }

    @Test
    fun `no last sound falls back to the usual order`() {
        assertEquals(listOf(WHITE, PINK, BROWN), compactNoiseTypes(NoiseType.NONE, 3))
    }
}
