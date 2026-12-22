package com.repunlock.app.coach

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.repunlock.shared.tracking.PosePoint
import java.io.File
import java.io.FileOutputStream

data class PoseFrameOutput(
    val landmarks: List<PosePoint>,
    val imageWidth: Int,
    val imageHeight: Int,
    val timestampMs: Long
)

class PoseLandmarkerHelper(
    private val context: Context,
    private val onResult: (PoseFrameOutput) -> Unit,
    private val onError: (String) -> Unit
) {
    private var landmarker: PoseLandmarker? = null

    @Volatile
    var isFrontCamera: Boolean = true

    @Volatile
    private var pendingSpotCheckCapturePath: File? = null

    @Volatile
    private var onSpotCheckFrameSaved: ((File) -> Unit)? = null

    init {
        setupLandmarker(useGpu = true)
    }

    private fun setupLandmarker(useGpu: Boolean) {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("pose_landmarker_lite.task")
                .setDelegate(if (useGpu) Delegate.GPU else Delegate.CPU)
                .build()

            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result: PoseLandmarkerResult, inputImage ->
                    val firstPose = result.landmarks().firstOrNull()
                    val points = firstPose?.map { lm ->
                        PosePoint(
                            x = lm.x(),
                            y = lm.y(),
                            z = lm.z(),
                            visibility = lm.visibility().orElse(0.95f)
                        )
                    } ?: emptyList()

                    onResult(
                        PoseFrameOutput(
                            landmarks = points,
                            imageWidth = inputImage.width,
                            imageHeight = inputImage.height,
                            timestampMs = result.timestampMs()
                        )
                    )
                }
                .setErrorListener { err ->
                    onError(err.message ?: "Pose tracking error")
                }
                .build()

            landmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            if (useGpu) {
                setupLandmarker(useGpu = false)
            } else {
                onError(e.message ?: "Unable to initialize PoseLandmarker")
            }
        }
    }

    fun requestSpotCheckCapture(destFile: File, onSaved: (File) -> Unit) {
        pendingSpotCheckCapturePath = destFile
        onSpotCheckFrameSaved = onSaved
    }

    fun analyzeImageProxy(imageProxy: ImageProxy) {
        val activeLandmarker = landmarker
        if (activeLandmarker == null) {
            imageProxy.close()
            return
        }

        try {
            val rawBitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees.toFloat()
            val matrix = Matrix().apply {
                postRotate(rotation)
                if (isFrontCamera) {
                    postScale(-1f, 1f, rawBitmap.width / 2f, rawBitmap.height / 2f)
                }
            }
            val uprightBitmap = Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                matrix,
                true
            )

            val captureTarget = pendingSpotCheckCapturePath
            if (captureTarget != null) {
                pendingSpotCheckCapturePath = null
                saveCompressedSpotCheck(uprightBitmap, captureTarget)
                onSpotCheckFrameSaved?.invoke(captureTarget)
            }

            val mpImage = BitmapImageBuilder(uprightBitmap).build()
            activeLandmarker.detectAsync(mpImage, SystemClock.uptimeMillis())
        } catch (e: Exception) {
            onError(e.message ?: "Frame analysis error")
        } finally {
            imageProxy.close()
        }
    }

    private fun saveCompressedSpotCheck(bitmap: Bitmap, dest: File) {
        runCatching {
            dest.parentFile?.mkdirs()
            val targetHeight = 480
            val targetWidth = ((bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)) * targetHeight)
                .toInt()
                .coerceAtLeast(240)
            val scaled = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
            }
        }
    }

    fun close() {
        runCatching { landmarker?.close() }
        landmarker = null
    }
}
