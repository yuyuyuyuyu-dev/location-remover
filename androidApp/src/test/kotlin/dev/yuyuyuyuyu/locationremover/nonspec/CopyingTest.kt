package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Looper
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
import dev.yuyuyuyuyu.locationremover.testing.isPicture
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
class CopyingTest {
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
    fun `should copy the picture the location was removed from to the clipboard`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = COPY)

        // Assert
        awaitCopy()
        val copiedPicture = copiedPicture()
        assertTrue(copiedPicture.isPicture())
        assertFalse(copiedPicture.hasLocation())
    }

    @Test
    fun `should copy the picture as a JPEG`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = COPY)

        // Assert
        awaitCopy()
        assertTrue(checkNotNull(clipboard().primaryClipDescription).hasMimeType("image/jpeg"))
    }

    @Test
    fun `should tell that the picture was copied to the clipboard`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = COPY)

        // Assert
        composeTestRule.waitUntilAtLeastOneExists(
            matcher = hasText(COPIED_TO_CLIPBOARD),
            timeoutMillis = TIMEOUT_MILLIS,
        )
    }

    private fun awaitCopy() {
        composeTestRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            shadowOf(Looper.getMainLooper()).idle()
            clipboard().hasPrimaryClip()
        }
    }

    private fun clipboard(): ClipboardManager = checkNotNull(context.getSystemService(ClipboardManager::class.java))

    private fun copiedPicture(): ByteArray {
        val copiedUri = checkNotNull(clipboard().primaryClip).getItemAt(0).uri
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
        private const val COPY = "コピー"
        private const val COPIED_TO_CLIPBOARD = "クリップボードにコピーしました"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
