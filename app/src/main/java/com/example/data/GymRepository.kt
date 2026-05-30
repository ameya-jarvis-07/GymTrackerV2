package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

class GymRepository(private val gymDao: GymDao) {
    val allRoutines: Flow<List<WorkoutRoutine>> = gymDao.getAllRoutines()
    val allSessions: Flow<List<WorkoutSession>> = gymDao.getAllSessions()
    val allExerciseLogs: Flow<List<ExerciseLog>> = gymDao.getAllExerciseLogs()
    val distinctLoggedExercises: Flow<List<String>> = gymDao.getDistinctLoggedExercises()

    suspend fun getRoutineById(id: Int): WorkoutRoutine? = gymDao.getRoutineById(id)

    suspend fun getExercisesForRoutine(routineId: Int): List<RoutineExercise> =
        gymDao.getExercisesForRoutine(routineId)

    fun getExercisesForRoutineFlow(routineId: Int): Flow<List<RoutineExercise>> =
        gymDao.getExercisesForRoutineFlow(routineId)

    fun getLogsForSession(sessionId: Int): Flow<List<ExerciseLog>> =
        gymDao.getLogsForSession(sessionId)

    fun getLogsForExercise(exerciseName: String): Flow<List<ExerciseLog>> =
        gymDao.getLogsForExercise(exerciseName)

    suspend fun saveRoutineWithExercises(routine: WorkoutRoutine, exercises: List<RoutineExercise>) {
        val routineId = gymDao.insertRoutine(routine).toInt()
        // Save exercises under this routine id
        val updatedExercises = exercises.mapIndexed { idx, exercise ->
            exercise.copy(routineId = routineId, orderIndex = idx)
        }
        // First clear existing if we are updating, or just insert
        gymDao.deleteExercisesForRoutine(routineId)
        for (ex in updatedExercises) {
            gymDao.insertRoutineExercise(ex)
        }
    }

    suspend fun deleteRoutine(routine: WorkoutRoutine) {
        gymDao.deleteRoutine(routine)
        gymDao.deleteExercisesForRoutine(routine.id)
    }

    suspend fun saveWorkoutSession(session: WorkoutSession, logs: List<ExerciseLog>) {
        val sessionId = gymDao.insertSession(session).toInt()
        for (log in logs) {
            gymDao.insertExerciseLog(log.copy(sessionId = sessionId, timestamp = session.timestamp))
        }
    }

    suspend fun deleteSession(sessionId: Int) {
        gymDao.deleteSession(sessionId)
    }

