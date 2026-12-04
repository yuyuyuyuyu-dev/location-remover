package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.runtime.Composable

interface ImageDownloader {
    suspend fun download(
        jpeg: ByteArray,
        fileName: String,
    )
}

@Composable
expect fun rememberImageDownloader(): ImageDownloader
