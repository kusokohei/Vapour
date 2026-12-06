package com.example.myapplication.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A ring that is deliberately not a circle. Eight points sit on a circle, each
 * pushed in or out by a small sine term, then joined with Catmull-Rom smoothing
 * so the outline reads as drawn by hand. Drawn twice: a wide faint pass for the
 * glow, a thin solid pass for the line.
 */
@Composable
fun BlobRing(
    text: String,
    size: Dp = 72.dp,
    color: Color = Ink.Accent,
    textStyle: TextStyle = Type.score,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics { contentDescription = text },
        ) {
            val r = this.size.minDimension / 2f - 6.dp.toPx()
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            val points = (0 until 8).map { i ->
                val angle = (i / 8f) * 2f * PI.toFloat()
                val radius = r * (1f + 0.055f * sin(i * 2.7f))
                Offset(cx + cos(angle) * radius, cy + sin(angle) * radius)
            }

            val path = Path()
            path.moveTo(points[0].x, points[0].y)
            for (i in 0 until 8) {
                val p0 = points[(i - 1 + 8) % 8]
                val p1 = points[i]
                val p2 = points[(i + 1) % 8]
                val p3 = points[(i + 2) % 8]
                // Catmull-Rom to cubic Bezier: the tangents come from the neighbours.
                val c1 = p1 + (p2 - p0) / 6f
                val c2 = p2 - (p3 - p1) / 6f
                path.cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
            }
            path.close()

            drawPath(
                path = path,
                color = color.copy(alpha = 0.14f),
                style = Stroke(
                    width = 9.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        Text(text = text, style = textStyle, color = Ink.TextPrimary)
    }
}