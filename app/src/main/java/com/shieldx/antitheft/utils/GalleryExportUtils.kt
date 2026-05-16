package com.shieldx.antitheft.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GalleryExportUtils {

    private const val TAG = "GalleryExportUtils"

    /**
     * Copies an image from internal app storage to the public
     * device gallery (Pictures/ShieldX folder).
     *
     * Returns true if successful, false if failed.
     *
     * Uses MediaStore API (no storage permission needed on Android 10+)
     */
    suspend fun saveToGallery(context: Context, imagePath: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val sourceFile = File(imagePath)

                if (!sourceFile.exists() || sourceFile.length() == 0L) {
                    Log.e(TAG, "Source file missing or empty: $imagePath")
                    return@withContext false
                }

                val bitmap = BitmapFactory.decodeFile(imagePath)
                    ?: run {
                        Log.e(TAG, "Failed to decode bitmap: $imagePath")
                        return@withContext false
                    }

                val timestamp = SimpleDateFormat(
                    "yyyyMMdd_HHmmss", Locale.getDefault()
                ).format(Date())
                val fileName = "ShieldX_Intruder_$timestamp.jpg"

                val saved = if (Build.VERSION.SDK_INT >= 29) { 
                    saveViaMediaStore(context, bitmap, fileName)
                } else {
                    saveToPublicFolder(bitmap, fileName)
                }

                bitmap.recycle()
                saved

            } catch (e: Exception) {
                Log.e(TAG, "saveToGallery failed: ${e.message}")
                false
            }
        }
    }

    private fun saveViaMediaStore(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Boolean {
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/ShieldX")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        var uri: Uri? = null
        var outputStream: OutputStream? = null

        return try {
            uri = resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
            if (uri == null) {
                Log.e(TAG, "MediaStore insert returned null URI")
                return false
            }

            outputStream = resolver.openOutputStream(uri)
            if (outputStream == null) {
                Log.e(TAG, "Could not open output stream")
                return false
            }

            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.flush()

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)

            Log.d(TAG, "Saved via MediaStore: $fileName")
            true

        } catch (e: Exception) {
            Log.e(TAG, "MediaStore save failed: ${e.message}")
            uri?.let { resolver.delete(it, null, null) }
            false
        } finally {
            outputStream?.close()
        }
    }

    @Suppress("DEPRECATION")
    private fun saveToPublicFolder(bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val picturesDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES
            )
            val shieldxDir = File(picturesDir, "ShieldX").also { it.mkdirs() }
            val outputFile = File(shieldxDir, fileName)

            outputFile.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
                stream.flush()
            }

            Log.d(TAG, "Saved to public folder: ${outputFile.absolutePath}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Public folder save failed: ${e.message}")
            false
        }
    }
}