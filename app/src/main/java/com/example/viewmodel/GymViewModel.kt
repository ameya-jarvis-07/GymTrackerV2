package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.data.api.WorkoutGenerator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

class GymViewModel(application: Application) : AndroidViewModel(application) {
    private val database = GymDatabase.getDatabase(application)
    private val repository = GymRepository(database.gymDao())

    // --- Core States ---
    val routines: StateFlow<List<WorkoutRoutine>> = repository.allRoutines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<WorkoutSession>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<ExerciseLog>> = repository.allExerciseLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val distinctExercises: StateFlow<List<String>> = repository.distinctLoggedExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- AI Generator Loading States ---
    private val _aiGenerationLoading = MutableStateFlow(false)
    val aiGenerationLoading: StateFlow<Boolean> = _aiGenerationLoading.asStateFlow()

    private val _aiGenerationError = MutableStateFlow<String?>(null)
    val aiGenerationError: StateFlow<String?> = _aiGenerationError.asStateFlow()

    // --- Active Workout Logging State ---
    private val _activeRoutine = MutableStateFlow<WorkoutRoutine?>(null)
    val activeRoutine: StateFlow<WorkoutRoutine?> = _activeRoutine.asStateFlow()

    private val _activeWorkoutExercises = MutableStateFlow<List<ActiveExerciseState>>(emptyList())
    val activeWorkoutExercises: StateFlow<List<ActiveExerciseState>> = _activeWorkoutExercises.asStateFlow()

    // Active Timer (seconds elapsed)
    private val _activeWorkoutSeconds = MutableStateFlow(0)
    val activeWorkoutSeconds: StateFlow<Int> = _activeWorkoutSeconds.asStateFlow()

    private var timerJob: kotlinx.coroutines.Job? = null

