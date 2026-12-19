package com.resourcemonitor.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.resourcemonitor.app.ui.theme.StrokeDark

@Composable
fun Sparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    minValue: Float = 0f,
    fixedMax: Float? = null,
    showGrid: Boolean = true,
    strokeWidth: Float = 2.2f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        if (showGrid) drawGrid(w, h)
        if (values.size < 2) return@Canvas

        val dataMax = values.maxOrNull() ?: 0f
        val top = fixedMax ?: (maxOf(dataMax, minValue + 1f) * 1.08f).coerceAtLeast(1f)
        val bottom = minOf(minValue, values.minOrNull() ?: minValue)
        val range = (top - bottom).coerceAtLeast(0.001f)
        val pad = strokeWidth.dp.toPx()
        val usableH = (h - pad * 2f).coerceAtLeast(1f)
        fun yFor(v: Float): Float = pad + usableH - (((v - bottom) / range).coerceIn(0f, 1f) * usableH)
        fun xFor(index: Int): Float = w * index / (values.size - 1).toFloat()

        val line = Path()
        values.forEachIndexed { index, value ->
            val x = xFor(index)
            val y = yFor(value)
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val fill = Path()
        fill.addPath(line)
        fill.lineTo(w, h)
        fill.lineTo(0f, h)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = line,
            color = color,
            style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun DualSparkline(
    first: List<Float>,
    second: List<Float>,
    firstColor: Color,
    secondColor: Color,
    modifier: Modifier = Modifier,
    showGrid: Boolean = true,
    strokeWidth: Float = 2.2f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        if (showGrid) drawGrid(w, h)
        val all = first + second
        if (all.size < 2) return@Canvas

        val top = ((all.maxOrNull() ?: 0f) * 1.1f).coerceAtLeast(1f)
        val pad = strokeWidth.dp.toPx()
        val usableH = (h - pad * 2f).coerceAtLeast(1f)
        fun yFor(v: Float): Float = pad + usableH - ((v.coerceIn(0f, top) / top) * usableH)

        fun buildPath(values: List<Float>): Path {
            val path = Path()
            if (values.size < 2) return path
            values.forEachIndexed { index, value ->
                val x = w * index / (values.size - 1).toFloat()
                val y = yFor(value)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            return path
        }

        val firstPath = buildPath(first)
        if (first.size >= 2) {
            val fill = Path()
            fill.addPath(firstPath)
            fill.lineTo(w, h)
            fill.lineTo(0f, h)
            fill.close()
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(firstColor.copy(alpha = 0.20f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = firstPath,
                color = firstColor,
                style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        val secondPath = buildPath(second)
        if (second.size >= 2) {
            drawPath(
                path = secondPath,
                color = secondColor,
                style = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawGrid(width: Float, height: Float) {
    for (i in 0..2) {
        val y = height * i / 2f
        drawLine(
            color = StrokeDark.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1.dp.toPx()
        )
    }
}
