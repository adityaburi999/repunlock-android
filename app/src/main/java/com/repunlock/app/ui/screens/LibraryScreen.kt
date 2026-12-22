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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.EquipmentType
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Obsidian)
            .padding(top = 12.dp)
    ) {
        // Title + Count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "3D STUDIO VAULT",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.VoltLime
                )
                Text(
                    text = "Exercise Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RepColors.TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = RepColors.Carbon,
                border = BorderStroke(1.dp, RepColors.GlassBorder)
            ) {
                Text(
                    text = "${uiState.filteredExercises.size} / ${uiState.catalog.exercises.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.KineticCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = filter.query,
            onValueChange = onQueryChange,
            placeholder = {
                Text("Search squats, lats, dumbbell, plank...", color = RepColors.TextMuted)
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
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RepColors.Carbon,
                unfocusedContainerColor = RepColors.Carbon,
                focusedBorderColor = RepColors.VoltLime,
                unfocusedBorderColor = RepColors.GlassBorder,
                focusedTextColor = RepColors.TextPrimary,
                unfocusedTextColor = RepColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(8.dp))

        // Category pills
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
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.PulseCoral.copy(alpha = 0.22f),
                        selectedLabelColor = RepColors.PulseCoral,
                        selectedLeadingIconColor = RepColors.PulseCoral
                    )
                )
            }
            items(uiState.catalog.categories) { cat ->
                val selected = filter.selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.VoltLimeDim,
                        selectedLabelColor = RepColors.VoltLime
                    )
                )
            }
        }

        // Equipment + Tracking Mode row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(EquipmentType.entries) { eq ->
                val selected = filter.selectedEquipment == eq.key
                FilterChip(
                    selected = selected,
                    onClick = { onSelectEquipment(eq.key) },
                    label = { Text(eq.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepColors.KineticCyanDim,
                        selectedLabelColor = RepColors.KineticCyan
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
                        selectedContainerColor = RepColors.SolarAmberDim,
                        selectedLabelColor = RepColors.SolarAmber
                    )
                )
            }
        }

        if (filter.selectedCategory != null || filter.selectedEquipment != null ||
            filter.selectedMode != null || filter.favoritesOnly || filter.query.isNotEmpty()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Reset filters",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.KineticCyan,
                    modifier = Modifier.clickable { onClearFilters() }
                )
            }
        }

        // 2-Column 3D Studio Card Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RepColors.Obsidian.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = exercise.equipmentType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.VoltLime,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
