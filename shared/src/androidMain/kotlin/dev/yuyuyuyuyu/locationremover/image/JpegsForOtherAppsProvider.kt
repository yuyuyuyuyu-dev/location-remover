package dev.yuyuyuyuyu.locationremover.image

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class JpegsForOtherAppsProvider : FileProvider()

internal fun Context.exposeToOtherApps(
    jpeg: ByteArray,
    fileName: String,
): Uri {
    val directory = File(cacheDir, DIRECTORY_NAME).apply { mkdirs() }
    val file = File(directory, fileName).apply { writeBytes(jpeg) }

    return FileProvider.getUriForFile(this, "$packageName.$AUTHORITY_SUFFIX", file)
}

internal const val JPEG_MIME_TYPE = "image/jpeg"

private const val DIRECTORY_NAME = "jpegs_for_other_apps"
private const val AUTHORITY_SUFFIX = "jpegsforotherapps"
