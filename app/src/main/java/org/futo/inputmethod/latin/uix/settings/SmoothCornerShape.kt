package org.futo.inputmethod.latin.uix.settings

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.*

/** App-defined smoothing: 0 = circular, 1 = full fourth-order superellipse.
 * This normalized setting is not an Apple/Figma smoothing-percentage conversion.
 */
internal data class SmoothCornerShape(val radius: Dp, val smoothing: Float = 1f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val maxRadius = (min(size.width, size.height) / 2f).coerceAtLeast(0f)
        val r = with(density) { radius.toPx() }.coerceIn(0f, maxRadius)
        val power = 1f / (1f + smoothing.coerceIn(0f, 1f))
        val path = Path()
        val centers = listOf(size.width - r to r, size.width - r to size.height - r,
            r to size.height - r, r to r)
        centers.forEachIndexed { corner, (cx, cy) ->
            for (step in 0..32) {
                val angle = (-PI / 2 + corner * PI / 2 + step * PI / 64)
                val cos = cos(angle).toFloat(); val sin = sin(angle).toFloat()
                val x = cx + r * sign(cos) * abs(cos).pow(power)
                val y = cy + r * sign(sin) * abs(sin).pow(power)
                if (corner == 0 && step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
        }
        path.close()
        return Outline.Generic(path)
    }
}
