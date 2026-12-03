package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import dev.yuyuyuyuyu.locationremover.MainActivity
import dev.yuyuyuyuyu.locationremover.testing.Gallery
import dev.yuyuyuyuyu.locationremover.testing.picture
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RemovingTest {
    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @After
    fun closeTheApp() {
        scenario.close()
    }

    @Test
    fun `should show the picture the location was removed from`() {
        // Arrange
        val pictureUri = Gallery.publish(jpeg = picture())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        click(text = SELECT_AN_IMAGE)
        answerPhotoPicker(result = Intent().setData(pictureUri))

        // Act
        click(text = REMOVE_LOCATION)

        // Assert
        composeTestRule.waitUntilAtLeastOneExists(
            matcher = hasContentDescription(LOCATION_REMOVED_IMAGE),
            timeoutMillis = TIMEOUT_MILLIS,
        )
    }

    private fun click(text: String) {
        composeTestRule.waitUntilAtLeastOneExists(matcher = hasText(text), timeoutMillis = TIMEOUT_MILLIS)
        composeTestRule.onNodeWithText(text).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    private fun answerPhotoPicker(result: Intent) {
        scenario.onActivity { activity ->
            val photoPicker = shadowOf(activity)
            val photoPickerRequest = checkNotNull(photoPicker.nextStartedActivityForResult).intent
            photoPicker.receiveResult(photoPickerRequest, Activity.RESULT_OK, result)
        }
    }

    private companion object {
        private const val SELECT_AN_IMAGE = "画像を選択"
        private const val REMOVE_LOCATION = "位置情報を削除"
        private const val LOCATION_REMOVED_IMAGE = "位置情報を削除した画像"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
