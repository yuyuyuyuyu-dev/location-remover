package dev.yuyuyuyuyu.locationremover.nonspec

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.yuyuyuyuyu.locationremover.MainActivity
import dev.yuyuyuyuyu.locationremover.testing.FileProviderRoots
import dev.yuyuyuyuyu.locationremover.testing.Gallery
import dev.yuyuyuyuyu.locationremover.testing.hasLocation
import dev.yuyuyuyuyu.locationremover.testing.isPicture
import dev.yuyuyuyuyu.locationremover.testing.pictureWithLocation
import org.junit.After
import org.junit.Assert.assertEquals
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
class SharingTest {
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
    fun `should share the picture the location was removed from`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = SHARE)

        // Assert
        val sharedPicture = read(uri = sharedUri(sending = awaitSending()))
        assertTrue(sharedPicture.isPicture())
        assertFalse(sharedPicture.hasLocation())
    }

    @Test
    fun `should share a JPEG file named image jpg`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = SHARE)

        // Assert
        val sending = awaitSending()
        assertEquals("image/jpeg", sending.type)
        assertEquals("image.jpg", displayName(uri = sharedUri(sending = sending)))
    }

    @Test
    fun `should let the app shared to read the picture`() {
        // Arrange
        openTheAppWithLocationRemoved()

        // Act
        click(text = SHARE)

        // Assert
        val sending = awaitSending()
        assertTrue(sending.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    private fun awaitSending(): Intent {
        var chooser: Intent? = null
        composeTestRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            scenario.onActivity { activity -> chooser = shadowOf(activity).nextStartedActivity }
            chooser != null
        }
        val startedChooser = checkNotNull(chooser)
        assertEquals(Intent.ACTION_CHOOSER, startedChooser.action)

        val sending =
            checkNotNull(IntentCompat.getParcelableExtra(startedChooser, Intent.EXTRA_INTENT, Intent::class.java))
        assertEquals(Intent.ACTION_SEND, sending.action)
        return sending
    }

    private fun sharedUri(sending: Intent): Uri =
        checkNotNull(IntentCompat.getParcelableExtra(sending, Intent.EXTRA_STREAM, Uri::class.java))

    private fun read(uri: Uri): ByteArray {
        val stream = checkNotNull(context.contentResolver.openInputStream(uri))
        return stream.use { it.readBytes() }
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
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
            photoPicker.clearNextStartedActivities()
        }
    }

    private companion object {
        private const val SELECT_AN_IMAGE = "画像を選択"
        private const val REMOVE_LOCATION = "位置情報を削除"
        private const val SHARE = "シェアする"
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
