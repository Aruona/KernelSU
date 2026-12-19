package com.lite.photoview.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lite.photoview.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val MAX_BACKGROUND_ZOOM = 4f
internal const val MIN_BACKGROUND_BRIGHTNESS = -0.65f
internal const val MAX_BACKGROUND_BRIGHTNESS = 0.55f

internal data class BackgroundImage(
    val bitmap: Bitmap,
    val aspect: Float,
    val zoom: Float = 1f,
    val horizontal: Float = 0.5f,
    val vertical: Float = 0.5f,
    val brightness: Float = 0f,
) {
    fun crop(viewAspect: Float = aspect): BackgroundCrop {
        val width = minOf(bitmap.width.toFloat(), bitmap.height * aspect) / zoom
        val height = width / aspect
        val cropWidth = minOf(width, height * viewAspect)
        val cropHeight = minOf(height, width / viewAspect)
        return BackgroundCrop(
            left = (bitmap.width - width) * horizontal + (width - cropWidth) / 2f,
            top = (bitmap.height - height) * vertical + (height - cropHeight) / 2f,
            width = cropWidth,
            height = cropHeight,
        )
    }

    fun transform(scale: Float, deltaX: Float, deltaY: Float): BackgroundImage {
        val current = crop()
        val next = copy(zoom = (zoom * scale).coerceIn(1f, MAX_BACKGROUND_ZOOM))
        val crop = next.crop()
        fun position(center: Float, delta: Float, span: Float, imageSpan: Int): Float {
            val available = imageSpan - span
            return if (available > 0f) {
                ((center - delta * span - span / 2f) / available).coerceIn(0f, 1f)
            } else 0.5f
        }
        return next.copy(
            horizontal = position(current.left + current.width / 2f, deltaX, crop.width, bitmap.width),
            vertical = position(current.top + current.height / 2f, deltaY, crop.height, bitmap.height),
        )
    }
}

internal data class BackgroundCrop(val left: Float, val top: Float, val width: Float, val height: Float)

internal class BackgroundViewModel(private val app: Application) : AndroidViewModel(app) {
    private val file = AtomicFile(File(app.noBackupFilesDir, "perika-background"))

    var applied by mutableStateOf<BackgroundImage?>(null)
        private set
    var draft by mutableStateOf<BackgroundImage?>(null)
        private set
    var editing by mutableStateOf(false)
        private set
    var busy by mutableStateOf(true)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch {
            applied = withContext(Dispatchers.IO) { runCatching { read() }.getOrNull() }
            busy = false
        }
    }

    fun open() {
        if (busy) return
        draft = applied
        error = null
        editing = true
    }

    fun dismiss() {
        if (busy) return
        editing = false
        draft = null
        error = null
    }

    fun load(uri: Uri, aspect: Float) {
        if (!editing || busy) return
        busy = true
        error = null
        viewModelScope.launch {
            val image = withContext(Dispatchers.IO) {
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, uri)) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val size = info.size
                        val scale = 2560f / maxOf(size.width, size.height)
                        if (scale < 1f) {
                            decoder.setTargetSize(
                                (size.width * scale).roundToInt().coerceAtLeast(1),
                                (size.height * scale).roundToInt().coerceAtLeast(1),
                            )
                        }
                    }
                }.getOrNull()
            }
            if (image != null) {
                draft = BackgroundImage(image, aspect, brightness = draft?.brightness ?: 0f)
            } else {
                error = R.string.background_load_error
            }
            busy = false
        }
    }

    fun edit(update: (BackgroundImage) -> BackgroundImage) {
        if (busy || !editing) return
        draft = draft?.let(update)
    }

    fun apply() {
        draft?.let(::save)
    }

    fun reset() = save(null)

    private fun save(image: BackgroundImage?) {
        if (busy || !editing) return
        busy = true
        error = null
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { runCatching { write(image) }.isSuccess }
            busy = false
            if (saved) {
                applied = image
                dismiss()
            } else {
                error = R.string.background_save_error
            }
        }
    }

    private fun read(): BackgroundImage? {
        return DataInputStream(file.openRead().buffered()).use { input ->
            if (input.readInt() != 1 || !input.readBoolean()) return@use null
            val aspect = input.readFloat()
            val zoom = input.readFloat()
            val horizontal = input.readFloat()
            val vertical = input.readFloat()
            val brightness = input.readFloat()
            if (!aspect.isFinite() || aspect <= 0f || zoom !in 1f..MAX_BACKGROUND_ZOOM ||
                horizontal !in 0f..1f || vertical !in 0f..1f || !brightness.isFinite() ||
                abs(brightness) > 1f
            ) return@use null
            val bitmap = BitmapFactory.decodeStream(input) ?: return@use null
            BackgroundImage(bitmap, aspect, zoom, horizontal, vertical, brightness)
        }
    }

    private fun write(image: BackgroundImage?) {
        val stream = file.startWrite()
        try {
            val output = DataOutputStream(stream.buffered())
            output.writeInt(1)
            output.writeBoolean(image != null)
            if (image != null) {
                output.writeFloat(image.aspect)
                output.writeFloat(image.zoom)
                output.writeFloat(image.horizontal)
                output.writeFloat(image.vertical)
                output.writeFloat(image.brightness)
                if (!image.bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("Could not encode background")
                }
            }
            output.flush()
            file.finishWrite(stream)
        } catch (exception: Exception) {
            file.failWrite(stream)
            throw exception
        }
    }
}
