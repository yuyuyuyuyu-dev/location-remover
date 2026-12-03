package dev.yuyuyuyuyu.locationremover.image

import androidx.compose.ui.graphics.ImageBitmap

expect fun ByteArray.decodeToUprightImageBitmap(): ImageBitmap
