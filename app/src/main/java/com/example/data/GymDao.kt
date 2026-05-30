package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    // --- Workout Routines ---
    @Query("SELECT * FROM workout_routines ORDER BY isCustom DESC, name ASC")
    fun getAllRoutines(): Flow<List<WorkoutRoutine>>

    @Query("SELECT * FROM workout_routines WHERE id = :id")
    suspend fun getRoutineById(id: Int): WorkoutRoutine?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: WorkoutRoutine): Long

    @Update
    suspend fun updateRoutine(routine: WorkoutRoutine)

    @Delete
    suspend fun deleteRoutine(routine: WorkoutRoutine)

    // --- Routine Exercises ---
    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    fun getExercisesForRoutineFlow(routineId: Int): Flow<List<RoutineExercise>>

    @Query("SELECT * FROM routine_exercises WHERE routineId = :routineId ORDER BY orderIndex ASC")
    suspend fun getExercisesForRoutine(routineId: Int): List<RoutineExercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercise(exercise: RoutineExercise)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteExercisesForRoutine(routineId: Int)

    // --- Workout Sessions (History) ---
    @Query("SELECT * FROM workout_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Int): WorkoutSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Int)

    // --- Exercise Logs (Sets) ---
    @Query("SELECT * FROM exercise_logs WHERE sessionId = :sessionId ORDER BY exerciseName ASC, setNumber ASC")
    fun getLogsForSession(sessionId: Int): Flow<List<ExerciseLog>>

    @Query("SELECT * FROM exercise_logs WHERE sessionId = :sessionId ORDER BY exerciseName ASC, setNumber ASC")
    suspend fun getLogsForSessionDirect(sessionId: Int): List<ExerciseLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseLog(log: ExerciseLog)

    @Query("SELECT * FROM exercise_logs ORDER BY timestamp ASC")
    fun getAllExerciseLogs(): Flow<List<ExerciseLog>>

    @Query("SELECT * FROM exercise_logs WHERE exerciseName = :exerciseName ORDER BY timestamp ASC")
    fun getLogsForExercise(exerciseName: String): Flow<List<ExerciseLog>>

    @Query("SELECT DISTINCT exerciseName FROM exercise_logs ORDER BY exerciseName ASC")
    fun getDistinctLoggedExercises(): Flow<List<String>>
}
