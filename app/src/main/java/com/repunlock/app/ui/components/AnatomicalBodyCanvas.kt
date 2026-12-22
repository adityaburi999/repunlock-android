package com.repunlock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.repunlock.app.ui.theme.RepColors

enum class BodyRegion {
    CHEST,
    SHOULDERS,
    BICEPS,
    FOREARMS,
    ABS,
    QUADS,
    CALVES,
    TRAPS,
    LATS,
    LOWER_BACK,
    TRICEPS,
    GLUTES,
    HAMSTRINGS;

    companion object {
        fun mapMuscleKeys(muscles: Collection<String>): Map<BodyRegion, Float> {
            val map = mutableMapOf<BodyRegion, Float>()
            for (raw in muscles) {
                val m = raw.lowercase()
                val regions = when {
                    m.contains("chest") || m.contains("serratus") -> listOf(CHEST)
                    m.contains("delt") || m.contains("shoulder") || m.contains("rotator") -> listOf(SHOULDERS)
                    m.contains("bicep") || m.contains("brachialis") -> listOf(BICEPS)
                    m.contains("forearm") || m.contains("grip") || m.contains("brachioradialis") -> listOf(FOREARMS)
                    m.contains("tricep") -> listOf(TRICEPS)
                    m.contains("abs") || m.contains("oblique") || m.contains("core") || m.contains("transverse") || m.contains("rectus") -> listOf(ABS)
                    m.contains("quad") || m.contains("hip_flexor") || m.contains("adductor") -> listOf(QUADS)
                    m.contains("calf") || m.contains("calves") || m.contains("gastroc") || m.contains("soleus") || m.contains("ankle") -> listOf(CALVES)
                    m.contains("trap") || m.contains("neck") -> listOf(TRAPS)
                    m.contains("lat") || m.contains("rhomboid") || m.contains("mid_back") || m.contains("upper_back") || m.contains("teres") || m.contains("thoracic") -> listOf(LATS)
                    m.contains("lower_back") || m.contains("erector") || m.contains("lumbar") -> listOf(LOWER_BACK)
                    m.contains("glute") || m.contains("abductor") || m.contains("piriformis") || m.contains("hip") -> listOf(GLUTES)
                    m.contains("hamstring") -> listOf(HAMSTRINGS)
                    m.contains("full_body") || m.contains("cardio") -> entries.toList()
                    else -> emptyList()
                }
                for (r in regions) {
                    map[r] = 1f
                }
            }
            return map
        }
    }
}

/**
 * Custom vector anatomical human muscle heatmap (Front & Back views) inspired by Fitbod's Body tab.
 */
