package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.runtime.Composable

interface ImageSharer {
    suspend fun tryShare(
        jpeg: ByteArray,
        fileName: String,
    ): Boolean
}

@Composable
expect fun rememberImageSharer(): ImageSharer
