package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.GymViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    viewModel: GymViewModel,
    onWorkoutFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRoutine by viewModel.activeRoutine.collectAsStateWithLifecycle()
    val activeExercises by viewModel.activeWorkoutExercises.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.activeWorkoutSeconds.collectAsStateWithLifecycle()

    var showRatingDialog by remember { mutableStateOf(false) }
    var showAddExerciseSheet by remember { mutableStateOf(false) }

    // Countdown rest timer states
    var restSecondsLeft by remember { mutableStateOf(0) }
    var showRestTimerBanner by remember { mutableStateOf(false) }

    // Keep rest timer counting down in background coroutine if non-zero
    LaunchedEffect(restSecondsLeft) {
        if (restSecondsLeft > 0) {
            showRestTimerBanner = true
            delay(1000)
            restSecondsLeft -= 1
        } else {
            showRestTimerBanner = false
        }
    }

    if (activeRoutine == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text("No active session initialized.", color = Color(0xFF49454F))
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Running Tracker Header Bar (Elegant light surface)
            Surface(
                color = Color.White,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ACTIVE TRAINING FOCUS",
                                fontSize = 10.sp,
                                color = Color(0xFF6750A4),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = activeRoutine?.name ?: "Strength Training",
                                fontSize = 20.sp,
                                color = Color(0xFF1D1B20),
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Duration clock timer (Thematic lilac)
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFEADDFF), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = formatElapsedTime(elapsedSeconds),
                                color = Color(0xFF21005D),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Main finishing / cancel rows (High contrast)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showRatingDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).height(42.dp).testTag("finish_workout_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Complete Workout", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.cancelActiveWorkout() },
                            border = BorderStroke(1.dp, Color(0xFFB3261E)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f).height(42.dp).testTag("cancel_workout_btn")
                        ) {
                            Text("Discard Session", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Live rest banner indicator (High contrast premium)
            AnimatedVisibility(
                visible = showRestTimerBanner,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEADDFF))
                        .padding(vertical = 10.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = Color(0xFF6750A4), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "REST TIMER ACTIVE: ${restSecondsLeft}s left. Breathe deeply...",
                            color = Color(0xFF21005D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Active Exercises List Builder
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(activeExercises) { exIdx, ex ->
                    ActiveExerciseCard(
                        exIndex = exIdx,
                        exercise = ex,
                        onSetUpdated = { setIdx, reps, wt, completed ->
                            viewModel.activeSetUpdated(exIdx, setIdx, reps, wt, completed)
                            // If set is marked completed, trigger 60 sec rest countdown!
                            if (completed) {
                                restSecondsLeft = 60
                            }
                        },
                        onAddSet = { viewModel.addNewSetToActiveExercise(exIdx) },
                        onRemoveSet = { viewModel.removeLastSetFromActiveExercise(exIdx) }
                    )
                }

                // Add Exercise Trigger Card (High density outline format)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFF6750A4)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAddExerciseSheet = true }
                            .padding(vertical = 12.dp)
                            .testTag("add_custom_ex_active_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color(0xFF6750A4))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add Custom Exercise to Workout",
                                color = Color(0xFF6750A4),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Ratings commitment dialog
        if (showRatingDialog) {
            RatingSessionDialog(
                onDismiss = { showRatingDialog = false },
                onSave = { rating ->
                    viewModel.finishWorkoutSession(rating)
                    showRatingDialog = false
                    onWorkoutFinished()
                }
            )
        }

        // Custom exercise insertion modal bottom sheet
        if (showAddExerciseSheet) {
            InlineAddExerciseSheet(
                onDismiss = { showAddExerciseSheet = false },
                onAdd = { name, muscle ->
                    viewModel.addExerciseToActiveWorkout(name, muscle)
                    showAddExerciseSheet = false
                }
            )
        }
    }
}

@Composable
fun ActiveExerciseCard(
    exIndex: Int,
    exercise: com.example.viewmodel.ActiveExerciseState,
    onSetUpdated: (setIdx: Int, reps: Int, weight: Double, completed: Boolean) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = exercise.name,
                        fontSize = 16.sp,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = exercise.targetMuscle.uppercase(Locale.getDefault()),
                        fontSize = 9.sp,
                        color = Color(0xFF6750A4),
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }

                // Append / Drop set buttons (Thematic lavender)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sets: ${exercise.sets.size}",
                        fontSize = 11.sp,
                        color = Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    IconButton(onClick = onRemoveSet, modifier = Modifier.size(24.dp).testTag("drop_set_btn")) {
                        Icon(Icons.Default.Remove, contentDescription = "Drop Set", tint = Color(0xFFB3261E), modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onAddSet, modifier = Modifier.size(24.dp).testTag("add_set_btn")) {
                        Icon(Icons.Default.Add, contentDescription = "Add Set", tint = Color(0xFF6750A4), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Grid header label
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SET", modifier = Modifier.weight(0.6f), color = Color(0xFF49454F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("WEIGHT KG", modifier = Modifier.weight(1.2f), color = Color(0xFF49454F), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("REPS", modifier = Modifier.weight(1.2f), color = Color(0xFF49454F), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("MARK", modifier = Modifier.weight(0.8f), color = Color(0xFF49454F), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sets listing
            exercise.sets.forEachIndexed { setIdx, set ->
                var weightInput by remember(set.weightKg) { mutableStateOf(set.weightKg.toString()) }
                var repsInput by remember(set.reps) { mutableStateOf(set.reps.toString()) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (set.completed) Color(0xFFE8F5E9) else Color.Transparent)
                        .border(1.dp, if (set.completed) Color(0xFFC8E6C9) else Color.Transparent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Set # Label
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(if (set.completed) Color(0xFF4CAF50) else Color(0xFFF3EDF7), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            color = if (set.completed) Color.White else Color(0xFF49454F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.weight(0.1f))

                    // Weight input text field (Thematic input box shape)
                    Box(modifier = Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
                        BasicTextField(
                            value = weightInput,
                            onValueChange = {
                                weightInput = it
                                val dVal = it.toDoubleOrNull() ?: 0.0
                                onSetUpdated(setIdx, repsInput.toIntOrNull() ?: 0, dVal, set.completed)
                            },
                            textStyle = LocalTextStyle.current.copy(
                                color = Color(0xFF1D1B20),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(70.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3EDF7))
                                .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(8.dp))
                                .padding(vertical = 6.dp)
                        )
                    }

                    // Reps input text field
                    Box(modifier = Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
                        BasicTextField(
                            value = repsInput,
                            onValueChange = {
                                repsInput = it
                                val iVal = it.toIntOrNull() ?: 0
                                onSetUpdated(setIdx, iVal, weightInput.toDoubleOrNull() ?: 0.0, set.completed)
                            },
                            textStyle = LocalTextStyle.current.copy(
                                color = Color(0xFF1D1B20),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3EDF7))
                                .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(8.dp))
                                .padding(vertical = 6.dp)
                        )
                    }

                    // Completed Check symbol
                    Box(
                        modifier = Modifier
                            .weight(0.8f)
                            .clickable {
                                onSetUpdated(
                                    setIdx,
                                    repsInput.toIntOrNull() ?: 10,
                                    weightInput.toDoubleOrNull() ?: 20.0,
                                    !set.completed
                                )
                            }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .border(
                                    2.dp,
                                    if (set.completed) Color(0xFF4CAF50) else Color(0xFFCAC4D0),
                                    RoundedCornerShape(8.dp)
                                )
                                .background(
                                    if (set.completed) Color(0xFF4CAF50) else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (set.completed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Done",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Ratings Commitment Dialog layout
@Composable
fun RatingSessionDialog(
    onDismiss: () -> Unit,
    onSave: (rating: Int) -> Unit
) {
    var stars by remember { mutableStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎉 Training Session Completed!", color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        containerColor = Color.White,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Congratulations on polishing this routine! rate your overall effort and performance.",
                    color = Color(0xFF49454F),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp
                )

                // Five stars layout selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Rating $i",
                            tint = Color(0xFFE4A100),
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { stars = i }
                        )
                    }
                }
                Text(
                    text = when(stars) {
                        1 -> "Tough workout, room for progress! 💪"
                        2 -> "Good effort, key movements completed!"
                        3 -> "Solid session, felt strong! 🚀"
                        4 -> "Elite intensity, outstanding pump!"
                        else -> "Absolute Masterclass! Golden Era! 🏆"
                    },
                    color = Color(0xFF6750A4),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(stars) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White)
            ) {
                Text("Confirm & Save Log", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Return", color = Color(0xFF49454F))
            }
        }
    )
}

// Inline add custom exercise sheet
@Composable
fun InlineAddExerciseSheet(
    onDismiss: () -> Unit,
    onAdd: (name: String, muscle: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var targetMuscle by remember { mutableStateOf("Chest") }

    val muscles = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD0EADDFF))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Active Exercise", color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF49454F))
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name (e.g. Incline Flyes)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_ex_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF6750A4),
                        focusedTextColor = Color(0xFF1D1B20),
                        unfocusedTextColor = Color(0xFF1D1B20)
                    )
                )

                Text("TARGET MUSCLE GROUP", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    muscles.chunked(3).forEach { rowList ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowList.forEach { m ->
                                val isSelected = targetMuscle == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF6750A4) else Color.White)
                                        .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(8.dp))
                                        .clickable { targetMuscle = m }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(m, color = if (isSelected) Color.White else Color(0xFF49454F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAdd(name.trim(), targetMuscle)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_add_ex_btn"),
                    enabled = name.isNotBlank()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add to Logging List", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Stopwatch ticking format helper
private fun formatElapsedTime(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }
}
