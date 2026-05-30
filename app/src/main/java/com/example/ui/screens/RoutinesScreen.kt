package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RoutineExercise
import com.example.data.WorkoutRoutine
import com.example.viewmodel.GymViewModel

@Composable
fun RoutinesScreen(
    viewModel: GymViewModel,
    onWorkoutStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val routinesList by viewModel.routines.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiGenerationLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiGenerationError.collectAsStateWithLifecycle()

    var showAiPlanner by remember { mutableStateOf(false) }
    var showManualCreator by remember { mutableStateOf(false) }
    var expandedRoutineId by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Action Panel Callouts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // AI Spark Button (Mystic primary Container)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showAiPlanner = true }
                            .testTag("ai_planner_button")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("✨ AI Plan Builder", color = Color(0xFF21005D), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Personalized routines customized via Gemini model AI.", color = Color(0xFF49454F), fontSize = 11.sp)
                        }
                    }

                    // Manual Creator Button (Crisp White Outline Container)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showManualCreator = true }
                            .testTag("manual_creator_button")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("➕ Manual Route", color = Color(0xFF6750A4), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Assemble a custom workout plan from scratch.", color = Color(0xFF49454F), fontSize = 11.sp)
                        }
                    }
                }
            }

            // Quick Start Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Training Routines",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Button(
                        onClick = {
                            viewModel.startQuickWorkout()
                            onWorkoutStarted()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp).testTag("quick_start_button")
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quick Start", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Routines Loop
            if (routinesList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No workout templates yet. Let's create one!", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            } else {
                items(routinesList) { routine ->
                    val isExpanded = expandedRoutineId == routine.id
                    RoutineItemCard(
                        routine = routine,
                        isExpanded = isExpanded,
                        onToggle = { expandedRoutineId = if (isExpanded) null else routine.id },
                        onStart = {
                            viewModel.startWorkoutSession(routine)
                            onWorkoutStarted()
                        },
                        onDelete = { viewModel.deleteRoutine(routine) },
                        viewModel = viewModel
                    )
                }
            }
        }

        // Global AI Loading Overlay
        if (aiLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60A0E10)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFFA58AFF), strokeWidth = 5.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Gemini is customizing your routine...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Assembling personalized target muscle parameters...", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }

        // AI Setup Dialog
        if (showAiPlanner) {
            AiRoutinePlannerDialog(
                onDismiss = { showAiPlanner = false },
                onGenerate = { goal, diff, equip, mins ->
                    showAiPlanner = false
                    viewModel.generateAiRoutine(goal, diff, equip, mins) {
                        // Success block
                    }
                }
            )
        }

        // Manual Creator Panel Overlay
        if (showManualCreator) {
            ManualRoutineCreatorSheet(
                onDismiss = { showManualCreator = false },
                onSave = { name, desc, goal, diff, mins, exercises ->
                    viewModel.createManualRoutine(name, desc, goal, diff, mins, exercises)
                    showManualCreator = false
                }
            )
        }
    }
}

