package com.repunlock.app

import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.planner.WorkoutGenerator
import com.repunlock.shared.tracking.PoseLandmarkIndex
import com.repunlock.shared.tracking.PosePoint
import com.repunlock.shared.tracking.RepCounterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogIntegrationTest {
    @Test
    fun all158ExercisesParseAndInitializeProgramsAndEngines() {
        val assetsDir = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        ).first { it.exists() }

        val jsonText = File(assetsDir, "exercises.json").readText()
        val catalog = ExerciseCatalog.parseFromJson(jsonText)
        assertEquals(158, catalog.exercises.size)

        // Verify every single exercise has both .mp4 and .webp bundled and initializes RepCounterEngine cleanly
        for (ex in catalog.exercises) {
            assertTrue("Missing mp4 for ${ex.id}", File(assetsDir, "exercises/${ex.id}.mp4").exists())
            assertTrue("Missing webp for ${ex.id}", File(assetsDir, "exercises/${ex.id}.webp").exists())
            val engine = RepCounterEngine(ex)
            val dummyPose = List(33) { PosePoint(0.5f, 0.5f, 0f, 0.9f) }
            val snap = engine.processFrame(dummyPose, 100L)
            assertTrue(snap.trackedJointIndices.first in 0..32)
        }

        // Verify built-in programs resolve all exercise IDs
        val programs = WorkoutGenerator.builtInPrograms(catalog)
        assertEquals(7, programs.size)
        for (plan in programs) {
            assertTrue("Program ${plan.id} empty", plan.items.isNotEmpty())
            for (item in plan.items) {
                assertTrue("Missing exercise ${item.exerciseId}", catalog.getById(item.exerciseId) != null)
            }
        }
    }
}