    // For selected exercise chart zoom
    private val _selectedChartExercise = MutableStateFlow("Bench Press")
    val selectedChartExercise: StateFlow<String> = _selectedChartExercise.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.prePopulateIfEmpty()
                // Auto select first distinct exercise if available once loaded
                distinctExercises.collectLatest { list ->
                    if (list.isNotEmpty() && _selectedChartExercise.value == "Bench Press" && !list.contains("Bench Press")) {
                        _selectedChartExercise.value = list.first()
                    }
                }
            } catch (e: Exception) {
                Log.e("GymViewModel", "Populate database failed", e)
            }
        }
    }

    fun selectChartExercise(name: String) {
        _selectedChartExercise.value = name
    }

    // --- AI Routine Generation ---
    fun generateAiRoutine(
        targetGoal: String,
        difficulty: String,
        equipment: String,
        durationMinutes: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _aiGenerationLoading.value = true
            _aiGenerationError.value = null
            try {
                val (routine, exercises) = WorkoutGenerator.generateCustomRoutine(
                    targetGoal, difficulty, equipment, durationMinutes
                )
                repository.saveRoutineWithExercises(routine, exercises)
                onSuccess()
            } catch (e: Exception) {
                _aiGenerationError.value = "Failed to generate: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _aiGenerationLoading.value = false
            }
        }
    }

    // --- Custom Manual Routine Creation ---
    fun createManualRoutine(name: String, description: String, goal: String, difficulty: String, duration: Int, exercises: List<RoutineExercise>) {
        viewModelScope.launch {
            val routine = WorkoutRoutine(
                name = name,
                description = description,
                targetGoal = goal,
                difficulty = difficulty,
                durationMinutes = duration,
                isCustom = true
            )
            repository.saveRoutineWithExercises(routine, exercises)
        }
    }

    fun deleteRoutine(routine: WorkoutRoutine) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
        }
    }

    fun getExercisesForRoutineFlow(routineId: Int): Flow<List<RoutineExercise>> {
        return repository.getExercisesForRoutineFlow(routineId)
    }

    // --- Live Tracker Operations ---
    fun startWorkoutSession(routine: WorkoutRoutine) {
        viewModelScope.launch {
            _activeRoutine.value = routine
            _activeWorkoutSeconds.value = 0

            // Load original template exercises
            val templateExs = repository.getExercisesForRoutine(routine.id)
            val stateList = templateExs.map { template ->
                ActiveExerciseState(
                    name = template.name,
                    targetMuscle = template.targetMuscle,
                    sets = List(template.defaultSets) { setIdx ->
                        ActiveSetLog(
                            setNumber = setIdx + 1,
                            reps = template.defaultReps,
                            weightKg = template.defaultWeightKg,
                            completed = false
                        )
                    }
                )
            }
            _activeWorkoutExercises.value = stateList

            // Start simple ticking timer
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    kotlinx.coroutines.delay(1000)
                    _activeWorkoutSeconds.value += 1
                }
            }
        }
    }

    fun startQuickWorkout() {
        val quickRoutine = WorkoutRoutine(
            name = "Quick Free Workout",
            description = "Custom free tracking session without templates.",
            targetGoal = "Build Muscle",
            difficulty = "Beginner",
            durationMinutes = 45,
            isCustom = true
        )
        startWorkoutSession(quickRoutine)
    }

    fun activeSetUpdated(exerciseIndex: Int, setIndex: Int, reps: Int, weight: Double, completed: Boolean) {
        val currentList = _activeWorkoutExercises.value.toMutableList()
        if (exerciseIndex in currentList.indices) {
            val ex = currentList[exerciseIndex]
            val setList = ex.sets.toMutableList()
            if (setIndex in setList.indices) {
                setList[setIndex] = setList[setIndex].copy(
                    reps = reps,
                    weightKg = weight,
                    completed = completed
                )
                currentList[exerciseIndex] = ex.copy(sets = setList)
                _activeWorkoutExercises.value = currentList
            }
        }
    }

    fun addNewSetToActiveExercise(exerciseIndex: Int) {
        val currentList = _activeWorkoutExercises.value.toMutableList()
        if (exerciseIndex in currentList.indices) {
            val ex = currentList[exerciseIndex]
            val setList = ex.sets.toMutableList()
            val lastSet = setList.lastOrNull()
            val newSet = ActiveSetLog(
                setNumber = setList.size + 1,
                reps = lastSet?.reps ?: 10,
                weightKg = lastSet?.weightKg ?: 20.0,
                completed = false
            )
            setList.add(newSet)
            currentList[exerciseIndex] = ex.copy(sets = setList)
            _activeWorkoutExercises.value = currentList
        }
    }

    fun removeLastSetFromActiveExercise(exerciseIndex: Int) {
        val currentList = _activeWorkoutExercises.value.toMutableList()
        if (exerciseIndex in currentList.indices) {
            val ex = currentList[exerciseIndex]
            val setList = ex.sets.toMutableList()
            if (setList.size > 1) {
                setList.removeAt(setList.size -1)
                currentList[exerciseIndex] = ex.copy(sets = setList)
                _activeWorkoutExercises.value = currentList
            }
        }
    }

    fun addExerciseToActiveWorkout(name: String, muscle: String) {
        val currentList = _activeWorkoutExercises.value.toMutableList()
        val newEx = ActiveExerciseState(
            name = name,
            targetMuscle = muscle,
            sets = listOf(ActiveSetLog(1, 10, 20.0, false))
        )
        currentList.add(newEx)
        _activeWorkoutExercises.value = currentList
    }

    fun finishWorkoutSession(rating: Int) {
        val routine = _activeRoutine.value ?: return
        val currentExercises = _activeWorkoutExercises.value
        val durationMins = (_activeWorkoutSeconds.value / 60).coerceAtLeast(1)
        val timestamp = System.currentTimeMillis()

        viewModelScope.launch {
            // Save Session
            val session = WorkoutSession(
                routineId = if (routine.id > 0) routine.id else null,
                name = routine.name,
                timestamp = timestamp,
                durationMinutes = durationMins,
                rating = rating
            )

            // Map completed sets
            val exerciseLogsToSave = mutableListOf<ExerciseLog>()
            for (ex in currentExercises) {
                for (set in ex.sets) {
                    // Save sets that user completed or standard sets in finished workout
                    if (set.completed || set.reps > 0) {
                        exerciseLogsToSave.add(
                            ExerciseLog(
                                sessionId = 0, // Assigned inside Repository save
                                exerciseName = ex.name,
                                targetMuscle = ex.targetMuscle,
                                setNumber = set.setNumber,
                                reps = set.reps,
                                weightKg = set.weightKg,
                                timestamp = timestamp
                            )
                        )
                    }
                }
            }

            if (exerciseLogsToSave.isNotEmpty()) {
                repository.saveWorkoutSession(session, exerciseLogsToSave)
            }

            // Reset States
            cancelActiveWorkout()
        }
    }

    fun cancelActiveWorkout() {
        timerJob?.cancel()
        timerJob = null
        _activeRoutine.value = null
        _activeWorkoutExercises.value = emptyList()
        _activeWorkoutSeconds.value = 0
    }

    fun deleteSession(sessionId: Int) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }

    // --- Computed Stat Stream Helpers for Visualization ---

    // Week logs showing workout counts over the last 14 days (by date string representation)
    val pastWeeksWorkouts: Flow<List<WorkoutDayStat>> = sessions.map { sessionsList ->
        val result = mutableListOf<WorkoutDayStat>()
        val cal = Calendar.getInstance()

        // Generate past 7 days buckets
        for (i in 6 downTo 0) {
            val bucketCal = Calendar.getInstance()
            bucketCal.add(Calendar.DAY_OF_YEAR, -i)
            val dayOfMonth = bucketCal.get(Calendar.DAY_OF_MONTH)
            val month = bucketCal.get(Calendar.MONTH) + 1
            val label = "$dayOfMonth/$month"

            // Count sessions completed on this calendar day
            val count = sessionsList.count { sess ->
                val sessCal = Calendar.getInstance()
                sessCal.timeInMillis = sess.timestamp
                sessCal.get(Calendar.YEAR) == bucketCal.get(Calendar.YEAR) &&
                sessCal.get(Calendar.DAY_OF_YEAR) == bucketCal.get(Calendar.DAY_OF_YEAR)
            }
            result.add(WorkoutDayStat(label, count))
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weight Progression for Selected Exercise
    val exerciseProgression: Flow<List<ExerciseProgressPoint>> = combine(
        allLogs, _selectedChartExercise
    ) { logs, selectedEx ->
        val relevantLogs = logs.filter { it.exerciseName.equals(selectedEx, ignoreCase = true) }
        val sessionGroups = relevantLogs.groupBy { it.timestamp }

        sessionGroups.map { (timestamp, setLogs) ->
            val dateLabel = getShortDateLabel(timestamp)
            val maxWeight = setLogs.maxOfOrNull { it.weightKg } ?: 0.0
            val totalVolume = setLogs.sumOf { it.reps.toDouble() * it.weightKg }
            val avgReps = setLogs.map { it.reps }.average().takeIf { !it.isNaN() } ?: 0.0

            ExerciseProgressPoint(
                timestamp = timestamp,
                dateLabel = dateLabel,
                maxWeightKg = maxWeight,
                totalVolumeKg = totalVolume,
                averageReps = avgReps.toFloat()
            )
        }.sortedBy { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun getShortDateLabel(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthLabel = when(cal.get(Calendar.MONTH)) {
            Calendar.JANUARY -> "Jan"
            Calendar.FEBRUARY -> "Feb"
            Calendar.MARCH -> "Mar"
            Calendar.APRIL -> "Apr"
            Calendar.MAY -> "May"
            Calendar.JUNE -> "Jun"
            Calendar.JULY -> "Jul"
            Calendar.AUGUST -> "Aug"
            Calendar.SEPTEMBER -> "Sep"
            Calendar.OCTOBER -> "Oct"
            Calendar.NOVEMBER -> "Nov"
            Calendar.DECEMBER -> "Dec"
            else -> ""
        }
        return "$day $monthLabel"
    }
}

// --- Local Helpers ---

data class ActiveExerciseState(
    val name: String,
    val targetMuscle: String,
    val sets: List<ActiveSetLog>
)

data class ActiveSetLog(
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val completed: Boolean
)

data class WorkoutDayStat(
    val dayLabel: String,
    val count: Int
)

data class ExerciseProgressPoint(
    val timestamp: Long,
    val dateLabel: String,
    val maxWeightKg: Double,
    val totalVolumeKg: Double,
    val averageReps: Float
)
