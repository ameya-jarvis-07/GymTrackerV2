package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.RoutineExercise
import com.example.data.WorkoutRoutine
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WorkoutGenerator {

    suspend fun generateCustomRoutine(
        targetGoal: String,
        difficulty: String,
        equipment: String,
        durationMinutes: Int
    ): Pair<WorkoutRoutine, List<RoutineExercise>> = withContext(Dispatchers.IO) {
        val apiKey = try { BuildConfig.GEMINI_API_KEY } catch (e: Exception) { "" }

        if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY" && apiKey.isNotBlank()) {
            try {
                val prompt = """
                    Generate a single customized fitness workout routine as a JSON object matching this schema exactly:
                    {
                      "name": "A concise catchy workout name",
                      "description": "An engaging, brief description explaining the target focus",
                      "targetGoal": "$targetGoal",
                      "difficulty": "$difficulty",
                      "durationMinutes": $durationMinutes,
                      "exercises": [
                        {
                          "name": "Exercise Name",
                          "targetMuscle": "Muscle Group (Must be exactly one of: Chest, Back, Legs, Shoulders, Arms, Core)",
                          "defaultSets": 3,
                          "defaultReps": 10,
                          "defaultWeightKg": 15.0,
                          "restSeconds": 90
                        }
                      ]
                    }
                    The routine must be perfectly customized for a user of difficulty level '$difficulty' with the goal '$targetGoal' using ONLY equipment '$equipment'.
                    Return ONLY the JSON string. Do not wrap in markdown tags like ```json or any other commentary.
                """.trimIndent()

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.7f
                    )
                )

                val response = GeminiApiClient.service.generateContent(apiKey, request)
                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!rawText.isNullOrEmpty()) {
                    val cleanJson = cleanRawResponse(rawText)
                    val moshi = GeminiApiClient.getMoshi()
                    val adapter = moshi.adapter(AiWorkoutRoutine::class.java)
                    val parsed = adapter.fromJson(cleanJson)
                    if (parsed != null) {
                        return@withContext mapToDatabaseEntities(parsed, isAiGenerated = true)
                    }
                }
            } catch (e: Exception) {
                Log.e("WorkoutGenerator", "Gemini API failed, using fallback rule engine", e)
            }
        }

        // --- Fallback Rule-Based Workout Generator ---
        val fallbackRoutine = generateOfflineFallback(targetGoal, difficulty, equipment, durationMinutes)
        return@withContext fallbackRoutine
    }

    private fun cleanRawResponse(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```json")) {
            text = text.removePrefix("```json")
        } else if (text.startsWith("```")) {
            text = text.removePrefix("```")
        }
        if (text.endsWith("```")) {
            text = text.removeSuffix("```")
        }
        return text.trim()
    }

    private fun mapToDatabaseEntities(
        ai: AiWorkoutRoutine,
        isAiGenerated: Boolean
    ): Pair<WorkoutRoutine, List<RoutineExercise>> {
        val routine = WorkoutRoutine(
            name = ai.name,
            description = ai.description,
            targetGoal = ai.targetGoal,
            difficulty = ai.difficulty,
            durationMinutes = ai.durationMinutes,
            isCustom = true,
            isAiGenerated = isAiGenerated
        )
        val exercises = ai.exercises.mapIndexed { idx, ex ->
            RoutineExercise(
                routineId = 0, // Assigned during insert
                name = ex.name,
                targetMuscle = when (ex.targetMuscle.trim()) {
                    "Chest", "Back", "Legs", "Shoulders", "Arms", "Core" -> ex.targetMuscle.trim()
                    else -> "Core" // Safe default
                },
                defaultSets = ex.defaultSets.coerceIn(1, 10),
                defaultReps = ex.defaultReps.coerceIn(1, 100),
                defaultWeightKg = ex.defaultWeightKg.coerceIn(0.0, 300.0),
                restSeconds = ex.restSeconds.coerceIn(10, 300),
                orderIndex = idx
            )
        }
        return Pair(routine, exercises)
    }

    private fun generateOfflineFallback(
        targetGoal: String,
        difficulty: String,
        equipment: String,
        durationMinutes: Int
    ): Pair<WorkoutRoutine, List<RoutineExercise>> {
        val name: String
        val description: String
        val exercises = mutableListOf<AiExercise>()

        when (equipment) {
            "Bodyweight" -> {
                name = "Calisthenics Core Flow"
                description = "High intensity bodyweight circuit to burn fat and build lean functional resilience."
                exercises.add(AiExercise("Pushups", "Chest", 3, 12, 0.0, 60))
                exercises.add(AiExercise("Inverted Rows", "Back", 3, 10, 0.0, 60))
                exercises.add(AiExercise("Bodyweight Squats", "Legs", 3, 15, 0.0, 60))
                exercises.add(AiExercise("Plank Hold", "Core", 3, 45, 0.0, 45)) // reps = 45 represents seconds
                exercises.add(AiExercise("Mountain Climbers", "Core", 3, 20, 0.0, 45))
            }
            "Dumbbells Only" -> {
                name = "DB Home Strength"
                description = "Compact dumbbell routine maximizing muscular isolation and raw concentric tension."
                exercises.add(AiExercise("Dumbbell Goblet Squat", "Legs", 3, 12, 12.0, 90))
                exercises.add(AiExercise("Dumbbell Floor Press", "Chest", 3, 10, 16.0, 90))
                exercises.add(AiExercise("One-Arm Dumbbell Row", "Back", 3, 10, 14.0, 75))
                exercises.add(AiExercise("Dumbbell Shoulder Press", "Shoulders", 3, 10, 10.0, 75))
                exercises.add(AiExercise("Dumbbell Hammer Curls", "Arms", 3, 12, 8.0, 60))
            }
            else -> { // Full Gym
                when (targetGoal) {
                    "Strength" -> {
                        name = "Powerlifting Core Hyper"
                        description = "Focuses on compound multi-joint movements for maximal central nervous system recruitment."
                        exercises.add(AiExercise("Barbell Bench Press", "Chest", 4, 6, 65.0, 120))
                        exercises.add(AiExercise("Barbell Back Squat", "Legs", 4, 6, 80.0, 120))
                        exercises.add(AiExercise("Seated Military Press", "Shoulders", 3, 8, 35.0, 90))
                        exercises.add(AiExercise("Weighted Pullups", "Back", 3, 6, 10.0, 90))
                    }
                    "Lose Weight" -> {
                        name = "Metabolic Circuit Shred"
                        description = "High density resistance training designed to elevate caloric expenditure and heart rate."
                        exercises.add(AiExercise("Dumbbell Thrusters", "Shoulders", 4, 12, 12.0, 60))
                        exercises.add(AiExercise("Lat Pulldown", "Back", 3, 12, 35.0, 60))
                        exercises.add(AiExercise("Dumbbell Walking Lunges", "Legs", 3, 10, 10.0, 60))
                        exercises.add(AiExercise("Hanging Knee Raises", "Core", 3, 15, 0.0, 45))
                    }
                    "Endurance" -> {
                        name = "Endurance Multi-Set Burn"
                        description = "Lactate threshold builder featuring high reps and limited rest intervals."
                        exercises.add(AiExercise("Leg Press", "Legs", 3, 20, 80.0, 45))
                        exercises.add(AiExercise("Pushups", "Chest", 3, 20, 0.0, 45))
                        exercises.add(AiExercise("Cable Row", "Back", 3, 15, 30.0, 45))
                        exercises.add(AiExercise("Plank-to-Pushup", "Core", 3, 12, 0.0, 45))
                    }
                    else -> { // Build Muscle (Hypertrophy)
                        name = "Golden Era Physique Hyper"
                        description = "Classic hypertrophy volume split to optimize muscular sarcoplasmic swelling."
                        exercises.add(AiExercise("Incline Dumbbell Press", "Chest", 4, 10, 22.0, 90))
                        exercises.add(AiExercise("Barbell Row", "Back", 4, 10, 50.0, 90))
                        exercises.add(AiExercise("Dumbbell Lateral Raises", "Shoulders", 3, 12, 8.0, 60))
                        exercises.add(AiExercise("Incline DB Curl", "Arms", 3, 10, 10.0, 60))
                        exercises.add(AiExercise("Lying Leg Curls", "Legs", 3, 12, 30.0, 60))
                    }
                }
            }
        }

        val ai = AiWorkoutRoutine(
            name = name,
            description = description,
            targetGoal = targetGoal,
            difficulty = difficulty,
            durationMinutes = durationMinutes,
            exercises = exercises
        )
        return mapToDatabaseEntities(ai, isAiGenerated = false)
    }
}
