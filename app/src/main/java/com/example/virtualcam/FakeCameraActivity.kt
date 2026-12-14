package com.example.virtualcam

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class FakeCameraActivity : AppCompatActivity() {

    private var outputUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { selectedUri: Uri? ->
        if (selectedUri == null) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return@registerForActivityResult
        }

        val targetUri = outputUri
        if (targetUri != null) {
            val copied = copyImageToUri(selectedUri, targetUri)
            setResult(if (copied) Activity.RESULT_OK else Activity.RESULT_CANCELED)
            finish()
        } else {
            val thumbnail = createThumbnailBitmap(selectedUri)
            if (thumbnail != null) {
                val resultIntent = Intent().putExtra("data", thumbnail)
                setResult(Activity.RESULT_OK, resultIntent)
            } else {
                setResult(Activity.RESULT_CANCELED)
            }
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        outputUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT)
        }

        pickImageLauncher.launch("image/*")
    }

    private fun copyImageToUri(sourceUri: Uri, destUri: Uri): Boolean {
        return try {
            val input = contentResolver.openInputStream(sourceUri) ?: return false
            val output = contentResolver.openOutputStream(destUri) ?: run {
                input.close()
                return false
            }
            input.use { inStream ->
                output.use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun createThumbnailBitmap(sourceUri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(sourceUri)?.use { stream ->
                val original = BitmapFactory.decodeStream(stream) ?: return null
                Bitmap.createScaledBitmap(original, 200, 200, true)
            }
        } catch (_: Exception) {
            null
        }
    }
}