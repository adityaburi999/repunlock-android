package com.repunlock.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.repunlock.app.coach.VoiceCoach
import com.repunlock.app.data.ExerciseAssetLoader
import com.repunlock.app.data.PersistedAppState
import com.repunlock.app.data.WorkoutPersistenceStore
import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.model.CompletedSessionRecord
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.model.UserPreferences
import com.repunlock.shared.model.WorkoutExerciseTarget
import com.repunlock.shared.model.WorkoutPlan
import com.repunlock.shared.planner.WorkoutGenerator
import com.repunlock.shared.streak.StreakEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LibraryFilterState(
    val query: String = "",
    val selectedCategory: String? = null,
    val selectedEquipment: String? = null,
    val selectedMode: TrackingMode? = null,
    val favoritesOnly: Boolean = false
)

data class AppUiState(
    val isLoading: Boolean = true,
    val catalog: ExerciseCatalog = ExerciseCatalog(emptyList()),
    val builtInPrograms: List<WorkoutPlan> = emptyList(),
    val smartDailyPlan: WorkoutPlan? = null,
    val persisted: PersistedAppState = PersistedAppState(),
    val filter: LibraryFilterState = LibraryFilterState(),
    val filteredExercises: List<Exercise> = emptyList(),
    val selectedExerciseForSheet: Exercise? = null,
    val builderDraftItems: List<WorkoutExerciseTarget> = emptyList()
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val store = WorkoutPersistenceStore(application)
    val voiceCoach = VoiceCoach(application)

    private val catalogFlow = MutableStateFlow<ExerciseCatalog?>(null)
    private val filterFlow = MutableStateFlow(LibraryFilterState())
    private val selectedSheetExerciseFlow = MutableStateFlow<Exercise?>(null)
    private val builderDraftFlow = MutableStateFlow<List<WorkoutExerciseTarget>>(emptyList())
    private val smartSeedOffsetFlow = MutableStateFlow(0L)

    val uiState: StateFlow<AppUiState> = combine(
        catalogFlow,
        store.stateFlow,
        filterFlow,
        selectedSheetExerciseFlow,
        builderDraftFlow,
        smartSeedOffsetFlow
    ) { values ->
        val catalog = values[0] as ExerciseCatalog?
        val persisted = values[1] as PersistedAppState
        val filter = values[2] as LibraryFilterState
        val sheetEx = values[3] as Exercise?
        @Suppress("UNCHECKED_CAST")
        val draftItems = values[4] as List<WorkoutExerciseTarget>
        val seedOffset = values[5] as Long

        if (catalog == null) {
            AppUiState(isLoading = true, persisted = persisted)
        } else {
            val todayEpochDay = LocalDate.now().toEpochDay()
            val reconciledStreak = StreakEngine.reconcileForDay(persisted.streak, todayEpochDay)
            val reconciledPersisted = persisted.copy(streak = reconciledStreak)
            val builtIns = WorkoutGenerator.builtInPrograms(catalog)
            val smartDaily = WorkoutGenerator.generateSmartDaily(
                catalog = catalog,
                ownedEquipment = persisted.preferences.ownedEquipment.toSet(),
                exerciseCount = 6,
                seedDay = todayEpochDay + seedOffset
            )
            val favSet = persisted.favoriteExerciseIds.toSet()
            val filtered = catalog.filter(
                query = filter.query,
                category = filter.selectedCategory,
                equipment = filter.selectedEquipment,
                trackingMode = filter.selectedMode
            ).let { list ->
                if (filter.favoritesOnly) list.filter { it.id in favSet } else list
            }

            AppUiState(
                isLoading = false,
                catalog = catalog,
                builtInPrograms = builtIns,
                smartDailyPlan = smartDaily,
                persisted = reconciledPersisted,
                filter = filter,
                filteredExercises = filtered,
                selectedExerciseForSheet = sheetEx,
                builderDraftItems = draftItems
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            val catalog = ExerciseAssetLoader.loadCatalog(getApplication())
            catalogFlow.value = catalog

            // Reconcile freeze days at startup if needed
            val todayEpochDay = LocalDate.now().toEpochDay()
            store.update { prev ->
                val reconciled = StreakEngine.reconcileForDay(prev.streak, todayEpochDay)
                prev.copy(streak = reconciled)
            }
        }
        viewModelScope.launch {
            store.stateFlow.collect { state ->
                voiceCoach.voiceEnabled = state.preferences.voiceCoachEnabled
                voiceCoach.hapticsEnabled = state.preferences.hapticsEnabled
            }
        }
    }

    fun updateSearchQuery(query: String) {
        filterFlow.value = filterFlow.value.copy(query = query)
    }

    fun selectCategory(category: String?) {
        filterFlow.value = filterFlow.value.copy(
            selectedCategory = if (filterFlow.value.selectedCategory == category) null else category
        )
    }

    fun selectEquipment(equipment: String?) {
        filterFlow.value = filterFlow.value.copy(
            selectedEquipment = if (filterFlow.value.selectedEquipment == equipment) null else equipment
        )
    }

    fun selectTrackingMode(mode: TrackingMode?) {
        filterFlow.value = filterFlow.value.copy(
            selectedMode = if (filterFlow.value.selectedMode == mode) null else mode
        )
    }

    fun toggleFavoritesOnly() {
        filterFlow.value = filterFlow.value.copy(favoritesOnly = !filterFlow.value.favoritesOnly)
    }

    fun clearFilters() {
        filterFlow.value = LibraryFilterState()
    }

    fun openExerciseSheet(exercise: Exercise?) {
        selectedSheetExerciseFlow.value = exercise
    }

    fun toggleFavorite(exerciseId: String) {
        viewModelScope.launch {
            store.update { prev ->
                val current = prev.favoriteExerciseIds.toMutableList()
                if (current.contains(exerciseId)) current.remove(exerciseId) else current.add(exerciseId)
                prev.copy(favoriteExerciseIds = current)
            }
        }
    }

    fun regenerateSmartDaily() {
        smartSeedOffsetFlow.value += 1L
    }

    fun addExerciseToBuilder(exercise: Exercise) {
        val isHold = exercise.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
        val current = builderDraftFlow.value.toMutableList()
        if (current.none { it.exerciseId == exercise.id }) {
            current += WorkoutExerciseTarget(
                exerciseId = exercise.id,
                sets = 3,
                targetReps = if (isHold) 1 else 12,
                targetHoldSeconds = if (isHold) 35 else 0,
                restSeconds = uiState.value.persisted.preferences.defaultRestSeconds
            )
            builderDraftFlow.value = current
        }
    }

    fun updateDraftTarget(index: Int, updated: WorkoutExerciseTarget) {
        val list = builderDraftFlow.value.toMutableList()
        if (index in list.indices) {
            list[index] = updated
            builderDraftFlow.value = list
        }
    }

    fun removeDraftItem(index: Int) {
        val list = builderDraftFlow.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            builderDraftFlow.value = list
        }
    }

    fun moveDraftItem(fromIndex: Int, toIndex: Int) {
        val list = builderDraftFlow.value.toMutableList()
        if (fromIndex in list.indices && toIndex in list.indices) {
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            builderDraftFlow.value = list
        }
    }

    fun saveCustomWorkout(title: String, focusTag: String) {
        val items = builderDraftFlow.value
        if (items.isEmpty()) return
        val cleanTitle = title.trim().ifEmpty { "Custom Protocol" }
        val plan = WorkoutPlan(
            id = "custom_${System.currentTimeMillis()}",
            title = cleanTitle,
            subtitle = "${items.size} custom exercises • ${items.sumOf { it.sets }} sets",
            focusTag = focusTag.ifEmpty { "Custom" },
            estimatedMinutes = (items.sumOf { it.sets } * 2).coerceAtLeast(8),
            difficultyLabel = "Custom",
            accentHex = "#2CE6FF",
            isCustom = true,
            items = items
        )
        viewModelScope.launch {
            store.update { prev ->
                prev.copy(customWorkouts = listOf(plan) + prev.customWorkouts)
            }
            builderDraftFlow.value = emptyList()
        }
    }

    fun deleteCustomWorkout(planId: String) {
        viewModelScope.launch {
            store.update { prev ->
                prev.copy(customWorkouts = prev.customWorkouts.filterNot { it.id == planId })
            }
        }
    }

    fun buildSingleExercisePlan(exercise: Exercise): WorkoutPlan {
        val isHold = exercise.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
        return WorkoutPlan(
            id = "single_${exercise.id}_${System.currentTimeMillis()}",
            title = exercise.name,
            subtitle = "Focused 3-set protocol",
            focusTag = exercise.category,
            estimatedMinutes = 6,
            difficultyLabel = exercise.difficultyTier.label,
            accentHex = "#C8FF2E",
            items = listOf(
                WorkoutExerciseTarget(
                    exerciseId = exercise.id,
                    sets = 3,
                    targetReps = if (isHold) 1 else 12,
                    targetHoldSeconds = if (isHold) 35 else 0,
                    restSeconds = 40
                )
            )
        )
    }

    fun recordCompletedWorkout(
        plan: WorkoutPlan,
        durationSeconds: Int,
        totalReps: Int,
        totalSets: Int,
        avgQualityPercent: Int,
        usedAiCamera: Boolean,
        spotCheckPassed: Boolean
    ) {
        val catalog = catalogFlow.value ?: return
        val todayEpochDay = LocalDate.now().toEpochDay()
        val exerciseIds = plan.items.map { it.exerciseId }
        val muscles = exerciseIds
            .mapNotNull { catalog.getById(it) }
            .flatMap { it.primary_muscles }
            .distinct()

        val record = CompletedSessionRecord(
            id = "sess_${System.currentTimeMillis()}",
            workoutTitle = plan.title,
            completedAtEpochMs = System.currentTimeMillis(),
            epochDay = todayEpochDay,
            durationSeconds = durationSeconds,
            totalReps = totalReps,
            totalSets = totalSets,
            averageQualityPercent = avgQualityPercent,
            usedAiCamera = usedAiCamera,
            spotCheckPassed = spotCheckPassed,
            exerciseIds = exerciseIds,
            musclesTrained = muscles
        )

        viewModelScope.launch {
            store.update { prev ->
                val updatedStreak = StreakEngine.recordWorkoutCompletion(
                    currentState = prev.streak,
                    todayEpochDay = todayEpochDay,
                    repsCompleted = totalReps,
                    activeSeconds = durationSeconds,
                    spotCheckVerified = spotCheckPassed
                )
                prev.copy(
                    streak = updatedStreak,
                    sessionHistory = (listOf(record) + prev.sessionHistory).take(200)
                )
            }
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            store.update { prev ->
                prev.copy(preferences = transform(prev.preferences))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceCoach.release()
    }
}
