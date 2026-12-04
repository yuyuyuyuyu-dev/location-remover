package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import dev.yuyuyuyuyu.locationremover.MainActivity
import dev.yuyuyuyuyu.locationremover.testing.Folder
import dev.yuyuyuyuyu.locationremover.testing.Gallery
import dev.yuyuyuyuyu.locationremover.testing.hasLocation
import dev.yuyuyuyuyu.locationremover.testing.isPicture
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class DownloadingTest {
    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    @After
    fun closeTheApp() {
        scenario.close()
    }

    @Test
    fun `should ask where to save a JPEG file named image jpg`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = DOWNLOAD)

        // Assert
        val saveRequest = nextRequestForResult()
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, saveRequest.action)
        assertEquals("image/jpeg", saveRequest.type)
        assertEquals("image.jpg", saveRequest.getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `should save the picture the location was removed from`() {
        // Arrange
        openTheAppWithLocationRemoved()
        val savedFile = Folder.prepareFile()
        click(text = DOWNLOAD)

        // Act
        answer(
            request = nextRequestForResult(),
            resultCode = Activity.RESULT_OK,
            result = Intent().setData(savedFile.uri),
        )

        // Assert
        composeTestRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) { savedFile.bytes().isNotEmpty() }
        assertTrue(savedFile.bytes().isPicture())
        assertFalse(savedFile.bytes().hasLocation())
    }

    @Test
    fun `should save nothing when no file is chosen`() {
        // Arrange
        openTheAppWithLocationRemoved()
        val savedFile = Folder.prepareFile()
        click(text = DOWNLOAD)

        // Act
        answer(request = nextRequestForResult(), resultCode = Activity.RESULT_CANCELED, result = null)
        composeTestRule.waitForIdle()

        // Assert
        assertArrayEquals(ByteArray(0), savedFile.bytes())
    }

    private fun openTheAppWithLocationRemoved() {
        val pictureUri = Gallery.publish(jpeg = pictureWithLocation())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        click(text = SELECT_AN_IMAGE)
        answer(request = nextRequestForResult(), resultCode = Activity.RESULT_OK, result = Intent().setData(pictureUri))
        click(text = REMOVE_LOCATION)
    }

    private fun click(text: String) {
        composeTestRule.waitUntilAtLeastOneExists(matcher = hasText(text), timeoutMillis = TIMEOUT_MILLIS)
        composeTestRule.onNodeWithText(text).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    private fun nextRequestForResult(): Intent {
        var request: Intent? = null
        scenario.onActivity { activity ->
            request = checkNotNull(shadowOf(activity).nextStartedActivityForResult).intent
        }
        return checkNotNull(request)
    }

    private fun answer(
        request: Intent,
        resultCode: Int,
        result: Intent?,
    ) {
        scenario.onActivity { activity -> shadowOf(activity).receiveResult(request, resultCode, result) }
    }

    private companion object {
        private const val SELECT_AN_IMAGE = "画像を選択"
        private const val REMOVE_LOCATION = "位置情報を削除"
        private const val DOWNLOAD = "ダウンロード"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
