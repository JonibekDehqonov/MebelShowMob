package com.mebelshow.core.presentation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/** Системный выбор фото (Android 11+ — свой, раньше — галерея): разрешение на чтение файлов не нужно. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val registry = (context.componentActivity() ?: return null).activityResultRegistry
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    // Ключ переживает поворот экрана: иначе ответ системы придёт уже никому.
    val key = rememberSaveable { "photo-picker-${Random.nextLong()}" }

    val launcher = remember(registry, key) {
        registry.register(key, ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri == null) {
                currentOnPicked(null)
            } else {
                scope.launch { currentOnPicked(withContext(Dispatchers.IO) { readJpeg(context, uri) }) }
            }
        }
    }
    DisposableEffect(launcher) { onDispose { launcher.unregister() } }

    return remember(launcher) {
        { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}

/**
 * Системная камера пишет снимок в наш файл в кэше. Путь всегда один и тот же:
 * если Android выгрузит приложение, пока открыта камера, ответ всё равно найдёт файл.
 * Разрешение CAMERA не нужно, пока его нет в манифесте. Если его туда добавят,
 * камера перестанет открываться без запроса этого разрешения.
 */
@Composable
internal actual fun rememberCameraCapture(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val registry = (context.componentActivity() ?: return null).activityResultRegistry
    // Для проверки в манифесте объявлено <queries> с IMAGE_CAPTURE.
    val hasCamera = remember(context) {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(context.packageManager) != null
    }
    if (!hasCamera) {
        return null
    }
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val key = rememberSaveable { "camera-capture-${Random.nextLong()}" }

    val launcher = remember(registry, key) {
        registry.register(key, ActivityResultContracts.TakePicture()) { saved: Boolean ->
            val file = cameraFile(context)
            if (!saved) {
                file.delete()
                currentOnPicked(null)
            } else {
                scope.launch {
                    currentOnPicked(withContext(Dispatchers.IO) { readJpeg(context, Uri.fromFile(file)).also { file.delete() } })
                }
            }
        }
    }
    DisposableEffect(launcher) { onDispose { launcher.unregister() } }

    return remember(launcher) {
        {
            val file = cameraFile(context).apply {
                parentFile?.mkdirs()
                delete()
            }
            try {
                launcher.launch(FileProvider.getUriForFile(context, context.packageName + PHOTO_PROVIDER_SUFFIX, file))
            } catch (_: ActivityNotFoundException) {
                // Камеру успели удалить или отключить — будто человек передумал.
                currentOnPicked(null)
            }
        }
    }
}

/** Совпадает с android:authorities провайдера в манифесте androidApp. */
private const val PHOTO_PROVIDER_SUFFIX = ".photos"

/** Папка — та же, что в res/xml/photo_paths.xml. */
private fun cameraFile(context: Context): File = File(File(context.cacheDir, "camera"), "photo-search.jpg")

private tailrec fun Context.componentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.componentActivity()
    else -> null
}

/** HEIC с iPhone и снимки «боком» тоже: ImageDecoder сам читает формат и поворот из EXIF. */
private fun readJpeg(context: Context, uri: Uri): PickedPhoto = try {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        decodeScaled(ImageDecoder.createSource(context.contentResolver, uri))
    } else {
        decodeScaledLegacy(context, uri)
    }

    bitmap?.let { PickedPhoto.Jpeg(it.toJpeg()) } ?: PickedPhoto.Unreadable
} catch (exception: CancellationException) {
    throw exception
} catch (_: Exception) {
    PickedPhoto.Unreadable
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
private fun decodeScaled(source: ImageDecoder.Source): Bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
    val size = info.size
    val scale = PHOTO_MAX_SIDE.toFloat() / max(size.width, size.height)
    if (scale < 1f) {
        decoder.setTargetSize((size.width * scale).roundToInt(), (size.height * scale).roundToInt())
    }
    // Программная картинка: аппаратную нельзя сжать в JPEG.
    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
}

private fun decodeScaledLegacy(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val longest = max(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) {
        return null
    }

    // Сначала грубо, в 2, 4, 8 раз: так целый снимок не попадает в память.
    var sample = 1
    while (longest / (sample * 2) >= PHOTO_MAX_SIDE) {
        sample *= 2
    }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null
    val scale = PHOTO_MAX_SIDE.toFloat() / max(decoded.width, decoded.height)

    return if (scale < 1f) {
        Bitmap.createScaledBitmap(decoded, (decoded.width * scale).roundToInt(), (decoded.height * scale).roundToInt(), true)
    } else {
        decoded
    }
}

private fun Bitmap.toJpeg(): ByteArray = ByteArrayOutputStream().use { output ->
    compress(Bitmap.CompressFormat.JPEG, PHOTO_JPEG_QUALITY, output)
    output.toByteArray()
}
