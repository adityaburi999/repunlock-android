package com.repunlock.app.ui.components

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exercise.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = RepColors.TextPrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) RepColors.PulseCoral else RepColors.TextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = RepColors.TextSecondary
                            )
                        }
                    }
                }

                // 3D Looping Studio Video
                Box(modifier = Modifier.fillMaxWidth()) {
                    ExerciseVideoPlayer(
                        exerciseId = exercise.id,
                        playbackSpeed = speed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    // Speed pills overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(RepColors.Obsidian.copy(alpha = 0.78f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0.5f, 1.0f, 1.5f).forEach { spd ->
                            val selected = speed == spd
                            Text(
                                text = "${spd}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) RepColors.Obsidian else RepColors.TextPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) RepColors.VoltLime else Color.Transparent)
                                    .clickable { speed = spd }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Metadata badges
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioPill(
                        label = exercise.equipmentType.label,
                        accent = RepColors.VoltLime
                    )
                    StudioPill(
                        label = exercise.difficultyTier.label,
                        accent = RepColors.SolarAmber
                    )
                    StudioPill(
                        label = exercise.formattedCameraPreset,
                        accent = RepColors.KineticCyan
                    )
                    StudioPill(
                        label = exercise.camera_tracking_spec.mode.displayName,
                        accent = RepColors.Emerald
                    )
                }

                // Target Muscles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TARGET MUSCLES",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        exercise.displayMuscles.forEachIndexed { index, m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (index == 0) RepColors.VoltLimeDim else RepColors.SurfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (index == 0) RepColors.VoltLime.copy(alpha = 0.5f) else RepColors.GlassBorder
                                )
                            ) {
                                Text(
                                    text = m,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (index == 0) RepColors.VoltLime else RepColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Tempo Rhythm Card
                val tempo = exercise.pose_params.tempo
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RepColors.SurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = RepColors.KineticCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "TEMPO CADENCE (${String.format("%.1f", tempo.totalRepSeconds)}s / REP)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.KineticCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TempoCell("ECC", "${tempo.eccentric}s", RepColors.KineticCyan, Modifier.weight(1f))
                            TempoCell("HOLD", "${tempo.hold}s", RepColors.SolarAmber, Modifier.weight(1f))
                            TempoCell("CON", "${tempo.concentric}s", RepColors.VoltLime, Modifier.weight(1f))
                            TempoCell("REST", "${tempo.rest}s", RepColors.TextSecondary, Modifier.weight(1f))
                        }
                    }
                }

                // AI Camera Tracking Spec Card
                val spec = exercise.camera_tracking_spec
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RepColors.SurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = RepColors.VoltLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AI POSE TRACKING SPEC",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.VoltLime
                            )
                        }
                        Text(
                            text = "Tracked Joints: ${spec.joints.joinToString(" → ") { it.replaceFirstChar { c -> c.uppercase() } }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RepColors.TextPrimary
                        )
                        Text(
                            text = "Thresholds: Down ${spec.down_deg.toInt()}° • Up ${spec.up_deg.toInt()}° • Hysteresis ±${spec.hysteresis_deg.toInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary
                        )
                    }
                }

                // Form Cues
                if (exercise.form_cues.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "BIOMECHANIC FORM CUES",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary
                        )
                        exercise.form_cues.forEachIndexed { idx, cue ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(RepColors.VoltLimeDim)
                                        .border(1.dp, RepColors.VoltLime.copy(alpha = 0.45f), CircleShape),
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RepColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Action Bar
            Surface(
                color = RepColors.Obsidian,
                tonalElevation = 8.dp,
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
                        Text(
                            text = "Launch AI Rep Counter",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPill(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = RepColors.SurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TempoCell(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(RepColors.Carbon)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = RepColors.TextMuted)
        Spacer(Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
    }
}
