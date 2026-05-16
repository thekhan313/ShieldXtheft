package com.shieldx.antitheft.utils

import android.content.Context
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.data.repository.ImageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CameraUtils {

    private const val TAG = "CameraUtils"

    /**
     * Captures a photo from the front camera.
     * Adds a short delay to ensure the Activity is fully resumed
     * before CameraX tries to bind — fixes the lock screen timing issue.
     */
    fun captureIntruderPhoto(context: Context, detectionType: String) {
        if (context !is LifecycleOwner) {
            Log.e(TAG, "Context is not a LifecycleOwner — cannot capture")
            return
        }

        // Delay 1.5 seconds to let AlarmActivity fully resume
        // before binding CameraX — critical when launched over lock screen
        CoroutineScope(Dispatchers.Main).launch {
            delay(1500)
            startCapture(context, detectionType)
        }
    }

    private fun startCapture(context: Context, detectionType: String) {
        if (context !is LifecycleOwner) return

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                // Check if front camera is available
                val hasFrontCamera = cameraProvider.hasCamera(
                    CameraSelector.DEFAULT_FRONT_CAMERA
                )
                if (!hasFrontCamera) {
                    Log.e(TAG, "No front camera available")
                    return@addListener
                }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(ImageCapture.FLASH_MODE_OFF)
                    .build()

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                // Unbind all before rebinding
                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    context as LifecycleOwner,
                    cameraSelector,
                    imageCapture
                )

                // Small extra delay after binding so camera initialises
                CoroutineScope(Dispatchers.Main).launch {
                    delay(800)
                    takePhoto(imageCapture, cameraProvider, context, detectionType)
                }

            } catch (e: Exception) {
                Log.e(TAG, "CameraX bind failed: ${e.message}")
            }

        }, ContextCompat.getMainExecutor(context))
    }

    private fun takePhoto(
        imageCapture: ImageCapture,
        cameraProvider: ProcessCameraProvider,
        context: Context,
        detectionType: String
    ) {
        val outputFile = createOutputFile(context)
        val outputOptions = ImageCapture.OutputFileOptions
            .Builder(outputFile)
            .build()

        Log.d(TAG, "Taking photo — saving to: ${outputFile.absolutePath}")

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo saved: ${outputFile.absolutePath}")
                    Log.d(TAG, "File exists: ${outputFile.exists()}")
                    Log.d(TAG, "File size: ${outputFile.length()} bytes")

                    // Verify the file is actually valid before saving to DB
                    if (outputFile.exists() && outputFile.length() > 0) {
                        saveToDatabase(context, outputFile.absolutePath, detectionType)
                    } else {
                        Log.e(TAG, "File empty or missing after save")
                    }

                    cameraProvider.unbindAll()
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed: ${exception.message}")
                    Log.e(TAG, "Error code: ${exception.imageCaptureError}")
                    // Clean up empty file if created
                    if (outputFile.exists()) outputFile.delete()
                    cameraProvider.unbindAll()
                }
            }
        )
    }

    private fun createOutputFile(context: Context): File {
        // Save to app's internal files directory
        // No storage permission needed for this location
        val dir = File(context.filesDir, "intruder_photos").also { dir ->
            if (!dir.exists()) {
                val created = dir.mkdirs()
                Log.d(TAG, "Created dir: $created — path: ${dir.absolutePath}")
            }
        }
        val timestamp = SimpleDateFormat(
            "yyyyMMdd_HHmmss", Locale.getDefault()
        ).format(Date())
        return File(dir, "intruder_$timestamp.jpg")
    }

    private fun saveToDatabase(
        context: Context,
        path: String,
        detectionType: String
    ) {
        val repo = ImageRepository(
            AppDatabase.getInstance(context).imageDao()
        )
        val timestamp = SimpleDateFormat(
            "yyyy-MM-dd  HH:mm:ss", Locale.getDefault()
        ).format(Date())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val image = IntruderImage(
                    imagePath     = path,
                    capturedAt    = timestamp,
                    detectionType = detectionType
                )
                repo.insert(image)
                Log.d(TAG, "Saved to DB — path: $path  type: $detectionType")
            } catch (e: Exception) {
                Log.e(TAG, "DB insert failed: ${e.message}")
            }
        }
    }
}