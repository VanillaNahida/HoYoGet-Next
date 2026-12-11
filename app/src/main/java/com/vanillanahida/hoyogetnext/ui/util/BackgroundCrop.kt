package com.vanillanahida.hoyogetnext.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.yalantis.ucrop.UCrop
import com.yalantis.ucrop.UCropActivity
import java.io.File

/** Cropping is staged in cache; the applied background is only replaced after confirmation. */
object BackgroundCrop {
    fun output(context: Context) = File(context.cacheDir, "wallpaper-crop.jpg")

    fun intent(context: Context, source: Uri, width: Int, height: Int): Intent {
        val options = UCrop.Options().apply {
            setToolbarTitle("裁剪")
            setToolbarColor(Color.WHITE)
            setToolbarWidgetColor(Color.BLACK)
            setActiveControlsWidgetColor(Color.rgb(255, 109, 0))
            setRootViewBackgroundColor(Color.BLACK)
            setShowCropFrame(true)
            setShowCropGrid(true)
            setCropGridRowCount(2)
            setCropGridColumnCount(2)
            setFreeStyleCropEnabled(false)
            setHideBottomControls(false)
            setAllowedGestures(UCropActivity.ALL, UCropActivity.ALL, UCropActivity.ALL)
            setCompressionFormat(Bitmap.CompressFormat.JPEG)
            setCompressionQuality(95)
            setMaxBitmapSize(4096)
        }
        return UCrop.of(source, Uri.fromFile(output(context)))
            .withAspectRatio(width.coerceAtLeast(1).toFloat(), height.coerceAtLeast(1).toFloat())
            .withMaxResultSize(2160, 3840)
            .withOptions(options)
            .getIntent(context)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
