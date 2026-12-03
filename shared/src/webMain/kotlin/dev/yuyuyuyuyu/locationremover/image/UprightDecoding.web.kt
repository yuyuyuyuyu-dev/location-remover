package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap

actual fun ByteArray.decodeToUprightImageBitmap(): ImageBitmap = decodeToImageBitmap()
