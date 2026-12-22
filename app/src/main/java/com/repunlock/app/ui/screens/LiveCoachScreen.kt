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
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.repunlock.shared.model.Exercise
import com.repunlock.shared.model.TrackingMode
import com.repunlock.shared.tracking.PoseLandmarkIndex
import com.repunlock.shared.tracking.PosePoint
import com.repunlock.shared.tracking.RepCounterEngine
import com.repunlock.shared.tracking.RepTrackingSnapshot
import com.repunlock.shared.tracking.TrackingStatus
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveCoachScreen(
    initialExercise: Exercise,
    catalog: ExerciseCatalog,
    voiceCoach: VoiceCoach,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedExercise by remember { mutableStateOf(initialExercise) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var isFrontCamera by remember { mutableStateOf(true) }
    var showPip3D by remember { mutableStateOf(true) }
    var simulationMode by remember { mutableStateOf(false) }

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
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val engine = remember(selectedExercise.id) {
        RepCounterEngine(selectedExercise, targetRepsForSpotCheck = 10)
    }

    var snapshot by remember(selectedExercise.id) { mutableStateOf(RepTrackingSnapshot()) }
    var landmarks by remember(selectedExercise.id) { mutableStateOf<List<PosePoint>>(emptyList()) }
    var frameWidth by remember { mutableIntStateOf(480) }
    var frameHeight by remember { mutableIntStateOf(640) }
    var lastAnnouncedRep by remember(selectedExercise.id) { mutableIntStateOf(0) }
    var lastCapturedSpotCheckStep by remember(selectedExercise.id) { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    val poseHelper = remember(selectedExercise.id) {
        PoseLandmarkerHelper(
            context = context,
            onResult = { output ->
                val snap = engine.processFrame(output.landmarks, output.timestampMs)
                landmarks = output.landmarks
                frameWidth = output.imageWidth
                frameHeight = output.imageHeight
                snapshot = snap
            },
            onError = { msg ->
                cameraError = msg
            }
        )
    }

    LaunchedEffect(isFrontCamera) {
        poseHelper.isFrontCamera = isFrontCamera
    }

    // Voice & Haptic announcement on new rep + spot-check frame capture
    LaunchedEffect(snapshot.repsCompleted, snapshot.activeSpotCheck?.capturedFrames) {
        val isHold = selectedExercise.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
        if (!isHold && snapshot.repsCompleted > lastAnnouncedRep) {
            lastAnnouncedRep = snapshot.repsCompleted
            voiceCoach.playRepChime()
            voiceCoach.speak("${snapshot.repsCompleted}", flush = true)
        }
        val sc = snapshot.activeSpotCheck
        if (sc != null && sc.capturedFrames > lastCapturedSpotCheckStep && !simulationMode) {
            lastCapturedSpotCheckStep = sc.capturedFrames
            val outFile = File(context.cacheDir, "spot_checks/${selectedExercise.id}_frame_${sc.capturedFrames}.jpg")
            poseHelper.requestSpotCheckCapture(outFile) { /* captured to cacheDir */ }
            if (sc.capturedFrames == 1) {
                voiceCoach.speak("Spot check: ${sc.prompt}", flush = false)
            }
        }
    }

    // Optional Simulation mode when testing without camera or without permission
    LaunchedEffect(simulationMode, selectedExercise.id) {
        if (!simulationMode) return@LaunchedEffect
        val spec = selectedExercise.camera_tracking_spec
        val minDeg = min(spec.down_deg, spec.up_deg)
        val maxDeg = max(spec.down_deg, spec.up_deg)
        val aIdx = PoseLandmarkIndex.forJoint(spec.joints.getOrElse(0) { "hip" }, true)
        val bIdx = PoseLandmarkIndex.forJoint(spec.joints.getOrElse(1) { "knee" }, true)
        val cIdx = PoseLandmarkIndex.forJoint(spec.joints.getOrElse(2) { "ankle" }, true)
        var t = 0L
        while (simulationMode) {
            val phase = (sin(t / 700.0) + 1.0) / 2.0 // 0..1
            val targetAngle = if (spec.mode == TrackingMode.ISOMETRIC_HOLD) {
                (minDeg + maxDeg) / 2.0
            } else {
                minDeg + (maxDeg - minDeg) * phase
            }
            val sim = buildSimulatedPose(aIdx, bIdx, cIdx, targetAngle)
            landmarks = sim
            frameWidth = 480
            frameHeight = 640
            snapshot = engine.processFrame(sim, t)
            t += 45L
            delay(45L)
        }
    }

    DisposableEffect(poseHelper) {
        onDispose {
            poseHelper.close()
            analysisExecutor.shutdown()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RepColors.Obsidian)
    ) {
        if (hasCameraPermission && !simulationMode) {
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            LaunchedEffect(isFrontCamera, hasCameraPermission, simulationMode) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    runCatching {
                        val cameraProvider = cameraProviderFuture.get()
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
                        val selector = if (isFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    }.onFailure { err ->
                        cameraError = err.message
                    }
                }, ContextCompat.getMainExecutor(context))
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Clean atmospheric grid backdrop for simulation / pre-permission state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(RepColors.Obsidian, RepColors.Carbon, RepColors.Obsidian)
                        )
                    )
            )
        }

        // Real-time 60fps Skeleton + Active Joint ROM Halo
        PoseOverlayCanvas(
            landmarks = landmarks,
            imageWidth = frameWidth,
            imageHeight = frameHeight,
            trackedJoints = snapshot.trackedJointIndices,
            romProgress = snapshot.romProgress,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = RepColors.Obsidian.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, RepColors.GlassBorder),
                    modifier = Modifier.clickable { showExercisePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedExercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = RepColors.TextPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch exercise",
                            tint = RepColors.VoltLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = RepColors.Obsidian.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, RepColors.GlassBorder)
                    ) {
                        IconButton(onClick = { isFrontCamera = !isFrontCamera }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Flip Camera", tint = RepColors.KineticCyan)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = RepColors.Obsidian.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, RepColors.GlassBorder)
                    ) {
                        IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = RepColors.TextPrimary)
                        }
                    }
                }
            }

            // PiP 3D Form Loop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Tracking Mode + Angle Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RepColors.Obsidian.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, RepColors.GlassBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = selectedExercise.camera_tracking_spec.mode.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.KineticCyan
                        )
                        Text(
                            text = "${snapshot.currentAngleDeg.toInt()}° • VIS ${(snapshot.avgVisibility * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextPrimary
                        )
                    }
                }

                if (showPip3D) {
                    Box(
                        modifier = Modifier
                            .width(142.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showPip3D = false }
                    ) {
                        ExerciseVideoPlayer(
                            exerciseId = selectedExercise.id,
                            showTapPauseOverlay = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Anti-Cheat Spot Check Banner
            AnimatedVisibility(visible = snapshot.activeSpotCheck != null) {
                val sc = snapshot.activeSpotCheck
                if (sc != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (sc.completed) RepColors.Emerald.copy(alpha = 0.22f) else RepColors.SolarAmberDim,
                        border = BorderStroke(1.dp, if (sc.completed) RepColors.Emerald else RepColors.SolarAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (sc.completed) "SPOT CHECK VERIFIED" else "ANTI-CHEAT SPOT CHECK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sc.completed) RepColors.Emerald else RepColors.SolarAmber
                                )
                                Text(
                                    text = "${sc.prompt} • Token #${sc.visualToken}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RepColors.TextPrimary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (sc.completed) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = RepColors.Emerald)
                                } else {
                                    Text(
                                        text = "${sc.capturedFrames}/3",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RepColors.SolarAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Camera permission / Simulation Fallback Card in Center
        if (!hasCameraPermission && !simulationMode) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RepColors.Carbon.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, RepColors.GlassBorder),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = RepColors.VoltLime,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Enable AI Pose Camera",
                        style = MaterialTheme.typography.headlineMedium,
                        color = RepColors.TextPrimary
                    )
                    Text(
                        text = "All 33 body landmarks run 100% on-device via MediaPipe PoseLandmarker — zero video leaves your phone unless spot-check verified.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RepColors.TextSecondary
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RepColors.VoltLime,
                            contentColor = RepColors.Obsidian
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Camera Access", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { simulationMode = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = RepColors.KineticCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Preview Telemetry Simulator", color = RepColors.KineticCyan)
                    }
                }
            }
        }

        // Bottom Telemetry Deck
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = RepColors.Obsidian.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, RepColors.GlassBorder),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Coaching Cue & Visibility Alert
                val isLowVis = snapshot.status != TrackingStatus.ACTIVE
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLowVis) RepColors.PulseCoral.copy(alpha = 0.18f) else RepColors.VoltLimeDim,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = snapshot.coachingCue,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLowVis) RepColors.PulseCoral else RepColors.VoltLime,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isHold = selectedExercise.camera_tracking_spec.mode == TrackingMode.ISOMETRIC_HOLD
                    Column {
                        Text(
                            text = if (isHold) "ACTIVE HOLD" else "REPS VERIFIED",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary
                        )
                        Text(
                            text = if (isHold) String.format("%.1fs", snapshot.holdSeconds) else "${snapshot.repsCompleted}",
                            style = MaterialTheme.typography.displayLarge,
                            color = RepColors.VoltLime
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "FORM QUALITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = RepColors.TextSecondary
                        )
                        Text(
                            text = "${snapshot.averageQualityPercent}%",
                            style = MaterialTheme.typography.headlineLarge,
                            color = RepColors.KineticCyan
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { snapshot.romProgress.coerceIn(0.03f, 1f) },
                    color = RepColors.VoltLime,
                    trackColor = RepColors.SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            engine.reset()
                            lastAnnouncedRep = 0
                            lastCapturedSpotCheckStep = 0
                            snapshot = RepTrackingSnapshot()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }

                    if (!showPip3D) {
                        OutlinedButton(
                            onClick = { showPip3D = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Show 3D Form", color = RepColors.KineticCyan)
                        }
                    }

                    OutlinedButton(
                        onClick = { simulationMode = !simulationMode },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (simulationMode) "Use Camera" else "Simulate",
                            color = RepColors.SolarAmber
                        )
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(query, catalog.exercises) {
            catalog.filter(query = query)
        }
        ModalBottomSheet(
            onDismissRequest = { showExercisePicker = false },
            containerColor = RepColors.Carbon
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select AI Tracked Exercise", style = MaterialTheme.typography.headlineMedium, color = RepColors.TextPrimary)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 158 exercises...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.height(400.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RepColors.SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedExercise = ex
                                    showExercisePicker = false
                                }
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
                                        "${ex.camera_tracking_spec.mode.displayName} • ${ex.camera_tracking_spec.joints.joinToString("-")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RepColors.KineticCyan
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

private fun buildSimulatedPose(
    aIdx: Int,
    bIdx: Int,
    cIdx: Int,
    angleDeg: Double
): List<PosePoint> {
    val pts = MutableList(33) { PosePoint(0.5f, 0.5f, 0f, 0.96f) }
    pts[PoseLandmarkIndex.NOSE] = PosePoint(0.50f, 0.22f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_SHOULDER] = PosePoint(0.42f, 0.34f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_SHOULDER] = PosePoint(0.58f, 0.34f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_ELBOW] = PosePoint(0.36f, 0.45f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_ELBOW] = PosePoint(0.64f, 0.45f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_WRIST] = PosePoint(0.35f, 0.56f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_WRIST] = PosePoint(0.65f, 0.56f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_HIP] = PosePoint(0.44f, 0.56f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_HIP] = PosePoint(0.56f, 0.56f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_KNEE] = PosePoint(0.43f, 0.72f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_KNEE] = PosePoint(0.57f, 0.72f, 0f, 0.96f)
    pts[PoseLandmarkIndex.LEFT_ANKLE] = PosePoint(0.43f, 0.87f, 0f, 0.96f)
    pts[PoseLandmarkIndex.RIGHT_ANKLE] = PosePoint(0.57f, 0.87f, 0f, 0.96f)

    val b = pts[bIdx]
    pts[aIdx] = PosePoint(b.x, (b.y - 0.16f).coerceIn(0.1f, 0.9f), 0f, 0.98f)
    val rad = angleDeg * PI / 180.0
    val dx = (0.16 * sin(rad)).toFloat()
    val dy = (-0.16 * cos(rad)).toFloat()
    pts[cIdx] = PosePoint(
        (b.x + dx).coerceIn(0.1f, 0.9f),
        (b.y + dy).coerceIn(0.1f, 0.9f),
        0f,
        0.98f
    )
    return pts
}
