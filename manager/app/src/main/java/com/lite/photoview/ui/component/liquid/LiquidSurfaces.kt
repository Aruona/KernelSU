package com.lite.photoview.ui.component.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lite.photoview.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.SwitchDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

internal val LocalBackgroundBackdrop = compositionLocalOf<Backdrop?> { null }
internal val LocalPerikaAppearance = compositionLocalOf { false }

@Composable
internal fun Modifier.liquidSurface(
    shape: Shape,
    tint: Color,
    backdrop: Backdrop? = LocalBackgroundBackdrop.current,
    press: Float = 0f,
    opticalDepth: Dp = 7.dp,
    restingOpacity: Float = 0.74f,
): Modifier {
    val dark = isInDarkTheme()
    val rim = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.46f else 0.97f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = if (dark) 0.22f else 0.58f),
        )
    )
    val surface = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                downscaleFactor = if (press > 0.05f) 2f else 4f
                vibrancy()
                blur(4.dp.toPx())
                val depth = opticalDepth.toPx()
                lens(
                    refractionHeight = depth * (1f + press * 0.40f),
                    refractionAmount = depth * (1f + press * 0.75f),
                    depthEffect = press > 0.05f,
                    chromaticAberration = if (press > 0.05f) press * 0.5f else 0f,
                )
            },
            onDrawSurface = { drawRect(tint.copy(alpha = tint.alpha * restingOpacity)) },
        )
    } else {
        Modifier.background(tint.copy(alpha = tint.alpha * restingOpacity), shape)
    }
    return this.then(surface).border(1.dp, rim, shape).clip(shape)
}

@Composable
internal fun LiquidCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(),
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    showIndication: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalPerikaAppearance.current
    Card(
        modifier = if (glass) modifier.liquidSurface(RoundedCornerShape(cornerRadius), colors.color) else modifier,
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
        colors = if (glass) colors.copy(color = Color.Transparent) else colors,
        pressFeedbackType = pressFeedbackType,
        showIndication = showIndication,
        onClick = onClick,
        onLongPress = onLongPress,
        content = content,
    )
}

@Composable
internal fun LiquidSwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val theme = MiuixTheme.colorScheme
    BasicComponent(
        title = title,
        summary = summary,
        onClick = { onCheckedChange(!checked) },
        role = Role.Switch,
        enabled = enabled,
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.align(Alignment.CenterVertically)
                    .liquidSurface(CircleShape, Color.Transparent, opticalDepth = 5.dp),
                colors = SwitchDefaults.switchColors(
                    checkedTrackColor = theme.primary.copy(alpha = 0.80f),
                    uncheckedTrackColor = theme.outline.copy(alpha = 0.56f),
                    checkedThumbColor = Color.White,
                    uncheckedThumbColor = Color.White,
                ),
            )
        },
    )
}

@Composable
internal fun LiquidPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.66f, 460f))
    Row(
        modifier
            .graphicsLayer {
                scaleX = 1f + 0.07f * press
                scaleY = 1f - 0.03f * press
                alpha = if (enabled) 1f else 0.48f
            }
            .liquidSurface(CircleShape, if (primary) colors.primaryContainer else colors.surfaceContainerHigh, press = press)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (primary) colors.onPrimaryContainer else colors.onSurface)
    }
}
