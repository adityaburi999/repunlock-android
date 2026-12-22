package com.repunlock.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.Exercise

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioExerciseSheet(
    exercise: Exercise,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onLaunchAiCoach: (Exercise) -> Unit,
    onStartSingleWorkout: (Exercise) -> Unit,
    onAddToBuilder: ((Exercise) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var speed by remember(exercise.id) { mutableFloatStateOf(1.0f) }
    var selectedTab by remember(exercise.id) { mutableIntStateOf(0) } // 0: Instructions, 1: Target, 2: AI Spec

    val muscleRegions = remember(exercise.id) {
        BodyRegion.mapMuscleKeys(exercise.primary_muscles)
    }
    val defaultBackView = remember(exercise.id) {
        muscleRegions.keys.any {
            it == BodyRegion.LATS || it == BodyRegion.TRAPS || it == BodyRegion.GLUTES ||
                it == BodyRegion.HAMSTRINGS || it == BodyRegion.LOWER_BACK || it == BodyRegion.TRICEPS
        } && muscleRegions.keys.none { it == BodyRegion.CHEST || it == BodyRegion.ABS || it == BodyRegion.QUADS }
    }
    var showBackBody by remember(exercise.id) { mutableStateOf(defaultBackView) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = RepColors.Carbon,
        contentColor = RepColors.TextPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Reference-inspired edge-to-edge 3D Media Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .background(RepColors.StudioWhite)
                ) {
                    ExerciseVideoPlayer(
                        exerciseId = exercise.id,
                        playbackSpeed = speed,
                        modifier = Modifier.matchParentSize()
                    )

                    // Top-left back/close icon (Fitbod style)
                    Surface(
                        shape = CircleShape,
                        color = RepColors.Obsidian.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                            .size(40.dp)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = RepColors.PulseCoral
                            )
                        }
                    }

                    // Top-right favorite heart
                    Surface(
                        shape = CircleShape,
                        color = RepColors.Obsidian.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(40.dp)
                    ) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) RepColors.PulseCoral else RepColors.TextPrimary
                            )
                        }
                    }

                    // Bottom-left camera angle preview badge
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RepColors.Obsidian.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = exercise.formattedCameraPreset,
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Bottom-right playback speed pill (Fitbod style)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RepColors.Obsidian.copy(alpha = 0.80f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .clickable {
                                speed = when (speed) {
                                    1.0f -> 0.5f
                                    0.5f -> 1.5f
                                    else -> 1.0f
                                }
                            }
                    ) {
                        Text(
                            text = "${speed} x",
                            style = MaterialTheme.typography.labelLarge,
                            color = RepColors.VoltLime,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Lower Detail Sheet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${exercise.category.uppercase()} • ${exercise.difficultyTier.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Black
                            ),
                            color = RepColors.TextPrimary
                        )
                    }

                    // Fitbod-style 3-Option Segmented Pill Control
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RepColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Instructions", "Target", "AI Spec").forEachIndexed { idx, title ->
                                val active = selectedTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) RepColors.PillActive else Color.Transparent)
                                        .clickable { selectedTab = idx }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) RepColors.TextPrimary else RepColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            // Instructions + Tempo
                            val tempo = exercise.pose_params.tempo
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = RepColors.Midnight,
                                border = BorderStroke(1.dp, RepColors.GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TempoPill("ECC", "${tempo.eccentric}s", RepColors.KineticCyan, Modifier.weight(1f))
                                    TempoPill("HOLD", "${tempo.hold}s", RepColors.SolarAmber, Modifier.weight(1f))
                                    TempoPill("CON", "${tempo.concentric}s", RepColors.VoltLime, Modifier.weight(1f))
                                    TempoPill("REST", "${tempo.rest}s", RepColors.TextSecondary, Modifier.weight(1f))
                                }
                            }

                            exercise.form_cues.forEachIndexed { idx, cue ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(RepColors.VoltLimeDim)
                                            .border(1.dp, RepColors.VoltLime.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.VoltLime
                                        )
                                    }
                                    Text(
                                        text = cue,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = RepColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        1 -> {
                            // Target Muscle Anatomical Map + Chips
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(RepColors.Midnight)
                                    .border(1.dp, RepColors.GlassBorder, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                AnatomicalBodyCanvas(
                                    regionIntensity = muscleRegions,
                                    isBackView = showBackBody,
                                    highlightColor = RepColors.PulseCoral,
                                    modifier = Modifier
                                        .size(160.dp, 210.dp)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = RepColors.SurfaceElevated,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .size(36.dp)
                                        .clickable { showBackBody = !showBackBody }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.FlipCameraAndroid,
                                            contentDescription = "Flip body",
                                            tint = RepColors.TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (showBackBody) "POSTERIOR" else "ANTERIOR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.TextMuted,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                exercise.displayMuscles.forEachIndexed { i, m ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (i == 0) RepColors.PulseCoralDim else RepColors.SurfaceElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (i == 0) RepColors.PulseCoral.copy(alpha = 0.6f) else RepColors.GlassBorder
                                        )
                                    ) {
                                        Text(
                                            text = m,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (i == 0) RepColors.PulseCoral else RepColors.TextPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            // AI Spec & Equipment
                            val spec = exercise.camera_tracking_spec
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = RepColors.Midnight,
                                border = BorderStroke(1.dp, RepColors.GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = RepColors.VoltLime)
                                        Text(
                                            text = spec.mode.displayName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.VoltLime
                                        )
                                    }
                                    Text(
                                        text = "Equipment Required: ${exercise.equipmentType.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RepColors.TextPrimary
                                    )
                                    Text(
                                        text = "Joint Triad: ${spec.joints.joinToString(" → ") { it.replaceFirstChar { c -> c.uppercase() } }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RepColors.KineticCyan
                                    )
                                    Text(
                                        text = "Thresholds: Down ${spec.down_deg.toInt()}° • Up ${spec.up_deg.toInt()}° • Hysteresis ±${spec.hysteresis_deg.toInt()}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RepColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom CTA Bar
            Surface(
                color = RepColors.Obsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, RepColors.GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onAddToBuilder != null) {
                        OutlinedButton(
                            onClick = { onAddToBuilder(exercise) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = RepColors.KineticCyan)
                            Spacer(Modifier.width(4.dp))
                            Text("Queue", color = RepColors.KineticCyan)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onStartSingleWorkout(exercise) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = RepColors.TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("Quick Set", color = RepColors.TextPrimary)
                        }
                    }

                    Button(
                        onClick = { onLaunchAiCoach(exercise) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RepColors.VoltLime,
                            contentColor = RepColors.Obsidian
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Launch AI Rep Counter", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TempoPill(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RepColors.SurfaceElevated)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = RepColors.TextMuted)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
    }
}
