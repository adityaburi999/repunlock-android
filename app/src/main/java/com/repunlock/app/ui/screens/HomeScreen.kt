package com.repunlock.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.WorkoutPlan
import com.repunlock.shared.streak.StreakEngine

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onShuffleSmartWorkout: () -> Unit,
    onBrowseCategory: (String) -> Unit,
    onOpenExercise: (Exercise) -> Unit,
    onOpenAiCoach: () -> Unit
) {
    val streak = uiState.persisted.streak
    val nextGear = StreakEngine.nextMilestone(streak)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Obsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Header + Athlete Level
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REPUNLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.VoltLime
                    )
                    Text(
                        text = "Train Kinetic",
                        style = MaterialTheme.typography.headlineLarge,
                        color = RepColors.TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.GlassBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "LVL ${streak.athleteLevel} • ${streak.athleteRankTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { streak.levelProgress.coerceIn(0.05f, 1f) },
                            color = RepColors.KineticCyan,
                            trackColor = RepColors.SurfaceElevated,
                            modifier = Modifier
                                .width(110.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }

        // Streak + 3 Freeze Shields + Next Gear Unlock Ring
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RepColors.Carbon,
                border = BorderStroke(1.dp, RepColors.GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(RepColors.SolarAmberDim.copy(alpha = 0.45f), RepColors.Carbon)
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = RepColors.SolarAmber,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${streak.currentStreak} DAY STREAK",
                                style = MaterialTheme.typography.headlineMedium,
                                color = RepColors.TextPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repeat(3) { idx ->
                                val active = idx < streak.freezeDaysRemaining
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) RepColors.KineticCyanDim else RepColors.SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) RepColors.KineticCyan.copy(alpha = 0.6f) else RepColors.GlassBorder
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = "Freeze shield",
                                        tint = if (active) RepColors.KineticCyan else RepColors.TextMuted,
                                        modifier = Modifier
                                            .padding(5.dp)
                                            .size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${streak.freezeDaysRemaining}/3 Freeze Shields",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.KineticCyan
                            )
                        }
                        if (nextGear != null) {
                            Text(
                                text = "Next Gear: ${nextGear.title} (Day ${nextGear.unlockDay})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "All Gear Milestones Unlocked!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.VoltLime
                            )
                        }
                    }

                    // Circular Gear Milestone Ring
                    val targetDay = nextGear?.unlockDay ?: 90
                    val pct = (streak.currentStreak.toFloat() / targetDay.toFloat()).coerceIn(0.04f, 1f)
                    Box(
                        modifier = Modifier.size(74.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = RepColors.SurfaceElevated,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = RepColors.SolarAmber,
                                startAngle = -90f,
                                sweepAngle = 360f * pct,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = RepColors.SolarAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${streak.currentStreak}/$targetDay",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Smart Daily Protocol Hero Card
        uiState.smartDailyPlan?.let { smartPlan ->
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.VoltLime.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(RepColors.VoltLimeDim.copy(alpha = 0.42f), RepColors.Carbon)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = RepColors.VoltLime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "DAILY SMART PROTOCOL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.VoltLime
                                )
                            }
                            IconButton(
                                onClick = onShuffleSmartWorkout,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Shuffle protocol",
                                    tint = RepColors.TextSecondary
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = smartPlan.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = RepColors.TextPrimary
                            )
                            Text(
                                text = "${smartPlan.estimatedMinutes} min • ${smartPlan.items.size} 3D Exercises • AI Camera Ready",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.TextSecondary
                            )
                        }

                        // Preview 3D WebP strip
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(smartPlan.items, key = { it.exerciseId }) { target ->
                                val ex = uiState.catalog.getById(target.exerciseId)
                                if (ex != null) {
                                    Column(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable { onOpenExercise(ex) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ExerciseWebpThumb(
                                            exerciseId = ex.id,
                                            contentDescription = ex.name,
                                            cornerRadius = 14.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = ex.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onStartWorkout(smartPlan) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RepColors.VoltLime,
                                    contentColor = RepColors.Obsidian
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Start Workout", fontWeight = FontWeight.ExtraBold)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = RepColors.SurfaceElevated,
                                border = BorderStroke(1.dp, RepColors.KineticCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(52.dp)
                                    .clickable { onOpenAiCoach() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = RepColors.KineticCyan
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "AI Coach",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RepColors.KineticCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Quick Jump
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "EXPLORE 158 3D MOVEMENTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.catalog.categories) { category ->
                        val count = uiState.catalog.exercises.count { it.category == category }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RepColors.SurfaceElevated,
                            border = BorderStroke(1.dp, RepColors.GlassBorder),
                            modifier = Modifier.clickable { onBrowseCategory(category) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RepColors.TextPrimary
                                )
                                Text(
                                    text = "$count exercises",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.VoltLime
                                )
                            }
                        }
                    }
                }
            }
        }

        // Curated Programs Deck
        item {
            Text(
                text = "FEATURED PROGRAMS",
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
}

@Composable
fun ProgramDeckCard(
    plan: WorkoutPlan,
    catalog: com.repunlock.shared.catalog.ExerciseCatalog,
    onStart: () -> Unit
) {
    val accent = runCatching {
        Color(android.graphics.Color.parseColor(plan.accentHex))
    }.getOrElse { RepColors.VoltLime }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStart() }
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
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = plan.focusTag.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${plan.estimatedMinutes} MIN • ${plan.difficultyLabel.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = RepColors.TextPrimary
                )
                Text(
                    text = plan.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RepColors.TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    plan.items.take(4).forEach { target ->
                        val ex = catalog.getById(target.exerciseId)
                        if (ex != null) {
                            ExerciseWebpThumb(
                                exerciseId = ex.id,
                                contentDescription = ex.name,
                                cornerRadius = 10.dp,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = RepColors.Obsidian,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Start",
                            style = MaterialTheme.typography.labelLarge,
                            color = RepColors.Obsidian
                        )
                    }
                }
            }
        }
    }
}
