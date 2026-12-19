package com.uad.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the Expressive 10-point scalloped gear logo on a soft squircle container.
 */
@Composable
fun ExpressiveGearIcon(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    gearColor: Color = MaterialTheme.colorScheme.primary,
    showContainer: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        if (showContainer) {
            val radius = w * 0.28f
            drawRoundRect(
                color = backgroundColor,
                cornerRadius = CornerRadius(radius, radius)
            )
        }

        val teeth = 10
        val scale = if (showContainer) 0.36f else 0.46f
        val rOuter = w * scale
        val rInner = rOuter * 0.77f
        val points = ArrayList<Offset>(teeth * 2)

        for (i in 0 until teeth) {
            val aMid = (2.0 * PI * i) / teeth
            val aNext = (2.0 * PI * (i + 1)) / teeth
            val aVal = (aMid + aNext) / 2.0
            points.add(Offset(cx + (rOuter * cos(aMid)).toFloat(), cy + (rOuter * sin(aMid)).toFloat()))
            points.add(Offset(cx + (rInner * cos(aVal)).toFloat(), cy + (rInner * sin(aVal)).toFloat()))
        }

        val mids = List(points.size) { i ->
            val p1 = points[i]
            val p2 = points[(i + 1) % points.size]
            Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
        }

        val gearPath = Path().apply {
            fillType = PathFillType.EvenOdd
            moveTo(mids.last().x, mids.last().y)
            for (i in points.indices) {
                val c = points[i]
                val m = mids[i]
                quadraticTo(c.x, c.y, m.x, m.y)
            }
            close()

            val holeRadius = rOuter * 0.34f
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - holeRadius,
                    top = cy - holeRadius,
                    right = cx + holeRadius,
                    bottom = cy + holeRadius
                )
            )
        }

        drawPath(path = gearPath, color = gearColor)
    }
}
