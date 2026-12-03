package dev.yuyuyuyuyu.locationremover.testing

import android.graphics.Bitmap
import android.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

fun picture(): ByteArray {
    val bitmap = Bitmap.createBitmap(16, 8, Bitmap.Config.ARGB_8888)

    return ByteArrayOutputStream()
        .also { bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        .toByteArray()
}

fun pictureRotatedClockwiseByExif(): ByteArray {
    val file = File.createTempFile("picture", ".jpg").apply { deleteOnExit() }
    file.writeBytes(picture())

    ExifInterface(file.path).apply {
        setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
        saveAttributes()
    }

    return file.readBytes()
}
