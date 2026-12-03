package dev.yuyuyuyuyu.locationremover.nonspec

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.yuyuyuyuyu.locationremover.App
import dev.yuyuyuyuyu.locationremover.testing.FileDialog
import dev.yuyuyuyuyu.locationremover.testing.anotherPicture
import dev.yuyuyuyuyu.locationremover.testing.awaitSettled
import dev.yuyuyuyuyu.locationremover.testing.awaitUntil
import dev.yuyuyuyuyu.locationremover.testing.click
import dev.yuyuyuyuyu.locationremover.testing.isShown
import dev.yuyuyuyuyu.locationremover.testing.pictureRotatedClockwiseByExif
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import dev.yuyuyuyuyu.locationremover.testing.restoreBrowser
import locationremover.shared.generated.resources.Res
import locationremover.shared.generated.resources.remove_location
import locationremover.shared.generated.resources.select_an_image
import locationremover.shared.generated.resources.selected_image
import locationremover.shared.generated.resources.share
import org.jetbrains.compose.resources.getString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class PickingTest {
    @AfterTest
    fun restoreTheBrowser() = restoreBrowser()

    @Test
    fun `should not offer to remove the location when the file dialog is cancelled`() =
        runComposeUiTest {
            // Arrange
            FileDialog.cancel()
            setContent { App() }

            // Act
            click(Res.string.select_an_image)
            awaitUntil("the file dialog is closed") { FileDialog.closeCount() == 1 }
            awaitSettled()

            // Assert
            assertFalse(isShown(Res.string.remove_location))
        }

    @Test
    fun `should hide the previous result when another picture is selected`() =
        runComposeUiTest {
            // Arrange
            FileDialog.choose(pictureWithLocation())
            setContent { App() }
            click(Res.string.select_an_image)
            click(Res.string.remove_location)
            awaitUntil("the result is shown") { isShown(Res.string.share) }
            FileDialog.choose(anotherPicture())

            // Act
            click(Res.string.select_an_image)

            // Assert
            awaitUntil("the previous result is hidden") { !isShown(Res.string.share) }
        }

    @Test
    fun `should show the picture upright when Exif rotates it`() =
        runComposeUiTest {
            // Arrange
            FileDialog.choose(pictureRotatedClockwiseByExif())
            setContent { App() }

            // Act
            click(Res.string.select_an_image)
            awaitUntil("the picture is shown") { isShown(Res.string.remove_location) }
            awaitSettled()

            // Assert
            val shownPicture =
                onNodeWithContentDescription(getString(Res.string.selected_image)).fetchSemanticsNode().size
            assertTrue(shownPicture.height > shownPicture.width, "The picture is shown as $shownPicture.")
        }
}
