package dev.yuyuyuyuyu.locationremover.testing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import java.io.ByteArrayInputStream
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

fun pictureWithLocation(): ByteArray {
    val file = File.createTempFile("picture", ".jpg").apply { deleteOnExit() }
    file.writeBytes(picture())

    ExifInterface(file.path).apply {
        setAttribute(ExifInterface.TAG_GPS_LATITUDE, "35/1,39/1,3096/100")
        setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "139/1,44/1,4344/100")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E")
        saveAttributes()
    }

    return file.readBytes()
}

fun ByteArray.hasLocation(): Boolean = ExifInterface(ByteArrayInputStream(this)).getLatLong(FloatArray(2))

fun ByteArray.isPicture(): Boolean = BitmapFactory.decodeByteArray(this, 0, size) != null
