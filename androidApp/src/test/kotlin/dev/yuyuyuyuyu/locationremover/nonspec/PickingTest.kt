package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import dev.yuyuyuyuyu.locationremover.MainActivity
import dev.yuyuyuyuyu.locationremover.testing.Gallery
import dev.yuyuyuyuyu.locationremover.testing.picture
import dev.yuyuyuyuyu.locationremover.testing.pictureRotatedClockwiseByExif
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PickingTest {
    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @After
    fun closeTheApp() {
        scenario.close()
    }

    @Test
    fun `should show the picture picked in the photo picker`() {
        // Arrange
        val pictureUri = Gallery.publish(jpeg = picture())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        clickSelectImageButton()

        // Act
        answerPhotoPicker(resultCode = Activity.RESULT_OK, result = Intent().setData(pictureUri))

        // Assert
        composeTestRule.waitUntilAtLeastOneExists(
            matcher = hasContentDescription(SELECTED_IMAGE),
            timeoutMillis = TIMEOUT_MILLIS,
        )
    }

    @Test
    fun `should not show any picture when the photo picker is closed without one`() {
        // Arrange
        scenario = ActivityScenario.launch(MainActivity::class.java)
        clickSelectImageButton()

        // Act
        answerPhotoPicker(resultCode = Activity.RESULT_CANCELED, result = null)
        composeTestRule.waitForIdle()

        // Assert
        composeTestRule.onNodeWithContentDescription(SELECTED_IMAGE).assertDoesNotExist()
    }

    @Test
    fun `should show the picture upright when Exif rotates it`() {
        // Arrange
        val pictureUri = Gallery.publish(jpeg = pictureRotatedClockwiseByExif())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        clickSelectImageButton()

        // Act
        answerPhotoPicker(resultCode = Activity.RESULT_OK, result = Intent().setData(pictureUri))
        composeTestRule.waitUntilAtLeastOneExists(
            matcher = hasContentDescription(SELECTED_IMAGE),
            timeoutMillis = TIMEOUT_MILLIS,
        )

        // Assert
        val shownPicture = composeTestRule.onNodeWithContentDescription(SELECTED_IMAGE).fetchSemanticsNode().size
        assertTrue("The picture is shown as $shownPicture.", shownPicture.height > shownPicture.width)
    }

    private fun clickSelectImageButton() {
        composeTestRule.waitUntilAtLeastOneExists(
            matcher = hasText(SELECT_AN_IMAGE),
            timeoutMillis = TIMEOUT_MILLIS,
        )
        composeTestRule.onNodeWithText(SELECT_AN_IMAGE).performClick()
        composeTestRule.waitForIdle()
    }

    private fun answerPhotoPicker(
        resultCode: Int,
        result: Intent?,
    ) {
        scenario.onActivity { activity ->
            val photoPicker = shadowOf(activity)
            val photoPickerRequest = checkNotNull(photoPicker.nextStartedActivityForResult).intent
            photoPicker.receiveResult(photoPickerRequest, resultCode, result)
        }
    }

    private companion object {
        private const val SELECT_AN_IMAGE = "画像を選択"
        private const val SELECTED_IMAGE = "選択した画像"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
