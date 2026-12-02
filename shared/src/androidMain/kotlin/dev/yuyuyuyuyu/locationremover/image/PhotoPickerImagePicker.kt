package dev.yuyuyuyuyu.locationremover.image

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import java.io.IOException

class PhotoPickerImagePicker(
    private val photoPickerLauncher: ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?>,
    private val pickedUris: Channel<Uri?>,
    private val contentResolver: ContentResolver,
) : ImagePicker {
    override suspend fun pickJpegOrNull(): ByteArray? {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(mediaType = PickVisualMedia.SingleMimeType(JPEG_MIME_TYPE)),
        )
        val pickedUri = pickedUris.receive() ?: return null

        return withContext(Dispatchers.IO) { readOrNull(uri = pickedUri) }
    }

    private fun readOrNull(uri: Uri): ByteArray? =
        try {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }

    private companion object {
        private const val JPEG_MIME_TYPE = "image/jpeg"
    }
}

@Composable
actual fun rememberImagePicker(): ImagePicker {
    val contentResolver = LocalContext.current.contentResolver
    val pickedUris = remember { Channel<Uri?>() }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(PickVisualMedia()) { pickedUri -> pickedUris.trySend(pickedUri) }

    return remember(photoPickerLauncher, pickedUris, contentResolver) {
        PhotoPickerImagePicker(
            photoPickerLauncher = photoPickerLauncher,
            pickedUris = pickedUris,
            contentResolver = contentResolver,
        )
    }
}
