package com.repunlock.shared.catalog

import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.ExerciseManifest
import com.repunlock.shared.model.TrackingMode
import kotlinx.serialization.json.Json

class ExerciseCatalog(val exercises: List<Exercise>) {

    private val byId: Map<String, Exercise> = exercises.associateBy { it.id }

    val categories: List<String> = exercises.map { it.category }.distinct()
    val equipmentKeys: List<String> = exercises.map { it.equipment }.distinct()
    val allMuscles: List<String> = exercises.flatMap { it.primary_muscles }.distinct().sorted()

    fun getById(id: String): Exercise? = byId[id]

    fun filter(
        query: String = "",
        category: String? = null,
        equipment: String? = null,
        trackingMode: TrackingMode? = null,
        muscle: String? = null
    ): List<Exercise> {
        val q = query.trim().lowercase()
        return exercises.filter { ex ->
            val matchesCategory = category.isNullOrBlank() || ex.category == category
            val matchesEquipment = equipment.isNullOrBlank() || ex.equipment == equipment
            val matchesMode = trackingMode == null || ex.camera_tracking_spec.mode == trackingMode
            val matchesMuscle = muscle.isNullOrBlank() || ex.primary_muscles.any {
                it.equals(muscle, ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                ex.name.lowercase().contains(q) ||
                ex.category.lowercase().contains(q) ||
                ex.primary_muscles.any { it.lowercase().contains(q) } ||
                ex.equipment.lowercase().contains(q)

            matchesCategory && matchesEquipment && matchesMode && matchesMuscle && matchesQuery
        }
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parseFromJson(rawJson: String): ExerciseCatalog {
            val manifest = json.decodeFromString<ExerciseManifest>(rawJson)
            return ExerciseCatalog(manifest.exercises)
        }
    }
}
