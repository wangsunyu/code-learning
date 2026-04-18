package com.example.day48

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import com.yalantis.ucrop.UCrop
import java.io.File

/**
 * Day 48 示例 1：Photo Picker 头像选择 + UCrop 裁剪
 * 演示如何在不申请存储权限的情况下选择图片并裁剪
 */
class AvatarActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { copyToPrivateAndCrop(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avatar)

        imageView = findViewById(R.id.imageView)
        findViewById<Button>(R.id.btnSelectAvatar).setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            val resultUri = UCrop.getOutput(data!!)
            imageView.setImageURI(resultUri)
        }
    }

    private fun copyToPrivateAndCrop(sourceUri: Uri) {
        val avatarFile = File(filesDir, "avatar/selected.jpg").apply {
            parentFile?.mkdirs()
        }
        contentResolver.openInputStream(sourceUri)?.use { input ->
            avatarFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val destinationUri = Uri.fromFile(File(filesDir, "avatar/cropped.jpg"))
        UCrop.of(Uri.fromFile(avatarFile), destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(300, 300)
            .start(this)
    }
}
