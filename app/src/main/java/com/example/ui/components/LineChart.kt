package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HistoricalPoint
import com.example.domain.NumberFormatter
import com.example.ui.theme.NumericStyles
import kotlin.math.roundToInt

@Composable
fun InteractiveRateLineChart(
    points: List<HistoricalPoint>,
    comparisonPoints: List<HistoricalPoint> = emptyList(),
    primaryColor: Color,
    comparisonColor: Color,
    onPointSelected: (HistoricalPoint?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val minVal = remember(points) { points.minOf { it.rate } }
    val maxVal = remember(points) { points.maxOf { it.rate } }
    val span = (maxVal - minVal).takeIf { it > 0.0 } ?: (maxVal * 0.02).coerceAtLeast(0.0001)

    // Normalize comparison series to % change so two currencies with different scales compare fairly
    val normalizedPrimary = remember(points) {
        val base = points.first().rate.takeIf { it != 0.0 } ?: 1.0
        points.map { (it.rate - base) / base }
    }
    val normalizedCompare = remember(comparisonPoints) {
        if (comparisonPoints.isEmpty()) emptyList()
        else {
            val base = comparisonPoints.first().rate.takeIf { it != 0.0 } ?: 1.0
            comparisonPoints.map { (it.rate - base) / base }
        }
    }

    val compareMode = normalizedCompare.size >= 2
    val (chartMin, chartMax) = remember(points, normalizedPrimary, normalizedCompare, compareMode) {
        if (compareMode) {
            val allVals = normalizedPrimary + normalizedCompare
            val mn = allVals.minOrNull() ?: -0.01
            val mx = allVals.maxOrNull() ?: 0.01
            val s = (mx - mn).takeIf { it > 0.0 } ?: 0.01
            (mn - s * 0.12) to (mx + s * 0.12)
        } else {
            (minVal - span * 0.14) to (maxVal + span * 0.14)
        }
    }
    val chartSpan = (chartMax - chartMin).takeIf { it > 0.0 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                        selectedIndex = idx
                        onPointSelected(points[idx])
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            selectedIndex = null
                            onPointSelected(null)
                        },
                        onDragCancel = {
                            selectedIndex = null
                            onPointSelected(null)
                        },
                        onHorizontalDrag = { change, _ ->
                            val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                            onPointSelected(points[idx])
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            val padTop = 14.dp.toPx()
            val padBottom = 14.dp.toPx()
            val drawH = h - padTop - padBottom

            // Horizontal dashed gridlines
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            for (i in 0..3) {
                val y = padTop + (drawH * i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
            }

            fun buildCoords(values: List<Double>): List<Offset> {
                if (values.size == 1) {
                    return listOf(Offset(w / 2f, padTop + drawH / 2f))
                }
                return values.mapIndexed { idx, v ->
                    val x = (idx.toFloat() / (values.size - 1).toFloat()) * w
                    val yNorm = ((v - chartMin) / chartSpan).toFloat().coerceIn(0f, 1f)
                    val y = padTop + (1f - yNorm) * drawH
                    Offset(x, y)
                }
            }

            val primaryVals = if (compareMode) normalizedPrimary else points.map { it.rate }
            val primaryCoords = buildCoords(primaryVals)

            val linePath = Path().apply {
                primaryCoords.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y)
                    else {
                        val prev = primaryCoords[idx - 1]
                        val ctrlX = (prev.x + pt.x) / 2f
                        cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                    }
                }
            }

            if (!compareMode && primaryCoords.size >= 2) {
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(primaryCoords.last().x, h)
                    lineTo(primaryCoords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.28f), primaryColor.copy(alpha = 0.0f)),
                        startY = padTop,
                        endY = h,
                    ),
                )
            }

            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Comparison overlay line (% normalized)
            if (compareMode) {
                val compareCoords = buildCoords(normalizedCompare)
                val cmpPath = Path().apply {
                    compareCoords.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y)
                        else {
                            val prev = compareCoords[idx - 1]
                            val ctrlX = (prev.x + pt.x) / 2f
                            cubicTo(ctrlX, prev.y, ctrlX, pt.y, pt.x, pt.y)
                        }
                    }
                }
                drawPath(
                    path = cmpPath,
                    color = comparisonColor,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    ),
                )
            }

            // Active point scrub indicator or endpoint marker
            val markerIdx = selectedIndex ?: primaryCoords.lastIndex
            if (markerIdx in primaryCoords.indices) {
                val pt = primaryCoords[markerIdx]
                if (selectedIndex != null) {
                    drawLine(
                        color = primaryColor.copy(alpha = 0.45f),
                        start = Offset(pt.x, 0f),
                        end = Offset(pt.x, h),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }
                drawCircle(color = primaryColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pt)
                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = pt)
            }
        }

        Spacer(Modifier.height(6.dp))

        // Axis date labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = points.first().dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
            )
            if (points.size > 2) {
                Text(
                    text = points[points.size / 2].dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
            }
            Text(
                text = points.last().dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (!compareMode) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Low ${NumberFormatter.formatRate(minVal)}",
                    style = NumericStyles.badge,
                    color = labelColor,
                )
                Text(
                    text = "High ${NumberFormatter.formatRate(maxVal)}",
                    style = NumericStyles.badge,
                    color = labelColor,
                )
            }
        }
    }
}
