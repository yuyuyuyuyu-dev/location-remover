package dev.yuyuyuyuyu.locationremover.ui.locationRemover

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yuyuyuyuyu.locationremover.image.decodeToUprightImageBitmap
import locationremover.shared.generated.resources.Res
import locationremover.shared.generated.resources.cancel
import locationremover.shared.generated.resources.copied_to_clipboard
import locationremover.shared.generated.resources.copy
import locationremover.shared.generated.resources.copying_failed
import locationremover.shared.generated.resources.copying_may_not_be_supported
import locationremover.shared.generated.resources.download
import locationremover.shared.generated.resources.image_copied
import locationremover.shared.generated.resources.location_removed_image
import locationremover.shared.generated.resources.ok
import locationremover.shared.generated.resources.open_x
import locationremover.shared.generated.resources.paste_the_image_into_the_post
import locationremover.shared.generated.resources.please_select_an_image
import locationremover.shared.generated.resources.post_to_x
import locationremover.shared.generated.resources.remove_location
import locationremover.shared.generated.resources.select_an_image
import locationremover.shared.generated.resources.selected_image
import locationremover.shared.generated.resources.share
import locationremover.shared.generated.resources.sharing_is_not_supported
import locationremover.shared.generated.resources.supported_environments
import org.jetbrains.compose.resources.stringResource

@Composable
fun LocationRemoverScreen(
    viewModel: LocationRemoverViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val copiedMessage = stringResource(Res.string.copied_to_clipboard)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.please_select_an_image),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )

        Button(onClick = viewModel::onSelectImageButtonClicked) {
            Text(stringResource(Res.string.select_an_image))
        }

        uiState.selectedJpeg?.let { selectedJpeg ->
            JpegImage(
                jpeg = selectedJpeg,
                contentDescription = stringResource(Res.string.selected_image),
                modifier = Modifier.widthIn(max = 320.dp),
            )

            Button(onClick = viewModel::onRemoveLocationButtonClicked) {
                Text(stringResource(Res.string.remove_location))
            }
        }

        uiState.locationRemovedJpeg?.let { locationRemovedJpeg ->
            HorizontalDivider()

            JpegImage(
                jpeg = locationRemovedJpeg,
                contentDescription = stringResource(Res.string.location_removed_image),
                modifier = Modifier.widthIn(max = 640.dp),
            )

            LocationRemovedJpegActions(
                onDownloadButtonClicked = viewModel::onDownloadButtonClicked,
                onCopyButtonClicked = viewModel::onCopyButtonClicked,
                onShareButtonClicked = viewModel::onShareButtonClicked,
                onPostToXButtonClicked = viewModel::onPostToXButtonClicked,
            )
        }
    }

    if (uiState.copiedMessageIsShown) {
        LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(copiedMessage)
            viewModel.onCopiedMessageShown()
        }
    }

    LocationRemoverDialogs(uiState = uiState, viewModel = viewModel)
}

@Composable
private fun LocationRemoverDialogs(
    uiState: LocationRemoverUiState,
    viewModel: LocationRemoverViewModel,
) {
    if (uiState.copyingFailedDialogIsShown) {
        CopyingFailedDialog(onDismissRequest = viewModel::onCopyingFailedDialogDismissed)
    }

    if (uiState.sharingIsNotSupportedDialogIsShown) {
        SharingIsNotSupportedDialog(
            onDismissRequest = viewModel::onSharingIsNotSupportedDialogDismissed,
        )
    }

    if (uiState.imageCopiedDialogIsShown) {
        ImageCopiedDialog(
            onOpenXRequest = viewModel::onOpenXButtonClicked,
            onDismissRequest = viewModel::onImageCopiedDialogDismissed,
        )
    }
}

@Composable
private fun JpegImage(
    jpeg: ByteArray,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(jpeg) { jpeg.decodeToUprightImageBitmap() }

    Image(
        bitmap = imageBitmap,
        contentDescription = contentDescription,
        modifier = modifier.fillMaxWidth(),
        contentScale = ContentScale.FillWidth,
    )
}

@Composable
private fun LocationRemovedJpegActions(
    onDownloadButtonClicked: () -> Unit,
    onCopyButtonClicked: () -> Unit,
    onShareButtonClicked: () -> Unit,
    onPostToXButtonClicked: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(onClick = onDownloadButtonClicked) {
            Text(stringResource(Res.string.download))
        }

        Button(onClick = onCopyButtonClicked) {
            Text(stringResource(Res.string.copy))
        }

        Button(onClick = onShareButtonClicked) {
            Text(stringResource(Res.string.share))
        }

        Button(onClick = onPostToXButtonClicked) {
            Text(stringResource(Res.string.post_to_x))
        }
    }
}

@Composable
private fun CopyingFailedDialog(onDismissRequest: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.ok))
            }
        },
        title = { Text(stringResource(Res.string.copying_failed)) },
        text = { Text(stringResource(Res.string.copying_may_not_be_supported)) },
    )
}

@Composable
private fun SharingIsNotSupportedDialog(onDismissRequest: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.ok))
            }
        },
        title = { Text(stringResource(Res.string.sharing_is_not_supported)) },
        text = { Text(stringResource(Res.string.supported_environments)) },
    )
}

@Composable
private fun ImageCopiedDialog(
    onOpenXRequest: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onOpenXRequest) {
                Text(stringResource(Res.string.open_x))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.cancel))
            }
        },
        title = { Text(stringResource(Res.string.image_copied)) },
        text = { Text(stringResource(Res.string.paste_the_image_into_the_post)) },
    )
}
