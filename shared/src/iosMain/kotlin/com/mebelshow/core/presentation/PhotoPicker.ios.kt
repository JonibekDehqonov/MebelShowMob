@file:OptIn(ExperimentalForeignApi::class)

package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.math.max
import kotlin.math.min

/**
 * Системный выбор фото (PHPicker). Как и на Android, разрешений не просит:
 * приложение получает только выбранный снимок, а не всю галерею.
 */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    // iOS держит делегат слабой ссылкой: без remember его сразу соберёт сборщик мусора.
    val delegate = remember { GalleryDelegate(scope) { currentOnPicked(it) } }

    return remember(delegate) {
        {
            val configuration = PHPickerConfiguration().apply {
                filter = PHPickerFilter.imagesFilter
                selectionLimit = 1
            }
            val picker = PHPickerViewController(configuration).apply { this.delegate = delegate }
            topController()?.presentViewController(picker, animated = true, completion = null)
        }
    }
}

/**
 * Системная камера. Разрешение на камеру iOS спрашивает сама при первом снимке —
 * для этого в Info.plist приложения нужен ключ NSCameraUsageDescription, иначе iOS закроет приложение.
 */
@Composable
internal actual fun rememberCameraCapture(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? {
    val hasCamera = remember {
        UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)
    }
    if (!hasCamera) {
        return null
    }
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val delegate = remember { CameraDelegate(scope) { currentOnPicked(it) } }

    return remember(delegate) {
        {
            val picker = UIImagePickerController().apply {
                sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
                this.delegate = delegate
            }
            topController()?.presentViewController(picker, animated = true, completion = null)
        }
    }
}

private class GalleryDelegate(
    private val scope: CoroutineScope,
    private val onPicked: (PickedPhoto?) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val provider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider
        if (provider == null) {
            onPicked(null)
            return
        }

        // Данные, а не UIImage: так открываются и HEIC, и PNG, и снимки «боком».
        provider.loadDataRepresentationForTypeIdentifier(IMAGE_TYPE) { data, _ ->
            // Ответ приходит не в главном потоке — Compose вызываем через scope.
            scope.launch {
                onPicked(withContext(Dispatchers.Default) { data?.let { UIImage(data = it) }?.toPickedPhoto() ?: PickedPhoto.Unreadable })
            }
        }
    }
}

private class CameraDelegate(
    private val scope: CoroutineScope,
    private val onPicked: (PickedPhoto?) -> Unit,
) : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        if (image == null) {
            onPicked(PickedPhoto.Unreadable)
            return
        }

        scope.launch { onPicked(withContext(Dispatchers.Default) { image.toPickedPhoto() }) }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, completion = null)
        onPicked(null)
    }
}

private const val IMAGE_TYPE = "public.image"

/**
 * Уменьшает до [PHOTO_MAX_SIDE] и сжимает в JPEG. Рисование учитывает поворот
 * снимка, поэтому на сервер фото уходит уже «прямым».
 */
private fun UIImage.toPickedPhoto(): PickedPhoto {
    val (width, height) = size.useContents { width to height }
    if (width <= 0.0 || height <= 0.0) {
        return PickedPhoto.Unreadable
    }

    val scale = min(1.0, PHOTO_MAX_SIDE / max(width, height))
    val targetWidth = width * scale
    val targetHeight = height * scale
    // Масштаб 1: размер в точках равен размеру в пикселях, иначе на iPhone вышло бы в 3 раза больше.
    val format = UIGraphicsImageRendererFormat().apply {
        this.scale = 1.0
        opaque = true
    }
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight), format = format)
    val jpeg = renderer.JPEGDataWithCompressionQuality(PHOTO_JPEG_QUALITY / 100.0) { _ ->
        drawInRect(CGRectMake(0.0, 0.0, targetWidth, targetHeight))
    }

    return jpeg.toByteArray().takeIf { it.isNotEmpty() }?.let(PickedPhoto::Jpeg) ?: PickedPhoto.Unreadable
}

private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) {
        bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
    }
    return bytes
}
