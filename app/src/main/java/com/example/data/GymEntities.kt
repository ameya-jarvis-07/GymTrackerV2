package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_routines")
data class WorkoutRoutine(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val targetGoal: String, // Build Muscle, Lose Weight, Strength, Endurance
    val difficulty: String,  // Beginner, Intermediate, Advanced
    val durationMinutes: Int,
    val isCustom: Boolean = false,
    val isAiGenerated: Boolean = false
)

@Entity(tableName = "routine_exercises")
data class RoutineExercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val routineId: Int,
    val name: String,
    val targetMuscle: String, // Chest, Back, Legs, Shoulders, Arms, Core
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultWeightKg: Double,
    val restSeconds: Int,
    val orderIndex: Int
)

@Entity(tableName = "workout_sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val routineId: Int?,
    val name: String,
    val timestamp: Long, // Epoch millis
    val durationMinutes: Int,
    val rating: Int // 1 to 5 stars
)

@Entity(tableName = "exercise_logs")
data class ExerciseLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sessionId: Int,
    val exerciseName: String,
    val targetMuscle: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val timestamp: Long // Same as session timestamp to query easily
)
