package com.adriangl.pict2cam.imagepicker

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.adriangl.pict2cam.R
import com.adriangl.pict2cam.extensions.getImageCaptureOutputUri
import com.adriangl.pict2cam.extensions.isImageCaptureAction

class ImagePickerActivity : AppCompatActivity() {

    companion object {
        private const val PICK_IMAGE_REQUEST_CODE = 1234
        private const val WRITE_EXTERNAL_STORAGE_PERMISSION_REQUEST_CODE = 4321

        private const val INTENT_IMAGE_TYPE = "image/*"
        private const val CONTENT_SCHEME = "content"
    }

    private val outputUri: Uri? by lazy { intent.getImageCaptureOutputUri() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ImagePickerScreen()
        }

        overridePendingTransition(0, 0)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        setupImagePicker()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == Activity.RESULT_OK && requestCode == PICK_IMAGE_REQUEST_CODE && data?.data != null && outputUri != null) {
            try {
                contentResolver.openInputStream(data.data!!)?.use { input ->
                    contentResolver.openOutputStream(outputUri!!)?.use { output ->
                        input.copyTo(output)
                    }
                }
                setResult(Activity.RESULT_OK)
            } catch (e: Exception) {
                setResult(Activity.RESULT_CANCELED)
            }
            finish()
        } else {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int,
                                            permissions: Array<String>,
                                            grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            WRITE_EXTERNAL_STORAGE_PERMISSION_REQUEST_CODE ->
                if (grantResults.getOrNull(0) == PackageManager.PERMISSION_GRANTED) {
                    showImagePickerChooser()
                }
        }
    }

    private fun setupImagePicker() {
        if (intent.isImageCaptureAction()) {
            if (outputUri != null) {
                if (requestWriteExternalStoragePermission()) {
                    showImagePickerChooser()
                }
            } else {
                Toast.makeText(this, R.string.image_picker_invalid_uri_error, Toast.LENGTH_LONG).show()
                finish()
            }
        } else {
            Toast.makeText(this, R.string.image_picker_invalid_intent_error, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun requestWriteExternalStoragePermission(): Boolean {
        if (outputUri?.scheme == CONTENT_SCHEME) return true

        if (!isWriteExternalPermissionGranted()) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )) {
                AlertDialog.Builder(this)
                    .setMessage(R.string.image_picker_write_external_rationale_message)
                    .setPositiveButton(
                    R.string.image_picker_write_external_rationale_action_allow
                ) { _, _ ->
                        ActivityCompat.requestPermissions(
                            this@ImagePickerActivity,
                            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                            WRITE_EXTERNAL_STORAGE_PERMISSION_REQUEST_CODE
                        )
                    }
                    .show()

                return false
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    WRITE_EXTERNAL_STORAGE_PERMISSION_REQUEST_CODE
                )

                return false
            }
        } else {
            return true
        }
    }

    private fun showImagePickerChooser() {
        val intent = Intent().apply {
            type = INTENT_IMAGE_TYPE
            action = Intent.ACTION_GET_CONTENT
        }

        @Suppress("DEPRECATION")
        startActivityForResult(
            Intent.createChooser(intent, getString(R.string.image_picker_chooser_title)),
            PICK_IMAGE_REQUEST_CODE
        )
    }

    private fun isWriteExternalPermissionGranted() =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
}
