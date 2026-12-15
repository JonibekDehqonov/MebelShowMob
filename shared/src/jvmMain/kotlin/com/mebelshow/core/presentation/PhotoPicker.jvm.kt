package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.max
import kotlin.math.roundToInt

/** На компьютере — обычное окно выбора файла. Это сборка для разработки, а не для покупателей. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? {
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)

    return remember {
        {
            val dialog = FileDialog(null as Frame?, null, FileDialog.LOAD).apply {
                setFilenameFilter { _, name -> name.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp") }
                isVisible = true
            }
            val file = dialog.file?.let { File(dialog.directory, it) }

            if (file == null) {
                currentOnPicked(null)
            } else {
                scope.launch { currentOnPicked(withContext(Dispatchers.IO) { readJpeg(file) }) }
            }
        }
    }
}

private fun readJpeg(file: File): PickedPhoto {
    val image = runCatching { ImageIO.read(file) }.getOrNull() ?: return PickedPhoto.Unreadable
    val scale = minOf(1f, PHOTO_MAX_SIDE.toFloat() / max(image.width, image.height))
    val width = (image.width * scale).roundToInt()
    val height = (image.height * scale).roundToInt()
    // В JPEG нет прозрачности: рисуем на обычной картинке без неё.
    val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    scaled.createGraphics().apply {
        setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        drawImage(image, 0, 0, width, height, null)
        dispose()
    }

    val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
    val output = ByteArrayOutputStream()
    ImageIO.createImageOutputStream(output).use { stream ->
        writer.output = stream
        val parameters = writer.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = PHOTO_JPEG_QUALITY / 100f
        }
        writer.write(null, IIOImage(scaled, null, null), parameters)
    }
    writer.dispose()

    return PickedPhoto.Jpeg(output.toByteArray())
}

/** На компьютере камеры нет: остаётся выбор файла. */
@Composable
internal actual fun rememberCameraCapture(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? = null
