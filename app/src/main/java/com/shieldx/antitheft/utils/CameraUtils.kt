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
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CameraUtils {

    private const val TAG = "CameraUtils"

    /**
     * Silently captures a single photo from the front camera and
     * saves it to internal storage. The path is then persisted in Room.
     *
     * Context must implement LifecycleOwner (Activity / Fragment).
     */
    fun captureIntruderPhoto(context: Context, detectionType: String) {
        if (context !is LifecycleOwner) return

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                    .build()

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    context,
                    cameraSelector,
                    imageCapture
                )

                val outputFile = createOutputFile(context)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            saveToDatabase(context, outputFile.absolutePath, detectionType)
                            cameraProvider.unbindAll()
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "Capture failed: ${exception.message}")
                            cameraProvider.unbindAll()
                        }
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "CameraX setup failed: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun createOutputFile(context: Context): File {
        val dir = File(context.filesDir, "intruder_photos").also { it.mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return File(dir, "intruder_$timestamp.jpg")
    }

    private fun saveToDatabase(context: Context, path: String, detectionType: String) {
        val repo = ImageRepository(AppDatabase.getInstance(context).imageDao())
        val timestamp = SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.getDefault()).format(Date())
        CoroutineScope(Dispatchers.IO).launch {
            repo.insert(IntruderImage(imagePath = path, capturedAt = timestamp,
                detectionType = detectionType))
        }
    }
}