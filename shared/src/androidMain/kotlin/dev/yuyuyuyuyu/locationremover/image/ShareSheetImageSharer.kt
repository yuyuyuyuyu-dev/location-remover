package dev.yuyuyuyuyu.locationremover.image

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ShareSheetImageSharer(
    private val context: Context,
) : ImageSharer {
    override suspend fun tryShare(
        jpeg: ByteArray,
        fileName: String,
    ): Boolean {
        val jpegUri = withContext(Dispatchers.IO) { context.exposeToOtherApps(jpeg = jpeg, fileName = fileName) }
        val sending =
            Intent(Intent.ACTION_SEND)
                .setType(JPEG_MIME_TYPE)
                .putExtra(Intent.EXTRA_STREAM, jpegUri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        context.startActivity(Intent.createChooser(sending, null))
        return true
    }
}

@Composable
actual fun rememberImageSharer(): ImageSharer {
    val context = LocalContext.current

    return remember(context) { ShareSheetImageSharer(context = context) }
}
