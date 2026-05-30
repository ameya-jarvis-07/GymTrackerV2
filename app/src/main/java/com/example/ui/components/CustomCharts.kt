package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.ExerciseProgressPoint
import com.example.viewmodel.WorkoutDayStat

@Composable
fun WorkoutHabitChart(
    stats: List<WorkoutDayStat>,
    modifier: Modifier = Modifier,
    barColor: Color = Color(0xFF6750A4), // M3 Primary Purple
    emptyBarColor: Color = Color(0xFFEADDFF) // M3 Primary Container Light Purple
) {
    if (stats.isEmpty()) {
        Box(
            modifier = modifier
                .background(Color(0xFFF3EDF7), RoundedCornerShape(20.dp))
                .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("No recent log data. Start training!", color = Color(0xFF49454F), fontSize = 14.sp)
        }
        return
    }

    Column(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            text = "Weekly Training Schedule",
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFF1D1B20),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            stats.forEach { stat ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight(0.75f)
                            .weight(1f)
                            .background(
                                color = if (stat.count > 0) barColor else emptyBarColor,
                                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stat.dayLabel,
                        color = Color(0xFF49454F),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (stat.count > 0) {
                        Text(
                            text = "🔥",
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WeightProgressionLineChart(
    points: List<ExerciseProgressPoint>,
    metricType: String, // "volume" or "weight"
    modifier: Modifier = Modifier,
    lineColor: Color = Color(0xFF6750A4), // M3 Primary Purple
    glowColor: Color = Color(0x226750A4)
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .background(Color.White, RoundedCornerShape(20.dp))
                .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(20.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log at least 2 sessions to visualize trend lines",
                color = Color(0xFF49454F),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    val maxVal = points.maxOfOrNull {
        if (metricType == "volume") it.totalVolumeKg else it.maxWeightKg
    }?.coerceAtLeast(1.0) ?: 100.0

    val minVal = points.minOfOrNull {
        if (metricType == "volume") it.totalVolumeKg else it.maxWeightKg
    } ?: 0.0

    val range = (maxVal - minVal).coerceAtLeast(1.0)

    // Adjust minVal downwards slightly to leave padding at bottom of chart
    val adjustedMin = (minVal - (range * 0.15)).coerceAtLeast(0.0)
    val adjustedRange = maxVal - adjustedMin

    Column(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (metricType == "volume") "Total Volume Progress" else "Peak Weight Progress",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF1D1B20),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (metricType == "volume") "Sets × Reps × Weight" else "Max Rep Weight",
                style = MaterialTheme.typography.labelSmall,
                color = lineColor,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height

                val paddingX = 40f
                val paddingY = 40f

                val chartWidth = width - (paddingX * 2)
                val chartHeight = height - (paddingY * 2)

                // Draw Horizontal grid lines
                val numGridLines = 4
                for (i in 0 until numGridLines) {
                    val ratio = i.toFloat() / (numGridLines - 1)
                    val y = paddingY + (chartHeight * (1f - ratio))
                    drawLine(
                        color = Color(0xFFEADDFF),
                        start = Offset(paddingX, y),
                        end = Offset(width - paddingX, y),
                        strokeWidth = 1f
                    )
                }

                // Plot line points
                val stepX = chartWidth / (points.size - 1)
                val path = Path()
                val filledPath = Path()

                val pixelPoints = points.mapIndexed { idx, pt ->
                    val value = if (metricType == "volume") pt.totalVolumeKg else pt.maxWeightKg
                    val relativeVal = (value - adjustedMin) / adjustedRange
                    val x = paddingX + (idx * stepX)
                    val y = paddingY + (chartHeight * (1f - relativeVal.toFloat()))
                    Offset(x, y)
                }

                // Draw curve lines
                pixelPoints.forEachIndexed { idx, opt ->
                    if (idx == 0) {
                        path.moveTo(opt.x, opt.y)
                        filledPath.moveTo(opt.x, opt.y)
                    } else {
                        val prevOpt = pixelPoints[idx - 1]
                        val controlX = (prevOpt.x + opt.x) / 2
                        path.cubicTo(
                            controlX, prevOpt.y,
                            controlX, opt.y,
                            opt.x, opt.y
                        )
                        filledPath.cubicTo(
                            controlX, prevOpt.y,
                            controlX, opt.y,
                            opt.x, opt.y
                        )
                    }
                }

                // Draw filled gradient area under curve
                filledPath.lineTo(pixelPoints.last().x, height - paddingY)
                filledPath.lineTo(pixelPoints.first().x, height - paddingY)
                filledPath.close()

                drawPath(
                    path = filledPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        startY = pixelPoints.minOf { it.y },
                        endY = height - paddingY
                    )
                )

                // Draw main curve stroke
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )

                // Draw glowing dots at key junctions
                pixelPoints.forEach { opt ->
                    drawCircle(
                        color = Color.White,
                        radius = 8f,
                        center = opt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 4f,
                        center = opt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Date X Axis Labels
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.dateLabel,
                    color = Color(0xFF49454F),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
