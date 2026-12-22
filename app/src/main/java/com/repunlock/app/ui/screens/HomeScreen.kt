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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.repunlock.app.ui.components.ExerciseVideoPlayer
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.state.AppUiState
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.WorkoutPlan
import com.repunlock.shared.streak.StreakEngine
import java.time.LocalDate

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onShuffleSmartWorkout: () -> Unit,
    onBrowseCategory: (String) -> Unit,
    onOpenExercise: (Exercise) -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenBuilder: () -> Unit
) {
    val streak = uiState.persisted.streak
    val nextGear = StreakEngine.nextMilestone(streak)
    val todayEpoch = LocalDate.now().toEpochDay()
    val thisWeekDone = streak.activeEpochDays.count { it > todayEpoch - 7 }.coerceIn(0, 5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Midnight),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Gravl-inspired Compact Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RepColors.VoltLime,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "R",
                                style = MaterialTheme.typography.titleMedium,
                                color = RepColors.Obsidian,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "RepUnlock Studio",
                            style = MaterialTheme.typography.titleMedium,
                            color = RepColors.TextPrimary
                        )
                        Text(
                            text = "LVL ${streak.athleteLevel} • ${streak.athleteRankTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                    }
                }

                // Compact Streak & Freeze Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = RepColors.SolarAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${streak.currentStreak}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = RepColors.TextPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = RepColors.KineticCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "${streak.freezeDaysRemaining}",
                                style = MaterialTheme.typography.labelLarge,
                                color = RepColors.KineticCyan
                            )
                        }
                    }
                }
            }
        }

        // Gravl-inspired "This Week" Segmented Progress Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "This Week",
                        style = MaterialTheme.typography.titleLarge,
                        color = RepColors.TextPrimary
                    )
                    Text(
                        text = "$thisWeekDone of 5 completed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepColors.TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 0 until 5) {
                        val filled = i < thisWeekDone
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (filled) RepColors.VoltLime else RepColors.SurfaceElevated)
                        )
                    }
                }
            }
        }

        // Dominant Gravl-inspired Hero "NEXT WORKOUT" Card with Live 3D Backdrop & Recovery/Gear Ring
        uiState.smartDailyPlan?.let { smartPlan ->
            val heroExerciseId = smartPlan.items.firstOrNull()?.exerciseId ?: "bodyweight_squat"
            val targetDay = nextGear?.unlockDay ?: 90
            val ringProgress = (streak.currentStreak.toFloat() / targetDay.toFloat()).coerceIn(0.06f, 1f)

            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = RepColors.Carbon,
                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .clickable { onStartWorkout(smartPlan) }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Live looping 3D athlete showcase as hero background
                        ExerciseVideoPlayer(
                            exerciseId = heroExerciseId,
                            showTapPauseOverlay = false,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Deep midnight navy editorial gradient scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to RepColors.Midnight.copy(alpha = 0.55f),
                                        0.38f to RepColors.Midnight.copy(alpha = 0.25f),
                                        0.68f to RepColors.Midnight.copy(alpha = 0.88f),
                                        1.0f to RepColors.Midnight.copy(alpha = 0.98f)
                                    )
                                )
                        )

                        // Top overlay controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = RepColors.VoltLime
                            ) {
                                Text(
                                    text = "NEXT WORKOUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.Obsidian,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = RepColors.Obsidian.copy(alpha = 0.65f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                IconButton(onClick = onShuffleSmartWorkout) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Shuffle workout",
                                        tint = RepColors.TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Bottom anchored title, gear ring, and Start CTA
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${smartPlan.focusTag.uppercase()} • AI CAMERA READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = RepColors.VoltLime
                            )
                            Text(
                                text = smartPlan.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = RepColors.TextPrimary
                            )
                            Text(
                                text = "${smartPlan.estimatedMinutes} mins • ${smartPlan.items.size} exercises",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.TextSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Embedded Recovery / Gear Milestone Ring (Gravl style)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawArc(
                                                color = RepColors.SurfaceElevated,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = RepColors.Emerald,
                                                startAngle = -90f,
                                                sweepAngle = 360f * ringProgress,
                                                useCenter = false,
                                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Text(
                                            text = "${streak.currentStreak}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.TextPrimary
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = nextGear?.title ?: "All Gear Unlocked",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RepColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Day ${streak.currentStreak} / $targetDay milestone",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.Emerald
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = RepColors.VoltLime
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
            }
        }

        // Gravl-inspired "Feeling like something different?" Quick-Action Tile Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Feeling like something different?",
                    style = MaterialTheme.typography.titleLarge,
                    color = RepColors.TextPrimary
                )

                val hiitPlan = uiState.builtInPrograms.firstOrNull { it.id == "prog_hiit_inferno" }
                val mobilityPlan = uiState.builtInPrograms.firstOrNull { it.id == "prog_mobility_reset" }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        QuickActionSquareTile(
                            title = "AI Pose\nCoach",
                            icon = Icons.Rounded.Bolt,
                            badgeColor = RepColors.Violet,
                            onClick = onOpenAiCoach
                        )
                    }
                    item {
                        QuickActionSquareTile(
                            title = "HIIT\nInferno",
                            icon = Icons.Rounded.DirectionsRun,
                            badgeColor = RepColors.Emerald,
                            onClick = { hiitPlan?.let(onStartWorkout) }
                        )
                    }
                    item {
                        QuickActionSquareTile(
                            title = "Mobility\nReset",
                            icon = Icons.Rounded.SelfImprovement,
                            badgeColor = RepColors.KineticCyan,
                            onClick = { mobilityPlan?.let(onStartWorkout) }
                        )
                    }
                    item {
                        QuickActionSquareTile(
                            title = "Custom\nBuilder",
                            icon = Icons.Rounded.Build,
                            badgeColor = RepColors.SolarAmber,
                            onClick = onOpenBuilder
                        )
                    }
                    item {
                        QuickActionSquareTile(
                            title = "Shuffle\nMix",
                            icon = Icons.Rounded.AutoAwesome,
                            badgeColor = RepColors.PulseCoral,
                            onClick = onShuffleSmartWorkout
                        )
                    }
                }
            }
        }

        // Browse by Category quick chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "158 3D EXERCISES BY FOCUS",
                    style = MaterialTheme.typography.labelSmall,
                    color = RepColors.TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.catalog.categories) { category ->
                        val count = uiState.catalog.exercises.count { it.category == category }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RepColors.Carbon,
                            border = BorderStroke(1.dp, RepColors.GlassBorder),
                            modifier = Modifier.clickable { onBrowseCategory(category) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    Text(category, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                                    Text("$count moves", style = MaterialTheme.typography.labelSmall, color = RepColors.VoltLime)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = RepColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Curated Programs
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
private fun QuickActionSquareTile(
    title: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = Modifier
            .size(112.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = RepColors.TextPrimary,
                maxLines = 2
            )
        }
    }
}

@Composable
fun ProgramDeckCard(
    plan: WorkoutPlan,
    catalog: ExerciseCatalog,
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