@Composable
fun AnatomicalBodyCanvas(
    regionIntensity: Map<BodyRegion, Float>,
    isBackView: Boolean,
    modifier: Modifier = Modifier,
    highlightColor: Color = RepColors.PulseCoral,
    warmColor: Color = RepColors.MuscleWarm
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        val silhouette = Color(0xFF232A3B)
        fun colorFor(region: BodyRegion): Color {
            val intensity = regionIntensity[region] ?: 0f
            return when {
                intensity >= 0.65f -> highlightColor
                intensity > 0.1f -> warmColor
                else -> RepColors.MuscleIdle
            }
        }

        // Head & Neck silhouette
        drawCircle(color = silhouette, radius = w * 0.085f, center = Offset(cx, h * 0.09f))
        drawRoundRect(
            color = silhouette,
            topLeft = Offset(cx - w * 0.045f, h * 0.145f),
            size = Size(w * 0.09f, h * 0.055f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Torso base
        val torsoPath = Path().apply {
            moveTo(cx - w * 0.21f, h * 0.20f)
            lineTo(cx + w * 0.21f, h * 0.20f)
            lineTo(cx + w * 0.14f, h * 0.49f)
            lineTo(cx - w * 0.14f, h * 0.49f)
            close()
        }
        drawPath(torsoPath, color = silhouette)

        // Arms base (Left & Right)
        drawLimb(cx - w * 0.23f, h * 0.22f, cx - w * 0.33f, h * 0.46f, w * 0.065f, silhouette)
        drawLimb(cx + w * 0.23f, h * 0.22f, cx + w * 0.33f, h * 0.46f, w * 0.065f, silhouette)
        // Hands
        drawCircle(silhouette, radius = w * 0.036f, center = Offset(cx - w * 0.35f, h * 0.52f))
        drawCircle(silhouette, radius = w * 0.036f, center = Offset(cx + w * 0.35f, h * 0.52f))

        // Pelvis & Legs base
        drawRoundRect(
            color = silhouette,
            topLeft = Offset(cx - w * 0.145f, h * 0.48f),
            size = Size(w * 0.29f, h * 0.09f),
            cornerRadius = CornerRadius(22f, 22f)
        )
        drawLimb(cx - w * 0.095f, h * 0.55f, cx - w * 0.115f, h * 0.90f, w * 0.078f, silhouette)
        drawLimb(cx + w * 0.095f, h * 0.55f, cx + w * 0.115f, h * 0.90f, w * 0.078f, silhouette)
        // Feet
        drawRoundRect(silhouette, Offset(cx - w * 0.16f, h * 0.90f), Size(w * 0.09f, h * 0.045f), CornerRadius(14f, 14f))
        drawRoundRect(silhouette, Offset(cx + w * 0.07f, h * 0.90f), Size(w * 0.09f, h * 0.045f), CornerRadius(14f, 14f))

        if (!isBackView) {
            // FRONT VIEW MUSCLE GROUPS
            // Shoulders (Deltoids)
            val shColor = colorFor(BodyRegion.SHOULDERS)
            drawRoundRect(shColor, Offset(cx - w * 0.245f, h * 0.195f), Size(w * 0.085f, h * 0.075f), CornerRadius(28f, 28f))
            drawRoundRect(shColor, Offset(cx + w * 0.16f, h * 0.195f), Size(w * 0.085f, h * 0.075f), CornerRadius(28f, 28f))

            // Chest (Pectorals)
            val chColor = colorFor(BodyRegion.CHEST)
            drawRoundRect(chColor, Offset(cx - w * 0.155f, h * 0.21f), Size(w * 0.142f, h * 0.092f), CornerRadius(20f, 20f))
            drawRoundRect(chColor, Offset(cx + w * 0.013f, h * 0.21f), Size(w * 0.142f, h * 0.092f), CornerRadius(20f, 20f))

            // Biceps
            val biColor = colorFor(BodyRegion.BICEPS)
            drawRoundRect(biColor, Offset(cx - w * 0.275f, h * 0.275f), Size(w * 0.062f, h * 0.095f), CornerRadius(18f, 18f))
            drawRoundRect(biColor, Offset(cx + w * 0.213f, h * 0.275f), Size(w * 0.062f, h * 0.095f), CornerRadius(18f, 18f))

            // Forearms
            val faColor = colorFor(BodyRegion.FOREARMS)
            drawRoundRect(faColor, Offset(cx - w * 0.325f, h * 0.38f), Size(w * 0.052f, h * 0.105f), CornerRadius(16f, 16f))
            drawRoundRect(faColor, Offset(cx + w * 0.273f, h * 0.38f), Size(w * 0.052f, h * 0.105f), CornerRadius(16f, 16f))

            // Abs (6-pack blocks)
            val absColor = colorFor(BodyRegion.ABS)
            for (row in 0..2) {
                val y = h * (0.315f + row * 0.048f)
                drawRoundRect(absColor, Offset(cx - w * 0.075f, y), Size(w * 0.066f, h * 0.038f), CornerRadius(10f, 10f))
                drawRoundRect(absColor, Offset(cx + w * 0.009f, y), Size(w * 0.066f, h * 0.038f), CornerRadius(10f, 10f))
            }
            // Obliques
            drawRoundRect(absColor.copy(alpha = 0.85f), Offset(cx - w * 0.135f, h * 0.34f), Size(w * 0.045f, h * 0.11f), CornerRadius(14f, 14f))
            drawRoundRect(absColor.copy(alpha = 0.85f), Offset(cx + w * 0.090f, h * 0.34f), Size(w * 0.045f, h * 0.11f), CornerRadius(14f, 14f))

            // Quads
            val quadColor = colorFor(BodyRegion.QUADS)
            drawRoundRect(quadColor, Offset(cx - w * 0.145f, h * 0.54f), Size(w * 0.105f, h * 0.185f), CornerRadius(26f, 26f))
            drawRoundRect(quadColor, Offset(cx + w * 0.040f, h * 0.54f), Size(w * 0.105f, h * 0.185f), CornerRadius(26f, 26f))

            // Calves (Front Tibialis / Lateral)
            val calfColor = colorFor(BodyRegion.CALVES)
            drawRoundRect(calfColor, Offset(cx - w * 0.145f, h * 0.755f), Size(w * 0.072f, h * 0.135f), CornerRadius(20f, 20f))
            drawRoundRect(calfColor, Offset(cx + w * 0.073f, h * 0.755f), Size(w * 0.072f, h * 0.135f), CornerRadius(20f, 20f))
        } else {
            // BACK VIEW MUSCLE GROUPS
            // Traps
            val trapColor = colorFor(BodyRegion.TRAPS)
            val trapPath = Path().apply {
                moveTo(cx - w * 0.14f, h * 0.21f)
                lineTo(cx, h * 0.165f)
                lineTo(cx + w * 0.14f, h * 0.21f)
                lineTo(cx, h * 0.30f)
                close()
            }
            drawPath(trapPath, color = trapColor)

            // Rear Shoulders
            val shColor = colorFor(BodyRegion.SHOULDERS)
            drawRoundRect(shColor, Offset(cx - w * 0.245f, h * 0.195f), Size(w * 0.085f, h * 0.072f), CornerRadius(28f, 28f))
            drawRoundRect(shColor, Offset(cx + w * 0.16f, h * 0.195f), Size(w * 0.085f, h * 0.072f), CornerRadius(28f, 28f))

            // Lats / Mid Back
            val latColor = colorFor(BodyRegion.LATS)
            drawRoundRect(latColor, Offset(cx - w * 0.175f, h * 0.245f), Size(w * 0.155f, h * 0.13f), CornerRadius(24f, 24f))
            drawRoundRect(latColor, Offset(cx + w * 0.020f, h * 0.245f), Size(w * 0.155f, h * 0.13f), CornerRadius(24f, 24f))

            // Lower Back
            val lbColor = colorFor(BodyRegion.LOWER_BACK)
            drawRoundRect(lbColor, Offset(cx - w * 0.095f, h * 0.385f), Size(w * 0.19f, h * 0.085f), CornerRadius(18f, 18f))

            // Triceps
            val triColor = colorFor(BodyRegion.TRICEPS)
            drawRoundRect(triColor, Offset(cx - w * 0.275f, h * 0.275f), Size(w * 0.062f, h * 0.095f), CornerRadius(18f, 18f))
            drawRoundRect(triColor, Offset(cx + w * 0.213f, h * 0.275f), Size(w * 0.062f, h * 0.095f), CornerRadius(18f, 18f))

            // Glutes
            val gluteColor = colorFor(BodyRegion.GLUTES)
            drawRoundRect(gluteColor, Offset(cx - w * 0.145f, h * 0.485f), Size(w * 0.132f, h * 0.105f), CornerRadius(30f, 30f))
            drawRoundRect(gluteColor, Offset(cx + w * 0.013f, h * 0.485f), Size(w * 0.132f, h * 0.105f), CornerRadius(30f, 30f))

            // Hamstrings
            val hamColor = colorFor(BodyRegion.HAMSTRINGS)
            drawRoundRect(hamColor, Offset(cx - w * 0.145f, h * 0.60f), Size(w * 0.105f, h * 0.145f), CornerRadius(26f, 26f))
            drawRoundRect(hamColor, Offset(cx + w * 0.040f, h * 0.60f), Size(w * 0.105f, h * 0.145f), CornerRadius(26f, 26f))

            // Calves
            val calfColor = colorFor(BodyRegion.CALVES)
            drawRoundRect(calfColor, Offset(cx - w * 0.145f, h * 0.76f), Size(w * 0.075f, h * 0.13f), CornerRadius(22f, 22f))
            drawRoundRect(calfColor, Offset(cx + w * 0.070f, h * 0.76f), Size(w * 0.075f, h * 0.13f), CornerRadius(22f, 22f))
        }
    }
}

private fun DrawScope.drawLimb(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    strokeWidth: Float,
    color: Color
) {
    drawLine(
        color = color,
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = strokeWidth,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
}
