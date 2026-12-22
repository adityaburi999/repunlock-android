package com.repunlock.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.model.WorkoutExerciseTarget
import com.repunlock.shared.model.WorkoutPlan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainScreen(
    uiState: AppUiState,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onDeleteCustomWorkout: (String) -> Unit,
    onAddExerciseToDraft: (Exercise) -> Unit,
    onUpdateDraftTarget: (Int, WorkoutExerciseTarget) -> Unit,
    onRemoveDraftItem: (Int) -> Unit,
    onMoveDraftItem: (Int, Int) -> Unit,
    onSaveCustomWorkout: (String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var customTitle by remember { mutableStateOf("") }
    var showPickerSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Midnight)
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "TRAINING ARCHITECT",
                style = MaterialTheme.typography.labelSmall,
                color = RepColors.VoltLime
            )
            Text(
                text = "Workouts & Builder",
                style = MaterialTheme.typography.headlineMedium,
                color = RepColors.TextPrimary
            )
        }

        Spacer(Modifier.height(10.dp))

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = RepColors.Carbon,
            contentColor = RepColors.VoltLime
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Protocols (${uiState.builtInPrograms.size + uiState.persisted.customWorkouts.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Custom Builder (${uiState.builderDraftItems.size})") }
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.persisted.customWorkouts.isNotEmpty()) {
                    item {
                        Text(
                            text = "YOUR CUSTOM PROTOCOLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                    }
                    items(uiState.persisted.customWorkouts, key = { it.id }) { custom ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProgramDeckCard(
                                plan = custom,
                                catalog = uiState.catalog,
                                onStart = { onStartWorkout(custom) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.PulseCoral,
                                    modifier = Modifier
                                        .clickable { onDeleteCustomWorkout(custom.id) }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "CURATED REPUNLOCK PROGRAMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.TextSecondary
                    )
                }

                items(uiState.builtInPrograms, key = { it.id }) { plan ->
                    ProgramDeckCard(
                        plan = plan,
                        catalog = uiState.catalog,
                        onStart = { onStartWorkout(plan) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text("Workout Name (e.g. Push + Core Destroyer)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = RepColors.Carbon,
                            unfocusedContainerColor = RepColors.Carbon,
                            focusedBorderColor = RepColors.VoltLime,
                            unfocusedBorderColor = RepColors.GlassBorder,
                            focusedTextColor = RepColors.TextPrimary,
                            unfocusedTextColor = RepColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { showPickerSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = RepColors.KineticCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Exercises from 158-Exercise Vault", color = RepColors.KineticCyan)
                    }
                }

                if (uiState.builderDraftItems.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = RepColors.Carbon,
                            border = BorderStroke(1.dp, RepColors.GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Queue is empty",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RepColors.TextPrimary
                                )
                                Text(
                                    text = "Tap above to add exercises or queue directly from any 3D exercise sheet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RepColors.TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(uiState.builderDraftItems, key = { idx, item -> "${item.exerciseId}_$idx" }) { idx, target ->
                        val ex = uiState.catalog.getById(target.exerciseId)
                        if (ex != null) {
                            BuilderExerciseRow(
                                exercise = ex,
                                target = target,
                                canMoveUp = idx > 0,
                                canMoveDown = idx < uiState.builderDraftItems.lastIndex,
                                onMoveUp = { onMoveDraftItem(idx, idx - 1) },
                                onMoveDown = { onMoveDraftItem(idx, idx + 1) },
                                onUpdate = { onUpdateDraftTarget(idx, it) },
                                onRemove = { onRemoveDraftItem(idx) }
                            )
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                onSaveCustomWorkout(customTitle, "Custom")
                                customTitle = ""
                                selectedTab = 0
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RepColors.VoltLime,
                                contentColor = RepColors.Obsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Custom Protocol", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    if (showPickerSheet) {
        var pickerQuery by remember { mutableStateOf("") }
        val matches = remember(pickerQuery, uiState.catalog.exercises) {
            uiState.catalog.filter(query = pickerQuery)
        }
        val queuedIds = uiState.builderDraftItems.map { it.exerciseId }.toSet()

        ModalBottomSheet(
            onDismissRequest = { showPickerSheet = false },
            containerColor = RepColors.Carbon
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Exercises",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RepColors.TextPrimary
                )
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Filter by name or muscle...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(matches, key = { it.id }) { ex ->
                        val added = ex.id in queuedIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RepColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (added) RepColors.VoltLime else RepColors.GlassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddExerciseToDraft(ex) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExerciseWebpThumb(
                                    exerciseId = ex.id,
                                    contentDescription = ex.name,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(64.dp, 44.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                                    Text(
                                        "${ex.category} • ${ex.equipmentType.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RepColors.TextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (added) RepColors.VoltLime else RepColors.KineticCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuilderExerciseRow(
    exercise: Exercise,
    target: WorkoutExerciseTarget,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUpdate: (WorkoutExerciseTarget) -> Unit,
    onRemove: () -> Unit
) {
    val isHold = exercise.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExerciseWebpThumb(
                    exerciseId = exercise.id,
                    contentDescription = exercise.name,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(68.dp, 46.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                    Text(exercise.category, style = MaterialTheme.typography.labelSmall, color = RepColors.TextSecondary)
                }
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = if (canMoveUp) RepColors.TextPrimary else RepColors.TextMuted)
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Down", tint = if (canMoveDown) RepColors.TextPrimary else RepColors.TextMuted)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = RepColors.PulseCoral)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepperBadge(
                    label = "SETS",
                    value = "${target.sets}",
                    onMinus = { if (target.sets > 1) onUpdate(target.copy(sets = target.sets - 1)) },
                    onPlus = { onUpdate(target.copy(sets = (target.sets + 1).coerceAtMost(10))) },
                    modifier = Modifier.weight(1f)
                )
                if (isHold) {
                    StepperBadge(
                        label = "HOLD",
                        value = "${target.targetHoldSeconds}s",
                        onMinus = { if (target.targetHoldSeconds > 10) onUpdate(target.copy(targetHoldSeconds = target.targetHoldSeconds - 5)) },
                        onPlus = { onUpdate(target.copy(targetHoldSeconds = (target.targetHoldSeconds + 5).coerceAtMost(180))) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StepperBadge(
                        label = "REPS",
                        value = "${target.targetReps}",
                        onMinus = { if (target.targetReps > 1) onUpdate(target.copy(targetReps = target.targetReps - 1)) },
                        onPlus = { onUpdate(target.copy(targetReps = (target.targetReps + 1).coerceAtMost(50))) },
                        modifier = Modifier.weight(1f)
                    )
                }
                StepperBadge(
                    label = "REST",
                    value = "${target.restSeconds}s",
                    onMinus = { if (target.restSeconds > 15) onUpdate(target.copy(restSeconds = target.restSeconds - 15)) },
                    onPlus = { onUpdate(target.copy(restSeconds = (target.restSeconds + 15).coerceAtMost(180))) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StepperBadge(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RepColors.SurfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = RepColors.TextMuted)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    color = RepColors.KineticCyan,
                    modifier = Modifier
                        .clickable { onMinus() }
                        .padding(horizontal = 4.dp)
                )
                Text(value, style = MaterialTheme.typography.labelLarge, color = RepColors.TextPrimary)
                Text(
                    text = "+",
                    style = MaterialTheme.typography.titleMedium,
                    color = RepColors.VoltLime,
                    modifier = Modifier
                        .clickable { onPlus() }
                        .padding(horizontal = 4.dp)
                )
            }
        }
    }
}
