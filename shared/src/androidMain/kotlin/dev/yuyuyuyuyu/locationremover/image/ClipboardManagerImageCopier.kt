package dev.yuyuyuyuyu.locationremover.image

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class ClipboardManagerImageCopier(
    private val context: Context,
) : ImageCopier {
    override suspend fun tryCopy(jpeg: ByteArray): Boolean {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false

        return try {
            val jpegUri = withContext(Dispatchers.IO) { context.exposeToOtherApps(jpeg = jpeg, fileName = FILE_NAME) }
            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, FILE_NAME, jpegUri))
            true
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        private const val FILE_NAME = "image.jpg"
    }
}

@Composable
actual fun rememberImageCopier(): ImageCopier {
    val context = LocalContext.current

    return remember(context) { ClipboardManagerImageCopier(context = context) }
}
