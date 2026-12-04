package dev.yuyuyuyuyu.locationremover.nonspec

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.yuyuyuyuyu.locationremover.App
import dev.yuyuyuyuyu.locationremover.image.toJpegBlob
import dev.yuyuyuyuyu.locationremover.testing.CAMERA_MODEL
import dev.yuyuyuyuyu.locationremover.testing.FileDialog
import dev.yuyuyuyuyu.locationremover.testing.PICTURE_SIZE
import dev.yuyuyuyuyu.locationremover.testing.PLACE_NAME
import dev.yuyuyuyuyu.locationremover.testing.PictureSize
import dev.yuyuyuyuyu.locationremover.testing.ShareSheet
import dev.yuyuyuyuyu.locationremover.testing.VIDEO_LOCATION
import dev.yuyuyuyuyu.locationremover.testing.XMP_LOCATION
import dev.yuyuyuyuyu.locationremover.testing.awaitSharedFile
import dev.yuyuyuyuyu.locationremover.testing.cameraModelOrNull
import dev.yuyuyuyuyu.locationremover.testing.click
import dev.yuyuyuyuyu.locationremover.testing.containsText
import dev.yuyuyuyuyu.locationremover.testing.pictureFollowedByVideoWithLocation
import dev.yuyuyuyuyu.locationremover.testing.pictureRotatedClockwiseByExif
import dev.yuyuyuyuyu.locationremover.testing.pictureSize
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocationInXmp
import dev.yuyuyuyuyu.locationremover.testing.pictureWithPlaceNameInIptc
import dev.yuyuyuyuyu.locationremover.testing.pixels
import dev.yuyuyuyuyu.locationremover.testing.restoreBrowser
import locationremover.shared.generated.resources.Res
import locationremover.shared.generated.resources.remove_location
import locationremover.shared.generated.resources.select_an_image
import locationremover.shared.generated.resources.share
import web.blob.byteArray
import web.file.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class RemovingTest {
    @AfterTest
    fun restoreTheBrowser() = restoreBrowser()

    @Test
    fun `should keep the size of the picture`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureWithLocation())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertEquals(PICTURE_SIZE, sharedFile.pictureSize())
        }

    @Test
    fun `should keep the picture upright when Exif rotates it`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureRotatedClockwiseByExif())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertEquals(
                PictureSize(width = PICTURE_SIZE.height, height = PICTURE_SIZE.width),
                sharedFile.pictureSize(),
            )
        }

    @Test
    fun `should keep every pixel of the picture as it is`() =
        runComposeUiTest {
            // Arrange
            val picture = pictureWithLocation()
            openWithShareSheet(picture = picture)

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertContentEquals(picture.toJpegBlob().pixels(), sharedFile.pixels())
        }

    @Test
    fun `should keep the Exif other than the location`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureWithLocation())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertEquals(CAMERA_MODEL, sharedFile.byteArray().cameraModelOrNull())
        }

    @Test
    fun `should remove the location written in XMP`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureWithLocationInXmp())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertFalse(sharedFile.byteArray().containsText(XMP_LOCATION))
        }

    @Test
    fun `should remove the place name written in IPTC`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureWithPlaceNameInIptc())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertFalse(sharedFile.byteArray().containsText(PLACE_NAME))
        }

    @Test
    fun `should remove the video with a location that follows the picture`() =
        runComposeUiTest {
            // Arrange
            openWithShareSheet(picture = pictureFollowedByVideoWithLocation())

            // Act
            val sharedFile = removeLocationAndShare()

            // Assert
            assertFalse(sharedFile.byteArray().containsText(VIDEO_LOCATION))
        }

    private suspend fun ComposeUiTest.openWithShareSheet(picture: ByteArray) {
        FileDialog.choose(picture)
        ShareSheet.complete()
        setContent { App() }
        click(Res.string.select_an_image)
    }

    private suspend fun ComposeUiTest.removeLocationAndShare(): File {
        click(Res.string.remove_location)
        click(Res.string.share)
        return awaitSharedFile()
    }
}