@Composable
fun RoutineItemCard(
    routine: WorkoutRoutine,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
    viewModel: GymViewModel
) {
    val exerciseStream by viewModel.getExercisesForRoutineFlow(routine.id).collectAsStateWithLifecycle(initialValue = emptyList<RoutineExercise>())

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routine_card_${routine.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header clickable row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = routine.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1D1B20),
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (routine.isAiGenerated) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Badge(containerColor = Color(0xFFEADDFF), contentColor = Color(0xFF6750A4)) {
                                Text("AI PLAN", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = routine.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF49454F)
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFF49454F),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Meta Info Chips Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaChip(routine.targetGoal, Color(0xFF7D5260))
                MetaChip("${routine.durationMinutes}m", Color(0xFF6750A4))
                MetaChip(routine.difficulty, Color(0xFF625B71))

                Spacer(modifier = Modifier.weight(1f))

                if (routine.isCustom) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(24.dp).testTag("delete_routine_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFB3261E), modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Expanded exercise lists and active actions
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Divider(color = Color(0xFFCAC4D0), thickness = 1.dp, modifier = Modifier.padding(vertical = 14.dp))

                    Text("EXERCISES", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (exerciseStream.isEmpty()) {
                        Text("No custom exercises added to outline.", color = Color(0xFF49454F), fontSize = 12.sp)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exerciseStream.forEachIndexed { i, ex ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF7F2FA))
                                        .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White)
                                                .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = when {
                                                    ex.targetMuscle.contains("Leg", true) -> "🦵"
                                                    ex.targetMuscle.contains("Chest", true) -> "🏋️"
                                                    ex.targetMuscle.contains("Back", true) -> "🪵"
                                                    ex.targetMuscle.contains("Shoulder", true) -> "💪"
                                                    ex.targetMuscle.contains("Arm", true) -> "🦾"
                                                    ex.targetMuscle.contains("Core", true) -> "🏃"
                                                    else -> "⚡"
                                                },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(ex.name, color = Color(0xFF1D1B20), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                            Text(ex.targetMuscle.uppercase(), color = Color(0xFF49454F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(
                                        text = "${ex.defaultSets}sets × ${ex.defaultReps}reps",
                                        color = Color(0xFF6750A4),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_routine_${routine.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Workout Session", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MetaChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(Color(0xFFFEF7FF), RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text.uppercase(), color = color, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
    }
}

// Dialog for setting up Gemini parameters
@Composable
fun AiRoutinePlannerDialog(
    onDismiss: () -> Unit,
    onGenerate: (goal: String, difficulty: String, equipment: String, duration: Int) -> Unit
) {
    val goals = listOf("Build Muscle", "Lose Weight", "Strength", "Endurance")
    val difficulties = listOf("Beginner", "Intermediate", "Advanced")
    val equipments = listOf("Full Gym", "Dumbbells Only", "Bodyweight")

    var selectedGoal by remember { mutableStateOf(goals[0]) }
    var selectedDiff by remember { mutableStateOf(difficulties[0]) }
    var selectedEquip by remember { mutableStateOf(equipments[0]) }
    var durationMins by remember { mutableStateOf(60f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("✨ AI Customized Planner", color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold) },
        containerColor = Color.White,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Describe your fitness specifications and let Gemini build your customized workout routine.", color = Color(0xFF49454F), fontSize = 12.sp)

                // Goal Select
                Text("PRIMARY GOAL", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
                SegmentedSelector(options = goals, selected = selectedGoal, onSelected = { selectedGoal = it })

                // Diff Select
                Text("DIFFICULTY LEVEL", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
                SegmentedSelector(options = difficulties, selected = selectedDiff, onSelected = { selectedDiff = it })

                // Equipment Select
                Text("AVAILABLE EQUIPMENT", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
                SegmentedSelector(options = equipments, selected = selectedEquip, onSelected = { selectedEquip = it })

                // Target Duration Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TARGET DURATION", style = MaterialTheme.typography.labelSmall, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
                    Text("${durationMins.toInt()} Mins", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = durationMins,
                    onValueChange = { durationMins = it },
                    valueRange = 15f..120f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(0xFF6750A4),
                        thumbColor = Color(0xFF6750A4),
                        inactiveTrackColor = Color(0xFFEADDFF)
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(selectedGoal, selectedDiff, selectedEquip, durationMins.toInt()) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White)
            ) {
                Text("Generate Routine", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF49454F))
            }
        }
    )
}

@Composable
fun SegmentedSelector(
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.chunked(2).forEach { rowList ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowList.forEach { option ->
                    val isSelected = option == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFFEADDFF) else Color(0xFFF3EDF7))
                            .border(1.dp, if (isSelected) Color(0xFF6750A4) else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { onSelected(option) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            color = if (isSelected) Color(0xFF21005D) else Color(0xFF49454F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                if (rowList.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// Manual routine creation overlay screen layout
@Composable
fun ManualRoutineCreatorSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String, goal: String, diff: String, minutes: Int, exercises: List<RoutineExercise>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("Build Muscle") }
    var difficulty by remember { mutableStateOf("Beginner") }
    var durationMins by remember { mutableStateOf("60") }

    // Dynamic Exercises list being built in the form
    val exercises = remember { mutableStateListOf<RoutineExercise>() }

    var tempExName by remember { mutableStateOf("") }
    var tempExMuscle by remember { mutableStateOf("Chest") }
    var tempSets by remember { mutableStateOf("3") }
    var tempReps by remember { mutableStateOf("10") }
    var tempWeight by remember { mutableStateOf("40") }

    val muscles = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD0EADDFF)) // Soft translucent lilac overlay
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White) // Main sheet background
                .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(28.dp))
                .padding(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "✍️ Create Custom Routine", color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_manual_btn")) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF49454F))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fields lazy Column
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Routine Name (e.g. Iron Chest)") },
                        modifier = Modifier.fillMaxWidth().testTag("manual_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6750A4),
                            focusedLabelColor = Color(0xFF6750A4),
                            unfocusedLabelColor = Color(0xFF49454F),
                            focusedTextColor = Color(0xFF1D1B20),
                            unfocusedTextColor = Color(0xFF1D1B20)
                        )
                    )
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Short Description") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6750A4),
                            focusedTextColor = Color(0xFF1D1B20),
                            unfocusedTextColor = Color(0xFF1D1B20)
                        )
                    )
                }

                // Goals and Diffs selectors
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = durationMins,
                            onValueChange = { durationMins = it },
                            label = { Text("Duration (Mins)") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF6750A4),
                                focusedTextColor = Color(0xFF1D1B20),
                                unfocusedTextColor = Color(0xFF1D1B20)
                            )
                        )
                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it },
                            label = { Text("Goal (e.g. Strength)") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF6750A4),
                                focusedTextColor = Color(0xFF1D1B20),
                                unfocusedTextColor = Color(0xFF1D1B20)
                            )
                        )
                    }
                }

                item {
                    Divider(color = Color(0xFFCAC4D0), modifier = Modifier.padding(vertical = 4.dp))
                    Text("ADD EXERCISES", color = Color(0xFF1D1B20), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Built Exercises loop
                if (exercises.isEmpty()) {
                    item {
                        Text("No workout exercises added. Fill below to build your list.", color = Color(0xFF49454F), fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                    }
                } else {
                    items(exercises) { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF7F2FA), RoundedCornerShape(12.dp))
                                .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(ex.name, color = Color(0xFF1D1B20), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("${ex.targetMuscle} • ${ex.defaultSets} Sets × ${ex.defaultReps} reps", color = Color(0xFF49454F), fontSize = 11.sp)
                            }
                            IconButton(onClick = { exercises.remove(ex) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.RemoveCircle, contentDescription = "Remove", tint = Color(0xFFB3261E), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Add exercise block form
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fast Add Exercise", color = Color(0xFF49454F), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                            OutlinedTextField(
                                value = tempExName,
                                onValueChange = { tempExName = it },
                                label = { Text("Exercise Name (e.g. Squat)") },
                                modifier = Modifier.fillMaxWidth().testTag("temp_ex_name"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF6750A4),
                                    focusedTextColor = Color(0xFF1D1B20),
                                    unfocusedTextColor = Color(0xFF1D1B20)
                                )
                            )

                            // Muscle Selector Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                muscles.take(3).forEach { m ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (tempExMuscle == m) Color(0xFF6750A4) else Color.White)
                                            .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(8.dp))
                                            .clickable { tempExMuscle = m }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(m, color = if (tempExMuscle == m) Color.White else Color(0xFF49454F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                muscles.takeLast(3).forEach { m ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (tempExMuscle == m) Color(0xFF6750A4) else Color.White)
                                            .border(BorderStroke(1.dp, Color(0xFFEADDFF)), RoundedCornerShape(8.dp))
                                            .clickable { tempExMuscle = m }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(m, color = if (tempExMuscle == m) Color.White else Color(0xFF49454F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Weight, Sets, Reps input row
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = tempSets,
                                    onValueChange = { tempSets = it },
                                    label = { Text("Sets") },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF1D1B20), unfocusedTextColor = Color(0xFF1D1B20))
                                )
                                OutlinedTextField(
                                    value = tempReps,
                                    onValueChange = { tempReps = it },
                                    label = { Text("Reps") },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF1D1B20), unfocusedTextColor = Color(0xFF1D1B20))
                                )
                                OutlinedTextField(
                                    value = tempWeight,
                                    onValueChange = { tempWeight = it },
                                    label = { Text("Weight Kg") },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color(0xFF1D1B20), unfocusedTextColor = Color(0xFF1D1B20))
                                )
                            }

                            Button(
                                onClick = {
                                    if (tempExName.isNotBlank()) {
                                        exercises.add(
                                            RoutineExercise(
                                                routineId = 0,
                                                name = tempExName.trim(),
                                                targetMuscle = tempExMuscle,
                                                defaultSets = tempSets.toIntOrNull() ?: 3,
                                                defaultReps = tempReps.toIntOrNull() ?: 10,
                                                defaultWeightKg = tempWeight.toDoubleOrNull() ?: 40.0,
                                                restSeconds = 90,
                                                orderIndex = exercises.size
                                            )
                                        )
                                        tempExName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEADDFF), contentColor = Color(0xFF21005D)),
                                modifier = Modifier.fillMaxWidth().testTag("add_item_to_list")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF21005D))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Append Exercise To List", color = Color(0xFF21005D), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save actions
            Button(
                onClick = {
                    if (name.isNotBlank() && exercises.isNotEmpty()) {
                        onSave(
                            name.trim(),
                            description.trim().takeIf { it.isNotEmpty() } ?: "Custom manual workout routine.",
                            goal,
                            difficulty,
                            durationMins.toIntOrNull() ?: 60,
                            exercises.toList()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_manual_routine"),
                enabled = name.isNotBlank() && exercises.isNotEmpty()
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Workout Routine template", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
