package dev.yuyuyuyuyu.locationremover.image

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import java.io.IOException

class CreateDocumentImageDownloader(
    private val createDocumentLauncher: ManagedActivityResultLauncher<String, Uri?>,
    private val createdDocumentUris: Channel<Uri?>,
    private val contentResolver: ContentResolver,
) : ImageDownloader {
    override suspend fun download(
        jpeg: ByteArray,
        fileName: String,
    ) {
        createDocumentLauncher.launch(fileName)
        val createdDocumentUri = createdDocumentUris.receive() ?: return

        withContext(Dispatchers.IO) { tryWrite(jpeg = jpeg, uri = createdDocumentUri) }
    }

    private fun tryWrite(
        jpeg: ByteArray,
        uri: Uri,
    ) {
        try {
            contentResolver.openOutputStream(uri, "wt")?.use { it.write(jpeg) }
        } catch (_: IOException) {
        } catch (_: SecurityException) {
        }
    }
}

@Composable
actual fun rememberImageDownloader(): ImageDownloader {
    val contentResolver = LocalContext.current.contentResolver
    val createdDocumentUris = remember { Channel<Uri?>() }
    val createDocumentLauncher =
        rememberLauncherForActivityResult(CreateDocument(JPEG_MIME_TYPE)) { createdDocumentUri ->
            createdDocumentUris.trySend(createdDocumentUri)
        }

    return remember(createDocumentLauncher, createdDocumentUris, contentResolver) {
        CreateDocumentImageDownloader(
            createDocumentLauncher = createDocumentLauncher,
            createdDocumentUris = createdDocumentUris,
            contentResolver = contentResolver,
        )
    }
}
