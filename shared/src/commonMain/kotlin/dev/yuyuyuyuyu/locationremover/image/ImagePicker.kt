package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.runtime.Composable

interface ImagePicker {
    suspend fun pickJpegOrNull(): ByteArray?
}

@Composable
expect fun rememberImagePicker(): ImagePicker
