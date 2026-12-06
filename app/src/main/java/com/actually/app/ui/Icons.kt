package com.actually.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Petites icônes dessinées à la main : pas besoin de la grosse bibliothèque d'icônes.

@Composable
fun SunIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val c = center
        val w = s * 0.08f
        drawCircle(color, radius = s * 0.18f, center = c, style = Stroke(width = w))
        for (i in 0 until 8) {
            val a = i * PI / 4
            val dx = cos(a).toFloat()
            val dy = sin(a).toFloat()
            drawLine(
                color,
                Offset(c.x + dx * s * 0.32f, c.y + dy * s * 0.32f),
                Offset(c.x + dx * s * 0.44f, c.y + dy * s * 0.44f),
                strokeWidth = w,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MoonIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val outer = Path().apply { addOval(Rect(center, s * 0.36f)) }
        val inner = Path().apply {
            addOval(Rect(Offset(center.x + s * 0.17f, center.y - s * 0.13f), s * 0.31f))
        }
        drawPath(Path.combine(PathOperation.Difference, outer, inner), color)
    }
}

@Composable
fun HomeIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val p = Path().apply {
            moveTo(s * 0.14f, s * 0.48f)
            lineTo(s * 0.5f, s * 0.16f)
            lineTo(s * 0.86f, s * 0.48f)
            moveTo(s * 0.26f, s * 0.42f)
            lineTo(s * 0.26f, s * 0.82f)
            lineTo(s * 0.74f, s * 0.82f)
            lineTo(s * 0.74f, s * 0.42f)
        }
        drawPath(p, color, style = Stroke(width = s * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PersonIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.minDimension
        val st = Stroke(width = s * 0.08f, cap = StrokeCap.Round)
        drawCircle(color, radius = s * 0.16f, center = Offset(s * 0.5f, s * 0.32f), style = st)
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(s * 0.2f, s * 0.58f),
            size = Size(s * 0.6f, s * 0.5f),
            style = st,
        )
    }
}

@Composable
fun BookmarkIcon(color: Color, filled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val s = size.minDimension
        val p = Path().apply {
            moveTo(s * 0.26f, s * 0.14f)
            lineTo(s * 0.74f, s * 0.14f)
            lineTo(s * 0.74f, s * 0.86f)
            lineTo(s * 0.5f, s * 0.66f)
            lineTo(s * 0.26f, s * 0.86f)
            close()
        }
        drawPath(
            p, color,
            style = if (filled) Fill else Stroke(width = s * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun ShareIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val s = size.minDimension
        val a = Offset(s * 0.24f, s * 0.5f)
        val b = Offset(s * 0.74f, s * 0.24f)
        val c = Offset(s * 0.74f, s * 0.76f)
        val w = s * 0.07f
        drawLine(color, a, b, strokeWidth = w, cap = StrokeCap.Round)
        drawLine(color, a, c, strokeWidth = w, cap = StrokeCap.Round)
        drawCircle(color, s * 0.11f, a)
        drawCircle(color, s * 0.11f, b)
        drawCircle(color, s * 0.11f, c)
    }
}
