package com.repunlock.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repunlock.app.ui.components.AnatomicalBodyCanvas
import com.repunlock.app.ui.components.BodyRegion
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.EquipmentType
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.GearSku
import com.repunlock.shared.model.UserPreferences
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    uiState: AppUiState,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit
) {
    val streak = uiState.persisted.streak
    val history = uiState.persisted.sessionHistory
    val prefs = uiState.persisted.preferences
    val todayEpoch = LocalDate.now().toEpochDay()
    val activeSet = streak.activeEpochDays.toSet()
    val frozenSet = streak.frozenEpochDays.toSet()

    var showBackBody by remember { mutableStateOf(false) }

    // Compute muscle activation map from completed sessions for Fitbod-inspired Body Heatmap
    val muscleCounts = history
        .flatMap { it.musclesTrained }
        .groupingBy { it }
        .eachCount()

    val regionHeatmap = remember(history) {
        val raw = mutableMapOf<BodyRegion, Int>()
        history.forEach { sess ->
            val mapped = BodyRegion.mapMuscleKeys(sess.musclesTrained)
            mapped.keys.forEach { r ->
                raw[r] = (raw[r] ?: 0) + 1
            }
        }
        val maxVal = (raw.values.maxOrNull() ?: 1).coerceAtLeast(1)
        raw.mapValues { (_, count) -> (count.toFloat() / maxVal.toFloat()).coerceIn(0.35f, 1f) }
    }

    val trainedGroupsCount = regionHeatmap.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Midnight),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Fitbod-inspired Dual Symmetric Top KPIs + Full-Body Anatomical Muscle Heatmap
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${streak.currentStreak}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                            color = RepColors.TextPrimary
                        )
                        Text(
                            text = "DAY ACTIVE\nSTREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$trainedGroupsCount",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                            color = RepColors.PulseCoral
                        )
                        Text(
                            text = "MUSCLE GROUPS\nACTIVATED",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnatomicalBodyCanvas(
                        regionIntensity = regionHeatmap,
                        isBackView = showBackBody,
                        highlightColor = RepColors.PulseCoral,
                        warmColor = RepColors.MuscleWarm,
                        modifier = Modifier.size(220.dp, 300.dp)
                    )

                    // Floating bottom-left Rotate Front/Back button (Fitbod style!)
                    Surface(
                        shape = CircleShape,
                        color = RepColors.SurfaceElevated,
                        border = BorderStroke(1.dp, RepColors.GlassBorder),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, bottom = 6.dp)
                            .size(46.dp)
                            .clickable { showBackBody = !showBackBody }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FlipCameraAndroid,
                                contentDescription = "Rotate front or back",
                                tint = RepColors.TextPrimary
                            )
                        }
                    }

                    Text(
                        text = if (showBackBody) "POSTERIOR VIEW" else "ANTERIOR VIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.TextMuted,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 8.dp)
                    )
                }
            }
        }

        // Compact Volume Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("WORKOUTS", "${streak.totalWorkoutsCompleted}", RepColors.VoltLime, Modifier.weight(1f))
                StatTile("TOTAL REPS", "${streak.totalRepsCompleted}", RepColors.KineticCyan, Modifier.weight(1f))
                StatTile("ACTIVE MIN", "${streak.totalActiveSeconds / 60}", RepColors.SolarAmber, Modifier.weight(1f))
            }
        }

        // 70-Day Consistency Heatmap
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RepColors.Carbon,
                border = BorderStroke(1.dp, RepColors.GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "70-DAY CONSISTENCY",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = RepColors.KineticCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${streak.freezeDaysRemaining} Freeze Shields",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.KineticCyan
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (week in 9 downTo 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (dayInWeek in 6 downTo 0) {
                                    val dayOffset = week * 7 + dayInWeek
                                    val epoch = todayEpoch - dayOffset
                                    val color = when {
                                        epoch in activeSet -> RepColors.VoltLime
                                        epoch in frozenSet -> RepColors.KineticCyan
                                        else -> RepColors.SurfaceElevated
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(color)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gear Milestone Vault (Day 14, Day 30, Day 90)
        item {
            Text(
                text = "MILESTONE GEAR UNLOCKS",
                style = MaterialTheme.typography.labelSmall,
                color = RepColors.TextSecondary
            )
        }

        items(GearSku.entries) { gear ->
            val unlocked = streak.isGearUnlocked(gear)
            val progress = (streak.currentStreak.toFloat() / gear.unlockDay.toFloat()).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RepColors.Carbon,
                border = BorderStroke(
                    1.dp,
                    if (unlocked) RepColors.VoltLime.copy(alpha = 0.6f) else RepColors.GlassBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (unlocked) RepColors.VoltLimeDim else RepColors.SurfaceElevated,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (unlocked) RepColors.VoltLime else RepColors.TextMuted
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = gear.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = RepColors.TextPrimary
                            )
                            Text(
                                text = if (unlocked) "UNLOCKED" else "DAY ${gear.unlockDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) RepColors.VoltLime else RepColors.SolarAmber
                            )
                        }
                        Text(
                            text = gear.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RepColors.TextSecondary
                        )
                        LinearProgressIndicator(
                            progress = { if (unlocked) 1f else progress.coerceAtLeast(0.03f) },
                            color = if (unlocked) RepColors.VoltLime else RepColors.SolarAmber,
                            trackColor = RepColors.SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }

        // Top Muscles Trained Bars
        val topMuscles = muscleCounts.entries.sortedByDescending { it.value }.take(6)
        if (topMuscles.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "MUSCLE FOCUS BREAKDOWN",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.PulseCoral
                        )
                        val maxCount = (topMuscles.firstOrNull()?.value ?: 1).coerceAtLeast(1)
                        topMuscles.forEach { (muscle, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = Exercise.formatMuscleName(muscle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RepColors.TextPrimary
                                    )
                                    Text(
                                        text = "$count sessions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RepColors.PulseCoral
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / maxCount.toFloat() },
                                    color = RepColors.PulseCoral,
                                    trackColor = RepColors.SurfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent History
        if (history.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT SESSIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.TextSecondary
                )
            }
            items(history.take(10), key = { it.id }) { sess ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sess.workoutTitle, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                            Text(
                                text = "${sess.totalReps} reps • ${sess.totalSets} sets • ${sess.durationSeconds / 60}m ${sess.durationSeconds % 60}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.TextSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (sess.spotCheckPassed) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = RepColors.Emerald, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${sess.averageQualityPercent}% ROM",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.VoltLime
                            )
                        }
                    }
                }
            }
        }

        // Settings
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RepColors.Carbon,
                border = BorderStroke(1.dp, RepColors.GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "COACH & GEAR SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Voice Coach & Audio Cues", style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                            Text("Speaks reps, tempo & rest countdowns", style = MaterialTheme.typography.bodyMedium, color = RepColors.TextSecondary)
                        }
                        Switch(
                            checked = prefs.voiceCoachEnabled,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(voiceCoachEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = RepColors.Obsidian, checkedTrackColor = RepColors.VoltLime)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Haptic Rep Feedback", style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                            Text("Tactile pulse on rep completion", style = MaterialTheme.typography.bodyMedium, color = RepColors.TextSecondary)
                        }
                        Switch(
                            checked = prefs.hapticsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdatePreferences { it.copy(hapticsEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = RepColors.Obsidian, checkedTrackColor = RepColors.VoltLime)
                        )
                    }

                    Text(
                        text = "MY AVAILABLE EQUIPMENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquipmentType.entries.forEach { eq ->
                            val owned = eq.key in prefs.ownedEquipment
                            FilterChip(
                                selected = owned,
                                onClick = {
                                    onUpdatePreferences { prev ->
                                        val next = prev.ownedEquipment.toMutableSet()
                                        if (owned && next.size > 1) next.remove(eq.key) else next.add(eq.key)
                                        prev.copy(ownedEquipment = next.toList())
                                    }
                                },
                                label = { Text(eq.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RepColors.VoltLimeDim,
                                    selectedLabelColor = RepColors.VoltLime
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = RepColors.TextMuted)
            Text(value, style = MaterialTheme.typography.headlineLarge, color = accent, fontWeight = FontWeight.Black)
        }
    }
}
