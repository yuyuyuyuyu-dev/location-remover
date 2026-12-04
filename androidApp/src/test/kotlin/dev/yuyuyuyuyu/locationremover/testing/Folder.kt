package dev.yuyuyuyuyu.locationremover.testing

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import org.robolectric.Robolectric
import java.io.File

object Folder {
    private const val AUTHORITY = "com.example.folder"

    fun prepareFile(): FolderFile {
        val file = File.createTempFile("saved", ".jpg").apply { deleteOnExit() }
        val provider = Robolectric.setupContentProvider(FolderProvider::class.java, AUTHORITY)
        provider.file = file

        return FolderFile(uri = Uri.parse("content://$AUTHORITY/saved.jpg"), file = file)
    }
}

class FolderFile(
    val uri: Uri,
    private val file: File,
) {
    fun bytes(): ByteArray = file.readBytes()
}

class FolderProvider : ContentProvider() {
    lateinit var file: File

    override fun onCreate(): Boolean = true

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))

    override fun getType(uri: Uri): String = "image/jpeg"

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
