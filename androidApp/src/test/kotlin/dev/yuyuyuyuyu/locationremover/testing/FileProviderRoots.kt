package dev.yuyuyuyuyu.locationremover.testing

import androidx.core.content.FileProvider

object FileProviderRoots {
    fun forget() {
        val roots =
            FileProvider::class.java
                .getDeclaredField("sCache")
                .apply { isAccessible = true }
                .get(null)
        (roots as MutableMap<*, *>).clear()
    }
}
