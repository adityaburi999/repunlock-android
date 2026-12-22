package com.repunlock.app.data

import android.content.Context
import com.repunlock.shared.catalog.ExerciseCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ExerciseAssetLoader {
    suspend fun loadCatalog(context: Context): ExerciseCatalog = withContext(Dispatchers.IO) {
        val raw = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        ExerciseCatalog.parseFromJson(raw)
    }

    fun mp4AssetUri(exerciseId: String): String =
        "asset:///exercises/$exerciseId.mp4"

    fun webpAssetPath(exerciseId: String): String =
        "file:///android_asset/exercises/$exerciseId.webp"
}
