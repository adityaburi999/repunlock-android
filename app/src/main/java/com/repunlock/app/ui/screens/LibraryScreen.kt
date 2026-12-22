package com.repunlock.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.components.AnatomicalBodyCanvas
import com.repunlock.app.ui.components.BodyRegion
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.EquipmentType
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode

private data class MuscleShortcut(
    val label: String,
    val queryKey: String,
    val region: BodyRegion,
    val isBack: Boolean
)

private val MUSCLE_SHORTCUTS = listOf(
    MuscleShortcut("Chest", "chest", BodyRegion.CHEST, false),
    MuscleShortcut("Back / Lats", "lats", BodyRegion.LATS, true),
    MuscleShortcut("Shoulders", "deltoid", BodyRegion.SHOULDERS, false),
    MuscleShortcut("Quads", "quadriceps", BodyRegion.QUADS, false),
    MuscleShortcut("Glutes", "glutes", BodyRegion.GLUTES, true),
    MuscleShortcut("Abs / Core", "abs", BodyRegion.ABS, false),
    MuscleShortcut("Biceps", "biceps", BodyRegion.BICEPS, false),
    MuscleShortcut("Triceps", "triceps", BodyRegion.TRICEPS, true)
)

@Composable
fun LibraryScreen(
    uiState: AppUiState,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectEquipment: (String?) -> Unit,
    onSelectTrackingMode: (TrackingMode?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenExercise: (Exercise) -> Unit
) {
    val filter = uiState.filter
    val favSet = uiState.persisted.favoriteExerciseIds.toSet()
    var isGridMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Midnight)
            .padding(top = 12.dp)
    ) {
        // Gravl-inspired Pinned Search Bar + Layout Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text("Search ${uiState.catalog.exercises.size} exercises...", color = RepColors.TextMuted)
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = RepColors.TextSecondary)
                },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = RepColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = RepColors.SurfaceElevated,
                    unfocusedContainerColor = RepColors.SurfaceElevated,
                    focusedBorderColor = RepColors.VoltLime,
                    unfocusedBorderColor = RepColors.GlassBorder,
                    focusedTextColor = RepColors.TextPrimary,
                    unfocusedTextColor = RepColors.TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RepColors.SurfaceElevated,
                border = BorderStroke(1.dp, RepColors.GlassBorder),
                modifier = Modifier
                    .size(50.dp)
                    .clickable { isGridMode = !isGridMode }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isGridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Switch Layout",
                        tint = RepColors.VoltLime
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Filter chips row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filter.favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    label = { Text("Saved") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.PulseCoralDim,
                        selectedLabelColor = RepColors.PulseCoral,
                        selectedLeadingIconColor = RepColors.PulseCoral
                    )
                )
            }
            items(EquipmentType.entries) { eq ->
                val selected = filter.selectedEquipment == eq.key
                FilterChip(
                    selected = selected,
                    onClick = { onSelectEquipment(eq.key) },
                    label = { Text(eq.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.VoltLimeDim,
                        selectedLabelColor = RepColors.VoltLime
                    )
                )
            }
            items(TrackingMode.entries) { mode ->
                val selected = filter.selectedMode == mode
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTrackingMode(mode) },
                    label = { Text(mode.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.KineticCyanDim,
                        selectedLabelColor = RepColors.KineticCyan
                    )
                )
            }
        }

        val hasActiveFilters = filter.selectedCategory != null || filter.selectedEquipment != null ||
            filter.selectedMode != null || filter.favoritesOnly || filter.query.isNotEmpty()

        if (isGridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.filteredExercises, key = { it.id }) { ex ->
                    ExerciseStudioCard(
                        exercise = ex,
                        isFavorite = ex.id in favSet,
                        onToggleFavorite = { onToggleFavorite(ex.id) },
                        onClick = { onOpenExercise(ex) }
                    )
                }
            }
        } else {
            val grouped = remember(uiState.filteredExercises) {
                uiState.filteredExercises.groupBy { it.category }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Gravl-inspired "Exercises by muscle" anatomical avatar section (when unfiltered)
                if (!hasActiveFilters) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Exercises by muscle",
                                style = MaterialTheme.typography.titleLarge,
                                color = RepColors.TextPrimary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(MUSCLE_SHORTCUTS) { shortcut ->
                                    val count = remember(uiState.catalog.exercises) {
                                        uiState.catalog.filter(query = shortcut.queryKey).size
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = RepColors.Carbon,
                                        border = BorderStroke(1.dp, RepColors.GlassBorder),
                                        modifier = Modifier.clickable { onQueryChange(shortcut.queryKey) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp, 54.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(RepColors.SurfaceElevated),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AnatomicalBodyCanvas(
                                                    regionIntensity = mapOf(shortcut.region to 1f),
                                                    isBackView = shortcut.isBack,
                                                    highlightColor = RepColors.StudioWhite,
                                                    modifier = Modifier.size(38.dp, 48.dp)
                                                )
                                            }
                                            Column {
                                                Text(shortcut.label, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                                                Text("$count moves", style = MaterialTheme.typography.labelSmall, color = RepColors.VoltLime)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.filteredExercises.size} matches",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.KineticCyan
                            )
                            Text(
                                text = "Reset filters",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.VoltLime,
                                modifier = Modifier.clickable { onClearFilters() }
                            )
                        }
                    }
                }

                // Scannable Gravl-style Category Sections & Clean Divider Rows
                grouped.forEach { (category, list) ->
                    item(key = "header_$category") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCategory(category) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RepColors.TextPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = RepColors.VoltLime
                                )
                            }
                            Text(
                                text = "${list.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.TextSecondary
                            )
                        }
                    }

                    items(list, key = { it.id }) { ex ->
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenExercise(ex) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExerciseWebpThumb(
                                    exerciseId = ex.id,
                                    contentDescription = ex.name,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(68.dp, 46.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RepColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ex.displayMuscles.take(2).joinToString(", ")} • ${ex.equipmentType.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RepColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(ex.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (ex.id in favSet) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Save",
                                        tint = if (ex.id in favSet) RepColors.PulseCoral else RepColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = RepColors.Hairline,
                                modifier = Modifier.padding(start = 96.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseStudioCard(
    exercise: Exercise,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExerciseWebpThumb(
                    exerciseId = exercise.id,
                    contentDescription = exercise.name,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .padding(4.dp)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save",
                        tint = if (isFavorite) RepColors.PulseCoral else RepColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = RepColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = exercise.displayMuscles.take(2).joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RepColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
