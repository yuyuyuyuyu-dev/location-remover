package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.yuyuyuyuyu.locationremover.MainActivity
import dev.yuyuyuyuyu.locationremover.testing.FileProviderRoots
import dev.yuyuyuyuyu.locationremover.testing.Gallery
import dev.yuyuyuyuyu.locationremover.testing.hasLocation
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostingToXTest {
    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun forgetTheAppDirectoriesOfThePreviousTest() {
        FileProviderRoots.forget()
    }

    @After
    fun closeTheApp() {
        scenario.close()
    }

    @Test
    fun `should open X with the picture the location was removed from on the clipboard`() {
        // Arrange
        openTheAppWithLocationRemoved()
        click(text = POST_TO_X)

        // Act
        clickInDialog(text = OPEN_X)

        // Assert
        val openedPage = checkNotNull(nextStartedActivity())
        assertEquals(Intent.ACTION_VIEW, openedPage.action)
        assertEquals("https://x.com/intent/post", openedPage.dataString)
        assertFalse(copiedPicture().hasLocation())
    }

    @Test
    fun `should not open X when cancel is clicked`() {
        // Arrange
        openTheAppWithLocationRemoved()
        click(text = POST_TO_X)

        // Act
        clickInDialog(text = CANCEL)

        // Assert
        assertNull(nextStartedActivity())
    }

    private fun nextStartedActivity(): Intent? {
        var started: Intent? = null
        scenario.onActivity { activity -> started = shadowOf(activity).nextStartedActivity }
        return started
    }

    private fun copiedPicture(): ByteArray {
        val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java))
        val copiedUri = checkNotNull(clipboard.primaryClip).getItemAt(0).uri
        return checkNotNull(context.contentResolver.openInputStream(copiedUri)).use { it.readBytes() }
    }

    private fun openTheAppWithLocationRemoved() {
        val pictureUri = Gallery.publish(jpeg = pictureWithLocation())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        click(text = SELECT_AN_IMAGE)
        answerPhotoPicker(result = Intent().setData(pictureUri))
        click(text = REMOVE_LOCATION)
    }

    private fun click(text: String) {
        composeTestRule.waitUntilAtLeastOneExists(matcher = hasText(text), timeoutMillis = TIMEOUT_MILLIS)
        composeTestRule.onNodeWithText(text).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    private fun clickInDialog(text: String) {
        composeTestRule.waitUntilAtLeastOneExists(matcher = hasText(text), timeoutMillis = TIMEOUT_MILLIS)
        composeTestRule.onNodeWithText(text).performClick()
        composeTestRule.waitForIdle()
    }

    private fun answerPhotoPicker(result: Intent) {
        scenario.onActivity { activity ->
            val photoPicker = shadowOf(activity)
            val photoPickerRequest = checkNotNull(photoPicker.nextStartedActivityForResult).intent
            photoPicker.receiveResult(photoPickerRequest, Activity.RESULT_OK, result)
            photoPicker.clearNextStartedActivities()
        }
    }

    private companion object {
        private const val SELECT_AN_IMAGE = "画像を選択"
        private const val REMOVE_LOCATION = "位置情報を削除"
        private const val POST_TO_X = "Xに投稿"
        private const val OPEN_X = "Xを開く"
        private const val CANCEL = "キャンセル"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
