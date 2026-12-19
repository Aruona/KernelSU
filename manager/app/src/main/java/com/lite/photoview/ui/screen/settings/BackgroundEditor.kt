package com.lite.photoview.ui.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lite.photoview.R
import com.lite.photoview.ui.LocalUiMode
import com.lite.photoview.ui.UiMode
import com.lite.photoview.ui.component.liquid.LiquidPillButton
import com.lite.photoview.ui.component.liquid.LocalBackgroundBackdrop
import com.lite.photoview.ui.component.liquid.liquidSurface
import com.lite.photoview.ui.theme.isInDarkTheme
import com.lite.photoview.ui.viewmodel.BackgroundImage
import com.lite.photoview.ui.viewmodel.BackgroundViewModel
import com.lite.photoview.ui.viewmodel.MAX_BACKGROUND_BRIGHTNESS
import com.lite.photoview.ui.viewmodel.MAX_BACKGROUND_ZOOM
import com.lite.photoview.ui.viewmodel.MIN_BACKGROUND_BRIGHTNESS
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt

internal val LocalOpenBackgroundEditor = compositionLocalOf<() -> Unit> { {} }

@Composable
internal fun PerikaBackground(
    image: BackgroundImage?,
    surface: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (image == null) {
        Canvas(modifier.fillMaxSize().background(surface)) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.31f), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.20f),
                    radius = size.maxDimension * 0.76f,
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.17f), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.94f),
                    radius = size.maxDimension * 0.52f,
                )
            )
        }
    } else {
        BackgroundPicture(image, surface, modifier.fillMaxSize())
    }
}

@Composable
private fun BackgroundPicture(
    image: BackgroundImage,
    surface: Color,
    modifier: Modifier,
) {
    val bitmap = remember(image.bitmap) { image.bitmap.asImageBitmap() }
    Canvas(modifier) {
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        if (width <= 0 || height <= 0) return@Canvas
        val crop = image.crop(size.width / size.height)
        val left = crop.left.roundToInt().coerceIn(0, bitmap.width - 1)
        val top = crop.top.roundToInt().coerceIn(0, bitmap.height - 1)

        drawRect(surface)
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(left, top),
            srcSize = IntSize(
                crop.width.roundToInt().coerceIn(1, bitmap.width - left),
                crop.height.roundToInt().coerceIn(1, bitmap.height - top),
            ),
            dstSize = IntSize(width, height),
            filterQuality = FilterQuality.Medium,
        )
        val veil = if (image.brightness >= 0f) Color.White else Color.Black
        drawRect(veil.copy(alpha = abs(image.brightness)))
        drawRect(surface.copy(alpha = 0.30f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackgroundEditor(model: BackgroundViewModel, screenAspect: Float) {
    if (!model.editing) return
    val choosePicture = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.load(uri, screenAspect)
    }
    val dark = isInDarkTheme()
    val darkOrLightColors = if (dark) darkColorScheme() else lightColorScheme()
    val editorColors = if (LocalUiMode.current == UiMode.Miuix) {
        val theme = MiuixTheme.colorScheme
        darkOrLightColors.copy(
            primary = theme.primary,
            surface = theme.surface,
            onSurface = theme.onSurface,
        )
    } else MaterialTheme.colorScheme
    val effects = LocalBackgroundBackdrop.current != null

    Dialog(
        onDismissRequest = model::dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        MaterialTheme(colorScheme = editorColors) {
            val backdrop = if (effects) rememberLayerBackdrop() else null
            val shape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .padding(20.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clip(shape),
            ) {
                PerikaBackground(
                    image = null,
                    surface = editorColors.surface,
                    accent = editorColors.primary,
                    modifier = Modifier.matchParentSize()
                        .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                )
                CompositionLocalProvider(LocalBackgroundBackdrop provides backdrop) {
                    Column(
                        modifier = Modifier
                            .liquidSurface(shape, editorColors.surface, restingOpacity = 0.40f)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.background_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = editorColors.onSurface,
                        )
                        val draft = model.draft
                        if (draft != null) {
                            CropPreview(
                                draft = draft,
                                busy = model.busy,
                                surface = editorColors.surface,
                                onChange = model::edit,
                            )
                            Text(
                                text = stringResource(R.string.background_crop_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = editorColors.onSurface,
                            )
                            BackgroundSlider(
                                label = stringResource(R.string.background_zoom),
                                valueLabel = stringResource(R.string.background_percent, (draft.zoom * 100).roundToInt()),
                                value = draft.zoom,
                                range = 1f..MAX_BACKGROUND_ZOOM,
                                enabled = !model.busy,
                                onChange = { zoom -> model.edit { it.transform(zoom / it.zoom, 0f, 0f) } },
                            )
                            BackgroundSlider(
                                label = stringResource(R.string.background_brightness),
                                valueLabel = stringResource(R.string.background_percent, (draft.brightness * 100).roundToInt()),
                                value = draft.brightness,
                                range = MIN_BACKGROUND_BRIGHTNESS..MAX_BACKGROUND_BRIGHTNESS,
                                enabled = !model.busy,
                                onChange = { brightness -> model.edit { it.copy(brightness = brightness) } },
                            )
                        }
                        if (model.busy) {
                            CircularProgressIndicator(Modifier.size(28.dp).align(Alignment.CenterHorizontally))
                        }
                        model.error?.let { error ->
                            Text(stringResource(error), color = editorColors.error)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LiquidPillButton(
                                stringResource(R.string.background_choose),
                                onClick = { choosePicture.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                                enabled = !model.busy,
                            )
                            if (model.applied != null) {
                                LiquidPillButton(
                                    stringResource(R.string.background_reset),
                                    onClick = model::reset,
                                    enabled = !model.busy,
                                )
                            }
                            LiquidPillButton(
                                stringResource(android.R.string.cancel),
                                onClick = model::dismiss,
                                enabled = !model.busy,
                            )
                            if (draft != null) {
                                LiquidPillButton(
                                    stringResource(R.string.background_apply),
                                    onClick = model::apply,
                                    enabled = !model.busy,
                                    primary = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CropPreview(
    draft: BackgroundImage,
    busy: Boolean,
    surface: Color,
    onChange: ((BackgroundImage) -> BackgroundImage) -> Unit,
) {
    val changeDraft by rememberUpdatedState(onChange)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, 252.dp * draft.aspect)
        BackgroundPicture(
            image = draft,
            surface = surface,
            modifier = Modifier
                .width(width)
                .aspectRatio(draft.aspect)
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(draft.bitmap, busy) {
                    if (!busy) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (size.width > 0 && size.height > 0) {
                                changeDraft { it.transform(zoom, pan.x / size.width, pan.y / size.height) }
                            }
                        }
                    }
                },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackgroundSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val dragged by source.collectIsDraggedAsState()
    val press by animateFloatAsState(if (pressed || dragged) 1f else 0f, spring(0.70f, 520f))
    val sliderState = rememberSliderState(value, trackRange = range)
    sliderState.value = value
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            state = sliderState,
            onValueChange = onChange,
            enabled = enabled,
            interactionSource = source,
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics { contentDescription = label },
            thumb = {
                Box(
                    Modifier
                        .size(width = 28.dp, height = 20.dp)
                        .graphicsLayer {
                            scaleX = 1f + 0.14f * press
                            scaleY = 1f - 0.06f * press
                            alpha = if (enabled) 1f else 0.6f
                        }
                        .liquidSurface(CircleShape, Color.White, press = press, restingOpacity = 1f - 0.65f * press),
                )
            },
        )
    }
}
