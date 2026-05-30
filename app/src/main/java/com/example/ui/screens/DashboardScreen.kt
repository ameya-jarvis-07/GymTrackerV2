package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.WeightProgressionLineChart
import com.example.ui.components.WorkoutHabitChart
import com.example.viewmodel.GymViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: GymViewModel,
    modifier: Modifier = Modifier
) {
    val statsList by viewModel.pastWeeksWorkouts.collectAsStateWithLifecycle(initialValue = emptyList())
    val progressionPoints by viewModel.exerciseProgression.collectAsStateWithLifecycle(initialValue = emptyList())
    val distinctExList by viewModel.distinctExercises.collectAsStateWithLifecycle(initialValue = emptyList())
    val selectedEx by viewModel.selectedChartExercise.collectAsStateWithLifecycle(initialValue = "")
    val sessionsList by viewModel.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val allLogsList by viewModel.allLogs.collectAsStateWithLifecycle(initialValue = emptyList())

    var workoutMetricTab by remember { mutableStateOf("volume") } // "volume" or "weight"
    var dropdownExpanded by remember { mutableStateOf(false) }

    // Aggregate Telemetries
    val totalWorkouts = sessionsList.size
    val totalVolumeLifted = allLogsList.sumOf { it.reps.toDouble() * it.weightKg }.toInt()
    val avgSessionRating = if (sessionsList.isNotEmpty()) {
        sessionsList.map { it.rating }.average()
    } else {
        0.0
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp, top = 16.dp)
    ) {
        // High Density Header Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TODAY'S METRICS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "Morning, Athlete",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(Color(0xFFEADDFF))
                        .border(2.dp, Color(0xFF6750A4), RoundedCornerShape(23.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        fontSize = 18.sp,
                        color = Color(0xFF21005D),
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Weekly Goal Progress Card (Primary Container Scheme)
        item {
            val sessionsThisWeek = sessionsList.filter { 
                // Simple filter to check recent sessions
                val weekTimeMillis = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
                it.timestamp > weekTimeMillis
            }.size
            val targetGoal = 5
            val completionPercent = ((sessionsThisWeek.toFloat() / targetGoal.toFloat()) * 100).toInt().coerceAtMost(100)

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WEEKLY GOAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF21005D),
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$completionPercent%",
                            style = MaterialTheme.typography.displayMedium,
                            color = Color(0xFF21005D),
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$sessionsThisWeek of $targetGoal weekly workouts complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF49454F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(70.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { completionPercent.toFloat() / 100f },
                            color = Color(0xFF6750A4),
                            strokeWidth = 8.dp,
                            trackColor = Color(0xFFD0BCFF),
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = "🔥",
                            fontSize = 24.sp
                        )
                    }
                }
            }
        }

        // Telemetrics KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "Workouts",
                    value = "$totalWorkouts sessions",
                    icon = Icons.Default.FitnessCenter,
                    accentColor = Color(0xFF6750A4),
                    modifier = Modifier.weight(1.0f).testTag("kpi_workouts")
                )
                KpiCard(
                    title = "Lifted",
                    value = if (totalVolumeLifted > 1000) "${String.format("%.1f", totalVolumeLifted / 1000.0)}k kg" else "$totalVolumeLifted kg",
                    icon = Icons.Default.Whatshot,
                    accentColor = Color(0xFF7D5260),
                    modifier = Modifier.weight(1.1f).testTag("kpi_volume")
                )
                KpiCard(
                    title = "Quality",
                    value = if (avgSessionRating > 0) String.format("%.1f★", avgSessionRating) else "N/A",
                    icon = Icons.Default.Star,
                    accentColor = Color(0xFF6750A4),
                    modifier = Modifier.weight(0.9f).testTag("kpi_rating")
                )
            }
        }

        // Habit Chart
        item {
            WorkoutHabitChart(
                stats = statsList,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .testTag("chart_habit")
            )
        }

        // Exercise Progression Dashboard Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Individual Exercise Metrics",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Selector Dropdown Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF3EDF7))
                            .clickable { dropdownExpanded = true }
                            .padding(14.dp)
                            .testTag("exercise_dropdown_selector")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.QueryStats, contentDescription = null, tint = Color(0xFF6750A4))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = selectedEx.takeIf { it.isNotBlank() } ?: "Select Exercise",
                                    color = Color(0xFF1D1B20),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF49454F))
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier
                                .background(Color.White)
                                .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(12.dp))
                                .width(280.dp)
                        ) {
                            if (distinctExList.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No logged exercises yet", color = Color(0xFF49454F)) },
                                    onClick = { dropdownExpanded = false }
                                )
                            } else {
                                distinctExList.forEach { ex ->
                                    DropdownMenuItem(
                                        text = { Text(ex, color = Color(0xFF1D1B20), fontWeight = FontWeight.SemiBold) },
                                        onClick = {
                                            viewModel.selectChartExercise(ex)
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Metric Sub-tabs
                    if (progressionPoints.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF3EDF7))
                                .padding(4.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (workoutMetricTab == "volume") Color(0xFFEADDFF) else Color.Transparent)
                                    .clickable { workoutMetricTab = "volume" }
                                    .padding(vertical = 6.dp, horizontal = 16.dp)
                                    .testTag("tab_volume")
                            ) {
                                Text(
                                    text = "Total Volume",
                                    color = if (workoutMetricTab == "volume") Color(0xFF21005D) else Color(0xFF49454F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (workoutMetricTab == "weight") Color(0xFFEADDFF) else Color.Transparent)
                                    .clickable { workoutMetricTab = "weight" }
                                    .padding(vertical = 6.dp, horizontal = 16.dp)
                                    .testTag("tab_weight")
                            ) {
                                Text(
                                    text = "Max Rep Weight",
                                    color = if (workoutMetricTab == "weight") Color(0xFF21005D) else Color(0xFF49454F),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Progress Chart Drawing
                    WeightProgressionLineChart(
                        points = progressionPoints,
                        metricType = workoutMetricTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .testTag("line_chart_progression")
                    )
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = Color(0xFF49454F),
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                color = Color(0xFF1D1B20),
                fontWeight = FontWeight.Black
            )
        }
    }
}
