package com.repunlock.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repunlock.app.ui.components.StudioExerciseSheet
import com.repunlock.app.ui.screens.HomeScreen
import com.repunlock.app.ui.screens.LibraryScreen
import com.repunlock.app.ui.screens.LiveCoachScreen
import com.repunlock.app.ui.screens.ProgressScreen
import com.repunlock.app.ui.screens.TrainScreen
import com.repunlock.app.ui.screens.WorkoutPlayerScreen
import com.repunlock.app.ui.state.AppViewModel
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.app.ui.theme.RepUnlockTheme
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.WorkoutPlan

private enum class RootTab(val label: String, val icon: ImageVector) {
    TODAY("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.ViewList),
    AI_COACH("AI Coach", Icons.Rounded.Bolt),
    TRAIN("Train", Icons.Rounded.FitnessCenter),
    PROGRESS("Body", Icons.Rounded.AccessibilityNew)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D1321")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0D1321"))
        )
        super.onCreate(savedInstanceState)
        setContent {
            RepUnlockTheme {
                RepUnlockRootApp()
            }
        }
    }
}

@Composable
private fun RepUnlockRootApp(viewModel: AppViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(RootTab.TODAY) }
    var activeWorkoutPlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var liveCoachExercise by remember { mutableStateOf<Exercise?>(null) }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RepColors.Midnight),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = RepColors.VoltLime)
                Text(
                    text = "Loading 158 3D Exercises...",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.TextSecondary
                )
            }
        }
        return
    }

    val workoutPlan = activeWorkoutPlan
    if (workoutPlan != null) {
        WorkoutPlayerScreen(
            plan = workoutPlan,
            catalog = uiState.catalog,
            voiceCoach = viewModel.voiceCoach,
            initialCountdownSeconds = uiState.persisted.preferences.countdownSeconds,
            onCompleteSession = { durationSec, reps, sets, avgQ, usedCam, spotPassed ->
                viewModel.recordCompletedWorkout(
                    plan = workoutPlan,
                    durationSeconds = durationSec,
                    totalReps = reps,
                    totalSets = sets,
                    avgQualityPercent = avgQ,
                    usedAiCamera = usedCam,
                    spotCheckPassed = spotPassed
                )
            },
            onExit = { activeWorkoutPlan = null }
        )
        return
    }

    val coachEx = liveCoachExercise
    if (coachEx != null) {
        LiveCoachScreen(
            initialExercise = coachEx,
            catalog = uiState.catalog,
            voiceCoach = viewModel.voiceCoach,
            onClose = { liveCoachExercise = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Midnight)
            .statusBarsPadding()
    ) {
        when (currentTab) {
            RootTab.TODAY -> HomeScreen(
                uiState = uiState,
                onStartWorkout = { activeWorkoutPlan = it },
                onShuffleSmartWorkout = { viewModel.regenerateSmartDaily() },
                onBrowseCategory = { category ->
                    viewModel.clearFilters()
                    viewModel.selectCategory(category)
                    currentTab = RootTab.LIBRARY
                },
                onOpenExercise = { viewModel.openExerciseSheet(it) },
                onOpenAiCoach = {
                    val fallback = uiState.catalog.getById("bodyweight_squat")
                        ?: uiState.catalog.exercises.first()
                    liveCoachExercise = fallback
                },
                onOpenBuilder = {
                    currentTab = RootTab.TRAIN
                }
            )

            RootTab.LIBRARY -> LibraryScreen(
                uiState = uiState,
                onQueryChange = viewModel::updateSearchQuery,
                onSelectCategory = viewModel::selectCategory,
                onSelectEquipment = viewModel::selectEquipment,
                onSelectTrackingMode = viewModel::selectTrackingMode,
                onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                onClearFilters = viewModel::clearFilters,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenExercise = viewModel::openExerciseSheet
            )

            RootTab.AI_COACH -> {
                val defaultEx = uiState.catalog.getById("bodyweight_squat")
                    ?: uiState.catalog.exercises.first()
                liveCoachExercise = defaultEx
                currentTab = RootTab.TODAY
            }

            RootTab.TRAIN -> TrainScreen(
                uiState = uiState,
                onStartWorkout = { activeWorkoutPlan = it },
                onDeleteCustomWorkout = viewModel::deleteCustomWorkout,
                onAddExerciseToDraft = viewModel::addExerciseToBuilder,
                onUpdateDraftTarget = viewModel::updateDraftTarget,
                onRemoveDraftItem = viewModel::removeDraftItem,
                onMoveDraftItem = viewModel::moveDraftItem,
                onSaveCustomWorkout = viewModel::saveCustomWorkout
            )

            RootTab.PROGRESS -> ProgressScreen(
                uiState = uiState,
                onUpdatePreferences = viewModel::updatePreferences
            )
        }

        // Gravl / Fitbod-inspired Sleek Edge-to-Edge Bottom Navigation with Pill Icon Highlight
        Surface(
            color = RepColors.Midnight.copy(alpha = 0.98f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.navigationBarsPadding()) {
                HorizontalDivider(color = RepColors.Hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RootTab.entries.forEach { tab ->
                        val selected = tab == currentTab
                        val isAiButton = tab == RootTab.AI_COACH
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isAiButton) {
                                        liveCoachExercise = uiState.catalog.getById("bodyweight_squat")
                                            ?: uiState.catalog.exercises.first()
                                    } else {
                                        currentTab = tab
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        when {
                                            isAiButton -> RepColors.VoltLime
                                            selected -> RepColors.PillActive
                                            else -> Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = when {
                                        isAiButton -> RepColors.Obsidian
                                        selected -> RepColors.TextPrimary
                                        else -> RepColors.TextMuted
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isAiButton -> RepColors.VoltLime
                                    selected -> RepColors.TextPrimary
                                    else -> RepColors.TextMuted
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val sheetExercise = uiState.selectedExerciseForSheet
    if (sheetExercise != null) {
        StudioExerciseSheet(
            exercise = sheetExercise,
            isFavorite = sheetExercise.id in uiState.persisted.favoriteExerciseIds,
            onToggleFavorite = { viewModel.toggleFavorite(sheetExercise.id) },
            onDismiss = { viewModel.openExerciseSheet(null) },
            onLaunchAiCoach = { ex ->
                viewModel.openExerciseSheet(null)
                liveCoachExercise = ex
            },
            onStartSingleWorkout = { ex ->
                viewModel.openExerciseSheet(null)
                activeWorkoutPlan = viewModel.buildSingleExercisePlan(ex)
            },
            onAddToBuilder = { ex ->
                viewModel.addExerciseToBuilder(ex)
                viewModel.openExerciseSheet(null)
                currentTab = RootTab.TRAIN
            }
        )
    }
}