    // --- Database Population (If Empty) ---
    suspend fun prePopulateIfEmpty() {
        // Check if routines exist
        val existing = allRoutines.first()
        if (existing.isNotEmpty()) return

        // 1. Preload 3 Routines
        val routinePush = WorkoutRoutine(
            name = "Push Power Focus",
            description = "Triggers upper-body force focusing on Chest, Shoulders, and Triceps.",
            targetGoal = "Build Muscle",
            difficulty = "Intermediate",
            durationMinutes = 60,
            isCustom = false
        )
        val routinePull = WorkoutRoutine(
            name = "Pull Shred Peak",
            description = "Intense back pulling movements paired with explosive bicep conditioning.",
            targetGoal = "Strength",
            difficulty = "Intermediate",
            durationMinutes = 55,
            isCustom = false
        )
        val routineLegs = WorkoutRoutine(
            name = "Iron Legs Mastery",
            description = "Complete lower body workout emphasizing heavy squats and quad density.",
            targetGoal = "Strength",
            difficulty = "Advanced",
            durationMinutes = 65,
            isCustom = false
        )

        // Save routines and get assigned keys
        val pushId = gymDao.insertRoutine(routinePush).toInt()
        val pullId = gymDao.insertRoutine(routinePull).toInt()
        val legsId = gymDao.insertRoutine(routineLegs).toInt()

        // 2. Insert exercises for each
        val pushEx = listOf(
            RoutineExercise(routineId = pushId, name = "Bench Press", targetMuscle = "Chest", defaultSets = 3, defaultReps = 10, defaultWeightKg = 60.0, restSeconds = 90, orderIndex = 0),
            RoutineExercise(routineId = pushId, name = "Overhead Barbell Press", targetMuscle = "Shoulders", defaultSets = 3, defaultReps = 10, defaultWeightKg = 30.0, restSeconds = 90, orderIndex = 1),
            RoutineExercise(routineId = pushId, name = "Rope Tricep Pushdown", targetMuscle = "Arms", defaultSets = 3, defaultReps = 12, defaultWeightKg = 20.0, restSeconds = 60, orderIndex = 2)
        )
        pushEx.forEach { gymDao.insertRoutineExercise(it) }

        val pullEx = listOf(
            RoutineExercise(routineId = pullId, name = "Barbell Deadlift", targetMuscle = "Back", defaultSets = 3, defaultReps = 5, defaultWeightKg = 80.0, restSeconds = 120, orderIndex = 0),
            RoutineExercise(routineId = pullId, name = "Lat Pulldown", targetMuscle = "Back", defaultSets = 3, defaultReps = 10, defaultWeightKg = 45.0, restSeconds = 90, orderIndex = 1),
            RoutineExercise(routineId = pullId, name = "Barbell Bicep Curl", targetMuscle = "Arms", defaultSets = 3, defaultReps = 10, defaultWeightKg = 25.0, restSeconds = 60, orderIndex = 2)
        )
        pullEx.forEach { gymDao.insertRoutineExercise(it) }

        val legsEx = listOf(
            RoutineExercise(routineId = legsId, name = "Barbell Back Squat", targetMuscle = "Legs", defaultSets = 3, defaultReps = 10, defaultWeightKg = 70.0, restSeconds = 120, orderIndex = 0),
            RoutineExercise(routineId = legsId, name = "Seated Leg Press", targetMuscle = "Legs", defaultSets = 3, defaultReps = 12, defaultWeightKg = 120.0, restSeconds = 90, orderIndex = 1),
            RoutineExercise(routineId = legsId, name = "Calf Raises", targetMuscle = "Legs", defaultSets = 3, defaultReps = 15, defaultWeightKg = 40.0, restSeconds = 60, orderIndex = 2)
        )
        legsEx.forEach { gymDao.insertRoutineExercise(it) }

        // 3. Preload Historical Workout Logs (progressive sessions over 2 weeks)
        // Set up calendars
        val calendar = Calendar.getInstance()

        // Log 1: Push Power Focus (14 days ago)
        calendar.add(Calendar.DAY_OF_YEAR, -14)
        val s1Id = gymDao.insertSession(WorkoutSession(routineId = pushId, name = "Push Power Focus", timestamp = calendar.timeInMillis, durationMinutes = 58, rating = 4)).toInt()
        val s1Logs = listOf(
            ExerciseLog(sessionId = s1Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 1, reps = 10, weightKg = 50.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 2, reps = 10, weightKg = 50.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 3, reps = 8, weightKg = 52.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Overhead Barbell Press", targetMuscle = "Shoulders", setNumber = 1, reps = 10, weightKg = 25.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Overhead Barbell Press", targetMuscle = "Shoulders", setNumber = 2, reps = 9, weightKg = 25.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Rope Tricep Pushdown", targetMuscle = "Arms", setNumber = 1, reps = 12, weightKg = 15.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s1Id, exerciseName = "Rope Tricep Pushdown", targetMuscle = "Arms", setNumber = 2, reps = 12, weightKg = 15.0, timestamp = calendar.timeInMillis)
        )
        s1Logs.forEach { gymDao.insertExerciseLog(it) }

        // Log 2: Pull Shred Peak (11 days ago)
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(Calendar.DAY_OF_YEAR, -11)
        val s2Id = gymDao.insertSession(WorkoutSession(routineId = pullId, name = "Pull Shred Peak", timestamp = calendar.timeInMillis, durationMinutes = 52, rating = 5)).toInt()
        val s2Logs = listOf(
            ExerciseLog(sessionId = s2Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 1, reps = 5, weightKg = 70.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 2, reps = 5, weightKg = 75.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 3, reps = 5, weightKg = 80.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Lat Pulldown", targetMuscle = "Back", setNumber = 1, reps = 10, weightKg = 40.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Lat Pulldown", targetMuscle = "Back", setNumber = 2, reps = 10, weightKg = 40.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Barbell Bicep Curl", targetMuscle = "Arms", setNumber = 1, reps = 10, weightKg = 20.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s2Id, exerciseName = "Barbell Bicep Curl", targetMuscle = "Arms", setNumber = 2, reps = 10, weightKg = 20.0, timestamp = calendar.timeInMillis)
        )
        s2Logs.forEach { gymDao.insertExerciseLog(it) }

        // Log 3: Iron Legs Mastery (9 days ago)
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(Calendar.DAY_OF_YEAR, -9)
        val s3Id = gymDao.insertSession(WorkoutSession(routineId = legsId, name = "Iron Legs Mastery", timestamp = calendar.timeInMillis, durationMinutes = 62, rating = 4)).toInt()
        val s3Logs = listOf(
            ExerciseLog(sessionId = s3Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 1, reps = 10, weightKg = 60.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s3Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 2, reps = 10, weightKg = 65.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s3Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 3, reps = 10, weightKg = 70.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s3Id, exerciseName = "Seated Leg Press", targetMuscle = "Legs", setNumber = 1, reps = 12, weightKg = 100.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s3Id, exerciseName = "Seated Leg Press", targetMuscle = "Legs", setNumber = 2, reps = 12, weightKg = 110.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s3Id, exerciseName = "Calf Raises", targetMuscle = "Legs", setNumber = 1, reps = 15, weightKg = 30.0, timestamp = calendar.timeInMillis)
        )
        s3Logs.forEach { gymDao.insertExerciseLog(it) }

        // Log 4: Push Power Focus (7 days ago)
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val s4Id = gymDao.insertSession(WorkoutSession(routineId = pushId, name = "Push Power Focus", timestamp = calendar.timeInMillis, durationMinutes = 61, rating = 5)).toInt()
        val s4Logs = listOf(
            ExerciseLog(sessionId = s4Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 1, reps = 10, weightKg = 55.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 2, reps = 10, weightKg = 55.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Bench Press", targetMuscle = "Chest", setNumber = 3, reps = 10, weightKg = 57.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Overhead Barbell Press", targetMuscle = "Shoulders", setNumber = 1, reps = 10, weightKg = 27.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Overhead Barbell Press", targetMuscle = "Shoulders", setNumber = 2, reps = 10, weightKg = 27.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Rope Tricep Pushdown", targetMuscle = "Arms", setNumber = 1, reps = 12, weightKg = 17.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s4Id, exerciseName = "Rope Tricep Pushdown", targetMuscle = "Arms", setNumber = 2, reps = 12, weightKg = 17.5, timestamp = calendar.timeInMillis)
        )
        s4Logs.forEach { gymDao.insertExerciseLog(it) }

        // Log 5: Pull Shred Peak (4 days ago)
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(Calendar.DAY_OF_YEAR, -4)
        val s5Id = gymDao.insertSession(WorkoutSession(routineId = pullId, name = "Pull Shred Peak", timestamp = calendar.timeInMillis, durationMinutes = 55, rating = 5)).toInt()
        val s5Logs = listOf(
            ExerciseLog(sessionId = s5Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 1, reps = 5, weightKg = 75.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 2, reps = 5, weightKg = 80.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Barbell Deadlift", targetMuscle = "Back", setNumber = 3, reps = 5, weightKg = 85.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Lat Pulldown", targetMuscle = "Back", setNumber = 1, reps = 10, weightKg = 42.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Lat Pulldown", targetMuscle = "Back", setNumber = 2, reps = 10, weightKg = 45.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Barbell Bicep Curl", targetMuscle = "Arms", setNumber = 1, reps = 10, weightKg = 22.5, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s5Id, exerciseName = "Barbell Bicep Curl", targetMuscle = "Arms", setNumber = 2, reps = 10, weightKg = 25.0, timestamp = calendar.timeInMillis)
        )
        s5Logs.forEach { gymDao.insertExerciseLog(it) }

        // Log 6: Iron Legs Mastery (2 days ago)
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(Calendar.DAY_OF_YEAR, -2)
        val s6Id = gymDao.insertSession(WorkoutSession(routineId = legsId, name = "Iron Legs Mastery", timestamp = calendar.timeInMillis, durationMinutes = 64, rating = 5)).toInt()
        val s6Logs = listOf(
            ExerciseLog(sessionId = s6Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 1, reps = 10, weightKg = 65.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s6Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 2, reps = 10, weightKg = 70.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s6Id, exerciseName = "Barbell Back Squat", targetMuscle = "Legs", setNumber = 3, reps = 10, weightKg = 75.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s6Id, exerciseName = "Seated Leg Press", targetMuscle = "Legs", setNumber = 1, reps = 12, weightKg = 110.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s6Id, exerciseName = "Seated Leg Press", targetMuscle = "Legs", setNumber = 2, reps = 12, weightKg = 120.0, timestamp = calendar.timeInMillis),
            ExerciseLog(sessionId = s6Id, exerciseName = "Calf Raises", targetMuscle = "Legs", setNumber = 1, reps = 15, weightKg = 35.0, timestamp = calendar.timeInMillis)
        )
        s6Logs.forEach { gymDao.insertExerciseLog(it) }
    }
}
