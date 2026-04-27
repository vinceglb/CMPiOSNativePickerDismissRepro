package org.example.project.cpmiosnativepickerdismissrepo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import platform.Photos.PHPhotoLibrary.Companion.sharedPhotoLibrary
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    MaterialTheme {
        val coroutineScope = rememberCoroutineScope()
        val sheetState = rememberModalBottomSheetState()

        var showSheet by remember { mutableStateOf(false) }
        var launchPickerAfterSheetDismiss by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf("No picker launched yet.") }

        fun launchNativePicker(source: String) {
            status = "Launching native PHPicker from $source..."
            val presenter = UIApplication.sharedApplication.topMostViewController()
            if (presenter == null) {
                status = "No UIApplication presenter found."
            } else {
                presenter.presentNativePhotoPicker { result ->
                    status = result
                }
            }
        }

        LaunchedEffect(showSheet, launchPickerAfterSheetDismiss) {
            if (!showSheet && launchPickerAfterSheetDismiss) {
                launchPickerAfterSheetDismiss = false
                launchNativePicker("after sheet dismiss")
            }
        }

        Surface {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .safeContentPadding()
                    .padding(20.dp),
            ) {
                Text(
                    text = "CMP iOS PHPicker dismissal repro",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )

                Text(
                    text = "This screen launches a native PHPickerViewController from Compose UI. " +
                        "Compare a stable button, a sheet-closing launch, and a delayed launch after the sheet is gone.",
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { launchNativePicker("stable screen") },
                ) {
                    Text("Launch picker from stable screen")
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showSheet = true },
                ) {
                    Text("Open Compose bottom sheet")
                }

                Text(
                    text = status,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (showSheet) {
            ModalBottomSheet(
                sheetState = sheetState,
                onDismissRequest = { showSheet = false },
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 32.dp),
                ) {
                    Text(
                        text = "Bottom sheet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            coroutineScope.launch {
                                sheetState.hide()
                                showSheet = false
                                launchNativePicker("closing sheet")
                            }
                        },
                    ) {
                        Text("Launch while closing sheet")
                    }

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            launchPickerAfterSheetDismiss = true
                            coroutineScope.launch {
                                sheetState.hide()
                                showSheet = false
                            }
                        },
                    ) {
                        Text("Launch after sheet is dismissed")
                    }
                }
            }
        }
    }
}

private object NativePhotoPickerRetainer {
    var delegate: NativePhotoPickerDelegate? = null
}

private class NativePhotoPickerDelegate(
    private val onResult: (String) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(
        picker: PHPickerViewController,
        didFinishPicking: List<*>,
    ) {
        picker.dismissViewControllerAnimated(true, null)
        onResult("Picker finished with ${didFinishPicking.filterIsInstance<PHPickerResult>().size} item(s).")
        NativePhotoPickerRetainer.delegate = null
    }
}

private fun UIViewController.presentNativePhotoPicker(onResult: (String) -> Unit) {
    val configuration = PHPickerConfiguration(sharedPhotoLibrary()).apply {
        filter = PHPickerFilter.imagesFilter
        selectionLimit = 1
    }

    val picker = PHPickerViewController(configuration = configuration)
    NativePhotoPickerRetainer.delegate = NativePhotoPickerDelegate(onResult)
    picker.delegate = NativePhotoPickerRetainer.delegate

    presentViewController(
        viewControllerToPresent = picker,
        animated = true,
        completion = null,
    )
}

private fun UIApplication.topMostViewController(): UIViewController? {
    val keyWindow = connectedScenes
        .filterIsInstance<UIWindowScene>()
        .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
        ?.keyWindow

    var topController = keyWindow?.rootViewController
    while (topController?.presentedViewController != null) {
        topController = topController.presentedViewController
    }

    return topController
}
