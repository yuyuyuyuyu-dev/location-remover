package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.runtime.Composable

interface ImageCopier {
    suspend fun tryCopy(jpeg: ByteArray): Boolean
}

@Composable
expect fun rememberImageCopier(): ImageCopier
