package com.repunlock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.repunlock.app.ui.theme.RepColors
import com.repunlock.shared.tracking.PoseLandmarkIndex
import com.repunlock.shared.tracking.PosePoint
import kotlin.math.max

private val SKELETON_CONNECTIONS = listOf(
    PoseLandmarkIndex.LEFT_SHOULDER to PoseLandmarkIndex.RIGHT_SHOULDER,
    PoseLandmarkIndex.LEFT_SHOULDER to PoseLandmarkIndex.LEFT_ELBOW,
    PoseLandmarkIndex.LEFT_ELBOW to PoseLandmarkIndex.LEFT_WRIST,
    PoseLandmarkIndex.RIGHT_SHOULDER to PoseLandmarkIndex.RIGHT_ELBOW,
    PoseLandmarkIndex.RIGHT_ELBOW to PoseLandmarkIndex.RIGHT_WRIST,
    PoseLandmarkIndex.LEFT_SHOULDER to PoseLandmarkIndex.LEFT_HIP,
    PoseLandmarkIndex.RIGHT_SHOULDER to PoseLandmarkIndex.RIGHT_HIP,
    PoseLandmarkIndex.LEFT_HIP to PoseLandmarkIndex.RIGHT_HIP,
    PoseLandmarkIndex.LEFT_HIP to PoseLandmarkIndex.LEFT_KNEE,
    PoseLandmarkIndex.LEFT_KNEE to PoseLandmarkIndex.LEFT_ANKLE,
    PoseLandmarkIndex.RIGHT_HIP to PoseLandmarkIndex.RIGHT_KNEE,
    PoseLandmarkIndex.RIGHT_KNEE to PoseLandmarkIndex.RIGHT_ANKLE
)

@Composable
fun PoseOverlayCanvas(
    landmarks: List<PosePoint>,
    imageWidth: Int,
    imageHeight: Int,
    trackedJoints: Triple<Int, Int, Int>,
    romProgress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (landmarks.size < 29 || imageWidth <= 0 || imageHeight <= 0) return@Canvas

        // Match PreviewView FILL_CENTER scaling so skeleton locks onto body accurately
        val scale = max(size.width / imageWidth.toFloat(), size.height / imageHeight.toFloat())
        val scaledW = imageWidth * scale
        val scaledH = imageHeight * scale
        val offsetX = (size.width - scaledW) / 2f
        val offsetY = (size.height - scaledH) / 2f

        fun toOffset(p: PosePoint): Offset = Offset(
            x = p.x * scaledW + offsetX,
            y = p.y * scaledH + offsetY
        )

        // Draw body wireframe
        for ((startIdx, endIdx) in SKELETON_CONNECTIONS) {
            val s = landmarks[startIdx]
            val e = landmarks[endIdx]
            if (s.visibility >= 0.45f && e.visibility >= 0.45f) {
                drawLine(
                    color = RepColors.KineticCyan.copy(alpha = 0.78f),
                    start = toOffset(s),
                    end = toOffset(e),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Highlight active tracked joint triad (e.g., hip-knee-ankle) in Electric Volt Lime
        val a = landmarks[trackedJoints.first]
        val b = landmarks[trackedJoints.second]
        val c = landmarks[trackedJoints.third]
        val oa = toOffset(a)
        val ob = toOffset(b)
        val oc = toOffset(c)

        if (a.visibility >= 0.45f && b.visibility >= 0.45f && c.visibility >= 0.45f) {
            drawLine(
                color = RepColors.VoltLime,
                start = oa,
                end = ob,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = RepColors.VoltLime,
                start = ob,
                end = oc,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )

            // ROM progress halo around vertex joint B
            drawCircle(
                color = RepColors.VoltLime.copy(alpha = 0.22f),
                radius = 34f,
                center = ob
            )
            drawArc(
                color = RepColors.VoltLime,
                startAngle = -90f,
                sweepAngle = 360f * romProgress.coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(ob.x - 28f, ob.y - 28f),
                size = Size(56f, 56f),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        // Draw joints
        val keyIndices = listOf(
            PoseLandmarkIndex.NOSE,
            PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.RIGHT_SHOULDER,
            PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.RIGHT_ELBOW,
            PoseLandmarkIndex.LEFT_WRIST, PoseLandmarkIndex.RIGHT_WRIST,
            PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.RIGHT_HIP,
            PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.RIGHT_KNEE,
            PoseLandmarkIndex.LEFT_ANKLE, PoseLandmarkIndex.RIGHT_ANKLE
        )
        val activeSet = setOf(trackedJoints.first, trackedJoints.second, trackedJoints.third)
        for (idx in keyIndices) {
            val pt = landmarks[idx]
            if (pt.visibility < 0.45f) continue
            val pos = toOffset(pt)
            val isTracked = idx in activeSet
            drawCircle(
                color = Color.Black.copy(alpha = 0.6f),
                radius = if (isTracked) 13f else 9f,
                center = pos
            )
            drawCircle(
                color = if (isTracked) RepColors.VoltLime else RepColors.KineticCyan,
                radius = if (isTracked) 9f else 6f,
                center = pos
            )
        }
    }
}
