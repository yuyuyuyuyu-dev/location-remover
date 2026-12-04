package dev.yuyuyuyuyu.locationremover.ui.locationRemover

import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.yuyuyuyuyu.locationremover.image.ImageCopier
import dev.yuyuyuyuyu.locationremover.image.ImageDownloader
import dev.yuyuyuyuyu.locationremover.image.ImagePicker
import dev.yuyuyuyuyu.locationremover.image.ImageSharer
import dev.yuyuyuyuyu.locationremover.image.withoutLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocationRemoverViewModel(
    private val imagePicker: ImagePicker,
    private val imageDownloader: ImageDownloader,
    private val imageCopier: ImageCopier,
    private val imageSharer: ImageSharer,
    private val uriHandler: UriHandler,
    sharedJpeg: ByteArray? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LocationRemoverUiState(selectedJpeg = sharedJpeg))
    val uiState: StateFlow<LocationRemoverUiState> = _uiState.asStateFlow()

    fun onSelectImageButtonClicked() {
        viewModelScope.launch {
            val selectedJpeg = imagePicker.pickJpegOrNull() ?: return@launch

            // The result of the previous image would otherwise stay on screen next to the newly
            // selected one, offering a download of something the user has moved on from.
            _uiState.update { it.copy(selectedJpeg = selectedJpeg, locationRemovedJpeg = null) }
        }
    }

    fun onRemoveLocationButtonClicked() {
        val selectedJpeg = _uiState.value.selectedJpeg ?: return

        _uiState.update { it.copy(locationRemovedJpeg = selectedJpeg.withoutLocation()) }
    }

    fun onDownloadButtonClicked() {
        val locationRemovedJpeg = _uiState.value.locationRemovedJpeg ?: return

        viewModelScope.launch {
            imageDownloader.download(jpeg = locationRemovedJpeg, fileName = FILE_NAME)
        }
    }

    fun onCopyButtonClicked() {
        val locationRemovedJpeg = _uiState.value.locationRemovedJpeg ?: return

        viewModelScope.launch {
            if (imageCopier.tryCopy(locationRemovedJpeg)) {
                _uiState.update { it.copy(copiedMessageIsShown = true) }
            } else {
                _uiState.update { it.copy(copyingFailedDialogIsShown = true) }
            }
        }
    }

    fun onCopiedMessageShown() {
        _uiState.update { it.copy(copiedMessageIsShown = false) }
    }

    fun onCopyingFailedDialogDismissed() {
        _uiState.update { it.copy(copyingFailedDialogIsShown = false) }
    }

    fun onShareButtonClicked() {
        val locationRemovedJpeg = _uiState.value.locationRemovedJpeg ?: return

        viewModelScope.launch {
            if (!imageSharer.tryShare(locationRemovedJpeg, FILE_NAME)) {
                _uiState.update { it.copy(sharingIsNotSupportedDialogIsShown = true) }
            }
        }
    }

    fun onSharingIsNotSupportedDialogDismissed() {
        _uiState.update { it.copy(sharingIsNotSupportedDialogIsShown = false) }
    }

    fun onPostToXButtonClicked() {
        val locationRemovedJpeg = _uiState.value.locationRemovedJpeg ?: return

        viewModelScope.launch {
            if (imageCopier.tryCopy(locationRemovedJpeg)) {
                _uiState.update { it.copy(imageCopiedDialogIsShown = true) }
            } else {
                _uiState.update { it.copy(copyingFailedDialogIsShown = true) }
            }
        }
    }

    fun onOpenXButtonClicked() {
        _uiState.update { it.copy(imageCopiedDialogIsShown = false) }
        uriHandler.openUri(X_POST_URL)
    }

    fun onImageCopiedDialogDismissed() {
        _uiState.update { it.copy(imageCopiedDialogIsShown = false) }
    }

    private companion object {
        private const val FILE_NAME = "image.jpg"
        private const val X_POST_URL = "https://x.com/intent/post"
    }
}
