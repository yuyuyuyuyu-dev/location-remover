package dev.yuyuyuyuyu.locationremover.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface

actual fun ByteArray.decodeToUprightImageBitmap(): ImageBitmap {
    val bitmap =
        checkNotNull(BitmapFactory.decodeByteArray(this, 0, size)) {
            "The picture cannot be decoded."
        }

    return bitmap.turnedUpright(exif = ExifInterface(inputStream())).asImageBitmap()
}

private fun Bitmap.turnedUpright(exif: ExifInterface): Bitmap {
    if (!exif.isFlipped && exif.rotationDegrees == 0) return this

    val uprighting =
        Matrix().apply {
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }

    return Bitmap.createBitmap(this, 0, 0, width, height, uprighting, true)
}
