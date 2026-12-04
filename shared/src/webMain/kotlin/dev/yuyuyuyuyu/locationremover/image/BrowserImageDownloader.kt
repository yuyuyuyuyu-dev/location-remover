package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import web.dom.document
import web.html.HtmlTagName
import web.timers.setTimeout
import web.url.URL

class BrowserImageDownloader : ImageDownloader {
    override suspend fun download(
        jpeg: ByteArray,
        fileName: String,
    ) {
        val objectUrl = URL.createObjectURL(jpeg.toJpegBlob())

        val link = document.createElement(HtmlTagName.a)
        link.download = fileName
        link.href = objectUrl
        link.click()

        // Revoking right away would pull the blob out from under a download the browser has not
        // started yet, so the URL is released only once it has had its turn.
        setTimeout({ URL.revokeObjectURL(objectUrl) })
    }
}

@Composable
actual fun rememberImageDownloader(): ImageDownloader = remember { BrowserImageDownloader() }
