package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChartTimeframe
import com.example.model.DomainComparison
import com.example.model.WeeklyProgressPoint
import com.example.ui.theme.SkillBridgeTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LearningProgressChartCard(
    allPoints: List<WeeklyProgressPoint>,
    timeframe: ChartTimeframe,
    selectedIndex: Int,
    onTimeframeSelected: (ChartTimeframe) -> Unit,
    onPointSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val visiblePoints = when (timeframe) {
        ChartTimeframe.FOUR_WEEKS -> allPoints.takeLast(4)
        ChartTimeframe.EIGHT_WEEKS -> allPoints
        ChartTimeframe.SEMESTER -> allPoints
    }
    val safeIndex = selectedIndex.coerceIn(0, (visiblePoints.size - 1).coerceAtLeast(0))
    val activePoint = visiblePoints.getOrNull(safeIndex)

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    SkillBridgeCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Learning Progress",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any week to inspect mastery & quiz velocity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ChartTimeframe.entries.forEach { option ->
                        val isSelected = option == timeframe
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent
                                )
                                .clickable { onTimeframeSelected(option) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("chart_timeframe_${option.label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) primaryColor else labelTextColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = primaryColor, label = "Overall Mastery")
                LegendDot(color = secondaryColor, label = "Quiz Accuracy")
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (visiblePoints.size >= 2) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .pointerInput(visiblePoints.size) {
                            detectTapGestures { tapOffset ->
                                val leftPad = 38.dp.toPx()
                                val rightPad = 14.dp.toPx()
                                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val step = chartWidth / (visiblePoints.size - 1)
                                val nearest = visiblePoints.indices.minByOrNull { idx ->
                                    abs(tapOffset.x - (leftPad + idx * step))
                                } ?: 0
                                onPointSelected(nearest)
                            }
                        }
                ) {
                    val leftPad = 38.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 28.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val minVal = 45f
                    val maxVal = 100f
                    val range = maxVal - minVal

                    fun xAt(index: Int): Float = leftPad + (chartW / (visiblePoints.size - 1)) * index
                    fun yAt(value: Float): Float {
                        val norm = ((value - minVal) / range).coerceIn(0f, 1f)
                        return topPad + chartH * (1f - norm)
                    }

                    // Grid lines + Y-axis labels
                    val gridValues = listOf(50f, 65f, 80f, 95f)
                    val axisPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.argb(
                            (labelTextColor.alpha * 255).toInt(),
                            (labelTextColor.red * 255).toInt(),
                            (labelTextColor.green * 255).toInt(),
                            (labelTextColor.blue * 255).toInt()
                        )
                        textSize = 11.sp.toPx()
                        textAlign = android.graphics.Paint.Align.RIGHT
                    }
                    gridValues.forEach { v ->
                        val y = yAt(v)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            "${v.toInt()}%",
                            leftPad - 8.dp.toPx(),
                            y + 4.dp.toPx(),
                            axisPaint
                        )
                    }

                    // Smooth curve helper
                    fun buildSmoothPath(points: List<Offset>): Path {
                        val p = Path()
                        if (points.isEmpty()) return p
                        p.moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.size - 1) {
                            val curr = points[i]
                            val next = points[i + 1]
                            val midX = (curr.x + next.x) / 2f
                            p.cubicTo(midX, curr.y, midX, next.y, next.x, next.y)
                        }
                        return p
                    }

                    val masteryCoords = visiblePoints.mapIndexed { i, pt -> Offset(xAt(i), yAt(pt.masteryPercent)) }
                    val quizCoords = visiblePoints.mapIndexed { i, pt -> Offset(xAt(i), yAt(pt.quizAveragePercent)) }

                    val masteryLinePath = buildSmoothPath(masteryCoords)
                    val masteryAreaPath = Path().apply {
                        addPath(masteryLinePath)
                        lineTo(masteryCoords.last().x, topPad + chartH)
                        lineTo(masteryCoords.first().x, topPad + chartH)
                        close()
                    }

                    // Area gradient
                    drawPath(
                        path = masteryAreaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.28f),
                                secondaryColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )

                    // Vertical highlight for active point
                    val activeX = xAt(safeIndex)
                    drawLine(
                        color = primaryColor.copy(alpha = 0.28f),
                        start = Offset(activeX, topPad),
                        end = Offset(activeX, topPad + chartH),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    // Quiz dashed line (purple)
                    val quizLinePath = buildSmoothPath(quizCoords)
                    drawPath(
                        path = quizLinePath,
                        color = secondaryColor,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    )

                    // Mastery solid line (cobalt blue)
                    drawPath(
                        path = masteryLinePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Nodes
                    masteryCoords.forEachIndexed { idx, offset ->
                        val isSelected = idx == safeIndex
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 7.5.dp.toPx() else 4.5.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = if (isSelected) 5.5.dp.toPx() else 3.dp.toPx(),
                            center = offset
                        )
                    }
                    quizCoords.forEachIndexed { idx, offset ->
                        val isSelected = idx == safeIndex
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 6.dp.toPx() else 3.5.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = secondaryColor,
                            radius = if (isSelected) 4.2.dp.toPx() else 2.2.dp.toPx(),
                            center = offset
                        )
                    }

                    // X-axis week labels
                    val xPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 11.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    visiblePoints.forEachIndexed { i, pt ->
                        val isSelected = i == safeIndex
                        val c = if (isSelected) primaryColor else labelTextColor
                        xPaint.color = android.graphics.Color.argb(
                            (c.alpha * 255).toInt(),
                            (c.red * 255).toInt(),
                            (c.green * 255).toInt(),
                            (c.blue * 255).toInt()
                        )
                        xPaint.isFakeBoldText = isSelected
                        drawContext.canvas.nativeCanvas.drawText(
                            pt.label,
                            xAt(i),
                            size.height - 6.dp.toPx(),
                            xPaint
                        )
                    }
                }
            }

            if (activePoint != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activePoint.label} • ${activePoint.milestoneNote}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${activePoint.hoursStudied} hrs studied",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricMiniTag("Mastery", "${activePoint.masteryPercent.roundToInt()}%", primaryColor)
                            MetricMiniTag("Quiz Avg", "${activePoint.quizAveragePercent.roundToInt()}%", secondaryColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricMiniTag(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DomainMasteryRadarChart(
    domains: List<DomainComparison>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    SkillBridgeCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Domain Mastery vs. Target",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Visual gap footprint across core CS domains",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = primaryColor, label = "Current Mastery")
                LegendDot(color = secondaryColor, label = "Target Goal")
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (domains.size >= 3) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.25f)
                        .heightIn(max = 270.dp)
                        .align(Alignment.CenterHorizontally)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (minOf(size.width, size.height) * 0.34f)
                    val count = domains.size
                    val angleStep = (2.0 * PI) / count

                    fun pointOnCircle(index: Int, ratio: Float): Offset {
                        val angle = -PI / 2.0 + index * angleStep
                        return Offset(
                            x = center.x + (radius * ratio * cos(angle)).toFloat(),
                            y = center.y + (radius * ratio * sin(angle)).toFloat()
                        )
                    }

                    // Concentric polygon grid rings
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { ring ->
                        val path = Path().apply {
                            domains.indices.forEach { i ->
                                val pt = pointOnCircle(i, ring)
                                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(
                            path = path,
                            color = gridColor,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Spokes + Labels
                    val labelPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 11.5.sp.toPx()
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        color = android.graphics.Color.argb(
                            (textColor.alpha * 255).toInt(),
                            (textColor.red * 255).toInt(),
                            (textColor.green * 255).toInt(),
                            (textColor.blue * 255).toInt()
                        )
                    }
                    domains.forEachIndexed { i, d ->
                        val edge = pointOnCircle(i, 1.0f)
                        drawLine(
                            color = gridColor,
                            start = center,
                            end = edge,
                            strokeWidth = 1.dp.toPx()
                        )
                        val labelPos = pointOnCircle(i, 1.24f)
                        drawContext.canvas.nativeCanvas.drawText(
                            "${d.domainShort} ${d.currentPercent.roundToInt()}%",
                            labelPos.x,
                            labelPos.y + 4.dp.toPx(),
                            labelPaint
                        )
                    }

                    // Target polygon (purple dashed)
                    val targetPath = Path().apply {
                        domains.forEachIndexed { i, d ->
                            val pt = pointOnCircle(i, (d.targetPercent / 100f).coerceIn(0.1f, 1f))
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(path = targetPath, color = secondaryColor.copy(alpha = 0.12f))
                    drawPath(
                        path = targetPath,
                        color = secondaryColor,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )

                    // Current mastery polygon (cobalt blue solid)
                    val currentPath = Path().apply {
                        domains.forEachIndexed { i, d ->
                            val pt = pointOnCircle(i, (d.currentPercent / 100f).coerceIn(0.1f, 1f))
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        close()
                    }
                    drawPath(path = currentPath, color = primaryColor.copy(alpha = 0.24f))
                    drawPath(
                        path = currentPath,
                        color = primaryColor,
                        style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // Current dots
                    domains.forEachIndexed { i, d ->
                        val pt = pointOnCircle(i, (d.currentPercent / 100f).coerceIn(0.1f, 1f))
                        drawCircle(color = surfaceColor, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = primaryColor, radius = 3.5.dp.toPx(), center = pt)
                    }
                }
            }
        }
    }
}
