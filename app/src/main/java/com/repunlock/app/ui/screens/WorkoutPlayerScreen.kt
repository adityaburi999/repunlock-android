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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import kotlin.math.sin

private enum class PlayerStage {
    COUNTDOWN,
    ACTIVE_SET,
    REST_TIMER,
    COMPLETED
}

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
        onDispose {
            poseHelper?.close()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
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
    LaunchedEffect(stage) {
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
            PlayerStage.REST_TIMER -> {
                while (stage == PlayerStage.REST_TIMER && restSecondsRemaining > 0) {
                    delay(1000L)
                    elapsedSeconds += 1
                    restSecondsRemaining -= 1
                    if (restSecondsRemaining in 1..3) {
                        voiceCoach.playCountdownBeep(finalGo = false)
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
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (stage) {
            PlayerStage.COUNTDOWN -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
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
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 2.2f),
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onExit) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit workout", tint = RepColors.TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "EXERCISE ${exerciseIdx + 1} / ${plan.items.size} • SET $currentSet / ${currentTarget.sets}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RepColors.VoltLime
                                )
                                Text(
                                    text = currentExercise.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RepColors.TextPrimary
                                )
                            }
                            // AI Camera Toggle
                            IconButton(onClick = {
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
                            }) {
                                Icon(
                                    imageVector = if (aiCameraEnabled) Icons.Rounded.VideocamOff else Icons.Rounded.CameraAlt,
                                    contentDescription = "Toggle AI Camera",
                                    tint = if (aiCameraEnabled) RepColors.VoltLime else RepColors.KineticCyan
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (exerciseIdx + 1).toFloat() / plan.items.size.coerceAtLeast(1).toFloat() },
                            color = RepColors.VoltLime,
                            trackColor = RepColors.SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        // Main Stage: 3D Video OR AI Camera with PiP 3D Video
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(RepColors.Carbon)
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

                                // Mini 3D Reference PiP
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .width(124.dp)
                                        .aspectRatio(16f / 9f)
                                ) {
                                    ExerciseVideoPlayer(
                                        exerciseId = currentExercise.id,
                                        showTapPauseOverlay = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ExerciseVideoPlayer(
                                        exerciseId = currentExercise.id,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                    if (currentExercise.form_cues.isNotEmpty()) {
                                        Text(
                                            text = "• ${currentExercise.form_cues.first()}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RepColors.TextSecondary,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Live Rep / Hold Counter HUD
                        Surface(
                            shape = RoundedCornerShape(22.dp),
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
                                    Column {
                                        Text(
                                            text = if (isHoldExercise) "HOLD TIMER" else "TARGET REPS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RepColors.TextSecondary
                                        )
                                        val currentVal = when {
                                            aiCameraEnabled && isHoldExercise -> "${aiSnapshot.holdSeconds.toInt()}s / ${currentTarget.targetHoldSeconds}s"
                                            aiCameraEnabled -> "${aiSnapshot.repsCompleted} / ${currentTarget.targetReps}"
                                            isHoldExercise -> "${holdSecondsThisSet}s / ${currentTarget.targetHoldSeconds}s"
                                            else -> "$manualRepsThisSet / ${currentTarget.targetReps}"
                                        }
                                        Text(
                                            text = currentVal,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = RepColors.VoltLime
                                        )
                                    }

                                    Text(
                                        text = "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = RepColors.KineticCyan
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!aiCameraEnabled && !isHoldExercise) {
                                        OutlinedButton(
                                            onClick = {
                                                manualRepsThisSet += 1
                                                voiceCoach.playRepChime()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(52.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = RepColors.KineticCyan)
                                            Spacer(Modifier.width(4.dp))
                                            Text("+1 Rep", color = RepColors.KineticCyan)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val done = when {
                                                aiCameraEnabled && isHoldExercise -> aiSnapshot.holdSeconds.toInt().coerceAtLeast(currentTarget.targetHoldSeconds)
                                                aiCameraEnabled -> aiSnapshot.repsCompleted.coerceAtLeast(currentTarget.targetReps)
                                                isHoldExercise -> holdSecondsThisSet.coerceAtLeast(currentTarget.targetHoldSeconds)
                                                else -> manualRepsThisSet.takeIf { it > 0 } ?: currentTarget.targetReps
                                            }
                                            finishCurrentSet(done, if (aiCameraEnabled) aiSnapshot.averageQualityPercent else 96)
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
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Complete Set", fontWeight = FontWeight.ExtraBold)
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

                    // Up Next Preview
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
                Box(modifier = Modifier.fillMaxSize()) {
                    // Celebratory Confetti Particle Burst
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
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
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
