package com.repunlock.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.repunlock.app.coach.PoseLandmarkerHelper
import com.repunlock.app.coach.VoiceCoach
import com.repunlock.app.ui.components.ExerciseVideoPlayer
import com.repunlock.app.ui.components.ExerciseWebpThumb
import com.repunlock.app.ui.components.PoseOverlayCanvas
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.catalog.ExerciseCatalog
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.model.WorkoutPlan
import com.repunlock.shared.tracking.PosePoint
import com.repunlock.shared.tracking.RepCounterEngine
import com.repunlock.shared.tracking.RepTrackingSnapshot
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private enum class PlayerStage {
    COUNTDOWN,
    ACTIVE_SET,
    REST_TIMER,
    COMPLETED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlayerScreen(
    plan: WorkoutPlan,
    catalog: ExerciseCatalog,
    voiceCoach: VoiceCoach,
    initialCountdownSeconds: Int,
    onCompleteSession: (
        durationSeconds: Int,
        totalReps: Int,
        totalSets: Int,
        avgQualityPercent: Int,
        usedAiCamera: Boolean,
        spotCheckPassed: Boolean
    ) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var stage by remember { mutableStateOf(PlayerStage.COUNTDOWN) }
    var countdown by remember { mutableIntStateOf(initialCountdownSeconds.coerceAtLeast(3)) }
    var exerciseIdx by remember { mutableIntStateOf(0) }
    var currentSet by remember { mutableIntStateOf(1) }
    var restSecondsRemaining by remember { mutableIntStateOf(0) }
    var isTimerPaused by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var accumulatedReps by remember { mutableIntStateOf(0) }
    var completedSetsCount by remember { mutableIntStateOf(0) }
    var manualRepsThisSet by remember { mutableIntStateOf(0) }
    var holdSecondsThisSet by remember { mutableIntStateOf(0) }
    var qualitySamples by remember { mutableStateOf<List<Int>>(emptyList()) }
    var usedAiCameraEver by remember { mutableStateOf(false) }
    var anySpotCheckPassed by remember { mutableStateOf(false) }

    var aiCameraEnabled by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            aiCameraEnabled = true
            usedAiCameraEver = true
        }
    }

    val currentTarget = plan.items.getOrNull(exerciseIdx)
    val currentExercise = currentTarget?.let { catalog.getById(it.exerciseId) }
    val isHoldExercise = currentExercise?.camera_tracking_spec?.mode == TrackingMode.ISOMETRIC_HOLD

    val engine = remember(currentExercise?.id, exerciseIdx, currentSet) {
        currentExercise?.let { RepCounterEngine(it, targetRepsForSpotCheck = currentTarget.targetReps) }
    }
    var aiSnapshot by remember(exerciseIdx, currentSet) { mutableStateOf(RepTrackingSnapshot()) }
    var landmarks by remember(exerciseIdx, currentSet) { mutableStateOf<List<PosePoint>>(emptyList()) }
    var camFrameW by remember { mutableIntStateOf(480) }
    var camFrameH by remember { mutableIntStateOf(640) }
    var lastSpokenAiRep by remember(exerciseIdx, currentSet) { mutableIntStateOf(0) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseHelper = remember(aiCameraEnabled, currentExercise?.id, exerciseIdx, currentSet) {
        if (!aiCameraEnabled || engine == null) null
        else PoseLandmarkerHelper(
            context = context,
            onResult = { output ->
                val snap = engine.processFrame(output.landmarks, output.timestampMs)
                landmarks = output.landmarks
                camFrameW = output.imageWidth
                camFrameH = output.imageHeight
                aiSnapshot = snap
            },
            onError = {}
        )
    }

    DisposableEffect(poseHelper) {
        onDispose { poseHelper?.close() }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    fun finishCurrentSet(repsDone: Int, quality: Int) {
        accumulatedReps += repsDone.coerceAtLeast(1)
        completedSetsCount += 1
        qualitySamples = qualitySamples + quality
        if (aiSnapshot.spotCheckPassed) anySpotCheckPassed = true

        val target = currentTarget ?: return
        if (currentSet < target.sets) {
            currentSet += 1
            manualRepsThisSet = 0
            holdSecondsThisSet = 0
            restSecondsRemaining = target.restSeconds.coerceAtLeast(10)
            stage = PlayerStage.REST_TIMER
            voiceCoach.playCountdownBeep(finalGo = false)
            voiceCoach.speak("Set complete. Rest ${restSecondsRemaining} seconds.")
        } else if (exerciseIdx < plan.items.lastIndex) {
            exerciseIdx += 1
            currentSet = 1
            manualRepsThisSet = 0
            holdSecondsThisSet = 0
            restSecondsRemaining = target.restSeconds.coerceAtLeast(15)
            stage = PlayerStage.REST_TIMER
            val nextEx = catalog.getById(plan.items[exerciseIdx].exerciseId)
            voiceCoach.playCountdownBeep(finalGo = false)
            voiceCoach.speak("Rest. Up next: ${nextEx?.name ?: "Next exercise"}")
        } else {
            stage = PlayerStage.COMPLETED
            voiceCoach.playSuccessFanfare()
            voiceCoach.speak("Workout complete! Incredible effort!")
            val avgQ = if (qualitySamples.isEmpty()) 96 else qualitySamples.average().toInt()
            onCompleteSession(
                elapsedSeconds.coerceAtLeast(30),
                accumulatedReps,
                completedSetsCount,
                avgQ,
                usedAiCameraEver,
                anySpotCheckPassed
            )
        }
    }

    // Master workout timer & countdown loop
    LaunchedEffect(stage, isTimerPaused) {
        when (stage) {
            PlayerStage.COUNTDOWN -> {
                while (countdown > 0) {
                    voiceCoach.playCountdownBeep(finalGo = false)
                    voiceCoach.speak("$countdown")
                    delay(1000L)
                    countdown -= 1
                }
                voiceCoach.playCountdownBeep(finalGo = true)
                voiceCoach.speak("Go! ${currentExercise?.name ?: ""}")
                stage = PlayerStage.ACTIVE_SET
            }
            PlayerStage.ACTIVE_SET -> {
                while (stage == PlayerStage.ACTIVE_SET) {
                    delay(1000L)
                    if (!isTimerPaused) {
                        elapsedSeconds += 1
                        if (isHoldExercise && !aiCameraEnabled) {
                            holdSecondsThisSet += 1
                            val goal = currentTarget?.targetHoldSeconds ?: 30
                            if (holdSecondsThisSet >= goal) {
                                finishCurrentSet(repsDone = goal, quality = 98)
                            }
                        }
                    }
                }
            }
            PlayerStage.REST_TIMER -> {
                while (stage == PlayerStage.REST_TIMER && restSecondsRemaining > 0) {
                    delay(1000L)
                    if (!isTimerPaused) {
                        elapsedSeconds += 1
                        restSecondsRemaining -= 1
                        if (restSecondsRemaining in 1..3) {
                            voiceCoach.playCountdownBeep(finalGo = false)
                        }
                    }
                }
                if (restSecondsRemaining <= 0) {
                    voiceCoach.playCountdownBeep(finalGo = true)
                    voiceCoach.speak("Go! ${currentExercise?.name ?: ""}")
                    stage = PlayerStage.ACTIVE_SET
                }
            }
            PlayerStage.COMPLETED -> Unit
        }
    }

    // Monitor AI Rep Counter auto-advance
    LaunchedEffect(aiSnapshot.repsCompleted, aiSnapshot.holdSeconds, aiCameraEnabled, stage) {
        if (!aiCameraEnabled || stage != PlayerStage.ACTIVE_SET || currentTarget == null) return@LaunchedEffect
        if (isHoldExercise) {
            if (aiSnapshot.holdSeconds >= currentTarget.targetHoldSeconds) {
                finishCurrentSet(currentTarget.targetHoldSeconds, aiSnapshot.averageQualityPercent)
            }
        } else {
            if (aiSnapshot.repsCompleted > lastSpokenAiRep) {
                lastSpokenAiRep = aiSnapshot.repsCompleted
                voiceCoach.playRepChime()
                voiceCoach.speak("${aiSnapshot.repsCompleted}")
            }
            if (aiSnapshot.repsCompleted >= currentTarget.targetReps) {
                delay(450L)
                finishCurrentSet(aiSnapshot.repsCompleted, aiSnapshot.averageQualityPercent)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Obsidian)
            .navigationBarsPadding()
    ) {
        when (stage) {
            PlayerStage.COUNTDOWN -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "GET READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = RepColors.KineticCyan
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "$countdown",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 86.sp),
                        color = RepColors.VoltLime
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = currentExercise?.name ?: plan.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = RepColors.TextPrimary
                    )
                }
            }

            PlayerStage.ACTIVE_SET -> {
                if (currentExercise != null && currentTarget != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // SHRED-inspired Top Edge-to-Edge Media Viewport (44% height)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.45f)
                                .background(RepColors.StudioWhite)
                        ) {
                            if (aiCameraEnabled && hasCameraPermission && poseHelper != null) {
                                val previewView = remember {
                                    PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                                }
                                LaunchedEffect(aiCameraEnabled, exerciseIdx, currentSet) {
                                    val future = ProcessCameraProvider.getInstance(context)
                                    future.addListener({
                                        runCatching {
                                            val provider = future.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val analysis = ImageAnalysis.Builder()
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()
                                                .also {
                                                    it.setAnalyzer(analysisExecutor) { proxy ->
                                                        poseHelper.analyzeImageProxy(proxy)
                                                    }
                                                }
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                                preview,
                                                analysis
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(context))
                                }

                                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                                PoseOverlayCanvas(
                                    landmarks = landmarks,
                                    imageWidth = camFrameW,
                                    imageHeight = camFrameH,
                                    trackedJoints = aiSnapshot.trackedJointIndices,
                                    romProgress = aiSnapshot.romProgress,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 12.dp, bottom = 36.dp)
                                        .width(116.dp)
                                        .aspectRatio(16f / 9f)
                                ) {
                                    ExerciseVideoPlayer(
                                        exerciseId = currentExercise.id,
                                        showTapPauseOverlay = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                ExerciseVideoPlayer(
                                    exerciseId = currentExercise.id,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Gradient scrim for crisp HUD text over video
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to RepColors.Obsidian.copy(alpha = 0.65f),
                                            0.4f to Color.Transparent,
                                            0.8f to RepColors.Obsidian.copy(alpha = 0.72f),
                                            1.0f to RepColors.Obsidian.copy(alpha = 0.92f)
                                        )
                                    )
                            )

                            // Top Bar Overlays (Pause/Timer left, AI Cam + Close right)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = RepColors.Obsidian.copy(alpha = 0.78f),
                                    modifier = Modifier.clickable { isTimerPaused = !isTimerPaused }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isTimerPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = "Pause",
                                            tint = RepColors.TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RepColors.TextPrimary
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (aiCameraEnabled) RepColors.VoltLime else RepColors.Obsidian.copy(alpha = 0.78f),
                                        modifier = Modifier.clickable {
                                            if (!aiCameraEnabled) {
                                                if (hasCameraPermission) {
                                                    aiCameraEnabled = true
                                                    usedAiCameraEver = true
                                                } else {
                                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            } else {
                                                aiCameraEnabled = false
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (aiCameraEnabled) Icons.Rounded.VideocamOff else Icons.Rounded.CameraAlt,
                                                contentDescription = "AI Camera",
                                                tint = if (aiCameraEnabled) RepColors.Obsidian else RepColors.KineticCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (aiCameraEnabled) "AI ON" else "AI CAM",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (aiCameraEnabled) RepColors.Obsidian else RepColors.KineticCyan
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = RepColors.Obsidian.copy(alpha = 0.78f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        IconButton(onClick = onExit) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Exit", tint = RepColors.TextPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // Centered CURRENT badge + Exercise Title + Volt-Lime underline (SHRED style)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(top = 26.dp, start = 20.dp, end = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = RepColors.SolarAmber.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "CURRENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RepColors.SolarAmber,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = currentExercise.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = RepColors.TextPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(RepColors.VoltLime)
                                )
                            }
                        }

                        // Lower True-OLED Black Focus Zone (SHRED style)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.55f)
                                .background(RepColors.Obsidian)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Overlapping Floating Coach Tip Card (bridges video and control deck!)
                                val spec = currentExercise.camera_tracking_spec
                                val minDeg = min(spec.down_deg, spec.up_deg).toInt()
                                val maxDeg = max(spec.down_deg, spec.up_deg).toInt()
                                val coachText = if (aiCameraEnabled) {
                                    aiSnapshot.coachingCue
                                } else {
                                    currentExercise.form_cues.firstOrNull() ?: "Control tempo & breathe steadily."
                                }

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = RepColors.Carbon,
                                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                                    tonalElevation = 10.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .offset(y = (-24).dp)
                                        .zIndex(2f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (aiCameraEnabled) "LIVE AI COACH" else "TIP FROM REPUNLOCK COACH",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.Violet
                                        )
                                        Text(
                                            text = coachText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RepColors.TextPrimary,
                                            maxLines = 2
                                        )
                                        HorizontalDivider(color = RepColors.Hairline)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "TARGET RANGE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RepColors.TextSecondary
                                            )
                                            Text(
                                                text = if (isHoldExercise) "${currentTarget.targetHoldSeconds}s • ${minDeg}°–${maxDeg}°" else "${currentTarget.targetReps} reps • ${minDeg}°–${maxDeg}°",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = RepColors.SolarAmber
                                            )
                                        }
                                    }
                                }

                                // Oversized Circular Rep Ring flanked by +1 Rep & Volt-Lime Complete FAB (SHRED layout!)
                                val goalCount = if (isHoldExercise) currentTarget.targetHoldSeconds.coerceAtLeast(1) else currentTarget.targetReps.coerceAtLeast(1)
                                val currentCount = when {
                                    aiCameraEnabled && isHoldExercise -> aiSnapshot.holdSeconds.toInt()
                                    aiCameraEnabled -> aiSnapshot.repsCompleted
                                    isHoldExercise -> holdSecondsThisSet
                                    else -> manualRepsThisSet
                                }
                                val ringProgress = if (aiCameraEnabled && !isHoldExercise && currentCount == 0) {
                                    aiSnapshot.romProgress
                                } else {
                                    (currentCount.toFloat() / goalCount.toFloat()).coerceIn(0.04f, 1f)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left Secondary Action (+1 Rep or AI Toggle)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = RepColors.Carbon,
                                            border = BorderStroke(1.dp, RepColors.GlassBorder),
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clickable {
                                                    if (!aiCameraEnabled && !isHoldExercise) {
                                                        manualRepsThisSet += 1
                                                        voiceCoach.playRepChime()
                                                    } else {
                                                        aiCameraEnabled = !aiCameraEnabled
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (!aiCameraEnabled && !isHoldExercise) Icons.Rounded.Add else Icons.Rounded.CameraAlt,
                                                    contentDescription = "Add Rep",
                                                    tint = RepColors.KineticCyan,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (!aiCameraEnabled && !isHoldExercise) "+1 Rep" else "Toggle AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.TextSecondary
                                        )
                                    }

                                    // Center Oversized Circular Rep Ring
                                    Box(
                                        modifier = Modifier.size(144.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawArc(
                                                color = RepColors.SurfaceElevated,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = RepColors.VoltLime,
                                                startAngle = -90f,
                                                sweepAngle = 360f * ringProgress,
                                                useCenter = false,
                                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            val displayNum = when {
                                                aiCameraEnabled || manualRepsThisSet > 0 || isHoldExercise -> currentCount
                                                else -> currentTarget.targetReps
                                            }
                                            Text(
                                                text = "$displayNum",
                                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                                                color = RepColors.TextPrimary
                                            )
                                            Text(
                                                text = if (isHoldExercise) "sec / ${currentTarget.targetHoldSeconds}s" else "reps",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = RepColors.TextSecondary
                                            )
                                        }
                                    }

                                    // Right Primary Volt-Lime Checkmark Complete FAB
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = RepColors.VoltLime,
                                            modifier = Modifier
                                                .size(62.dp)
                                                .clickable {
                                                    val done = when {
                                                        aiCameraEnabled && isHoldExercise -> aiSnapshot.holdSeconds.toInt().coerceAtLeast(currentTarget.targetHoldSeconds)
                                                        aiCameraEnabled -> aiSnapshot.repsCompleted.coerceAtLeast(currentTarget.targetReps)
                                                        isHoldExercise -> holdSecondsThisSet.coerceAtLeast(currentTarget.targetHoldSeconds)
                                                        else -> manualRepsThisSet.takeIf { it > 0 } ?: currentTarget.targetReps
                                                    }
                                                    finishCurrentSet(done, if (aiCameraEnabled) aiSnapshot.averageQualityPercent else 96)
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Complete Set",
                                                    tint = RepColors.Obsidian,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Next",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.TextPrimary
                                        )
                                    }
                                }

                                // Pinned Bottom Round/Set Bar + Queue Drawer (SHRED style)
                                Surface(
                                    color = RepColors.Carbon,
                                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.clickable {
                                                if (exerciseIdx > 0) {
                                                    exerciseIdx -= 1
                                                    currentSet = 1
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = "Previous",
                                                tint = RepColors.TextSecondary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Set $currentSet ",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = RepColors.TextPrimary
                                            )
                                            Text(
                                                text = "of ${currentTarget.sets} • Move ${exerciseIdx + 1}/${plan.items.size}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = RepColors.VoltLime
                                            )
                                        }

                                        Surface(
                                            shape = CircleShape,
                                            color = RepColors.SurfaceElevated,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clickable { showQueueSheet = true }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Menu,
                                                    contentDescription = "Workout Queue",
                                                    tint = RepColors.TextPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PlayerStage.REST_TIMER -> {
                val totalRest = (currentTarget?.restSeconds ?: 40).coerceAtLeast(10)
                val pct = (restSecondsRemaining.toFloat() / totalRest.toFloat()).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = onExit) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit", tint = RepColors.TextSecondary)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RECOVERY WINDOW", style = MaterialTheme.typography.labelSmall, color = RepColors.KineticCyan)
                        Spacer(Modifier.height(16.dp))
                        Box(modifier = Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = RepColors.SurfaceElevated,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = RepColors.KineticCyan,
                                    startAngle = -90f,
                                    sweepAngle = 360f * pct,
                                    useCenter = false,
                                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${restSecondsRemaining}s",
                                style = MaterialTheme.typography.displayLarge,
                                color = RepColors.TextPrimary
                            )
                        }
                    }

                    if (currentExercise != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = RepColors.Carbon,
                            border = BorderStroke(1.dp, RepColors.GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExerciseWebpThumb(
                                    exerciseId = currentExercise.id,
                                    contentDescription = currentExercise.name,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.size(84.dp, 56.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("UP NEXT • SET $currentSet/${currentTarget?.sets ?: 3}", style = MaterialTheme.typography.labelSmall, color = RepColors.VoltLime)
                                    Text(currentExercise.name, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { restSecondsRemaining += 15 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("+15s", color = RepColors.KineticCyan)
                        }
                        Button(
                            onClick = {
                                restSecondsRemaining = 0
                                stage = PlayerStage.ACTIVE_SET
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RepColors.VoltLime,
                                contentColor = RepColors.Obsidian
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Skip Rest", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            PlayerStage.COMPLETED -> {
                Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val colors = listOf(RepColors.VoltLime, RepColors.KineticCyan, RepColors.SolarAmber, RepColors.PulseCoral)
                        for (i in 0 until 36) {
                            val angle = i * 10.0 * Math.PI / 180.0
                            val radius = 140f + (i % 5) * 75f
                            val cx = size.width / 2f + (radius * cos(angle)).toFloat()
                            val cy = size.height * 0.34f + (radius * sin(angle)).toFloat()
                            drawCircle(
                                color = colors[i % colors.size].copy(alpha = 0.72f),
                                radius = 7f + (i % 3) * 3f,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(24.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = RepColors.SolarAmberDim,
                                border = BorderStroke(2.dp, RepColors.SolarAmber),
                                modifier = Modifier.size(86.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = RepColors.SolarAmber,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }
                            Text("SESSION COMPLETE", style = MaterialTheme.typography.labelSmall, color = RepColors.VoltLime)
                            Text(plan.title, style = MaterialTheme.typography.headlineLarge, color = RepColors.TextPrimary)
                            Text(
                                text = "Streak Updated • Gear Milestone Progress Saved",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RepColors.KineticCyan
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStat("REPS", "$accumulatedReps", RepColors.VoltLime, Modifier.weight(1f))
                            SummaryStat("SETS", "$completedSetsCount", RepColors.KineticCyan, Modifier.weight(1f))
                            SummaryStat("TIME", "${elapsedSeconds / 60}m ${elapsedSeconds % 60}s", RepColors.SolarAmber, Modifier.weight(1f))
                        }

                        Button(
                            onClick = onExit,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RepColors.VoltLime,
                                contentColor = RepColors.Obsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text("Finish & Return Home", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = RepColors.Carbon
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Workout Queue", style = MaterialTheme.typography.headlineMedium, color = RepColors.TextPrimary)
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(plan.items) { idx, target ->
                        val ex = catalog.getById(target.exerciseId)
                        val isCurrent = idx == exerciseIdx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) RepColors.VoltLimeDim else RepColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (isCurrent) RepColors.VoltLime else RepColors.GlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    exerciseIdx = idx
                                    currentSet = 1
                                    manualRepsThisSet = 0
                                    holdSecondsThisSet = 0
                                    showQueueSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (ex != null) {
                                    ExerciseWebpThumb(
                                        exerciseId = ex.id,
                                        contentDescription = ex.name,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(64.dp, 44.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex?.name ?: target.exerciseId, style = MaterialTheme.typography.titleMedium, color = RepColors.TextPrimary)
                                    Text(
                                        text = "${target.sets} sets • ${if (ex?.camera_tracking_spec?.mode == TrackingMode.ISOMETRIC_HOLD) "${target.targetHoldSeconds}s hold" else "${target.targetReps} reps"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) RepColors.VoltLime else RepColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RepColors.Carbon,
        border = BorderStroke(1.dp, RepColors.GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = RepColors.TextMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Black)
        }
    }
}
