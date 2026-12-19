package com.lite.photoview.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.lite.photoview.ui.UiMode
import com.lite.photoview.ui.component.liquid.LocalBackgroundBackdrop
import com.lite.photoview.ui.component.liquid.LocalPerikaAppearance
import com.lite.photoview.ui.screen.settings.BackgroundEditor
import com.lite.photoview.ui.screen.settings.LocalOpenBackgroundEditor
import com.lite.photoview.ui.screen.settings.PerikaBackground
import com.lite.photoview.ui.viewmodel.BackgroundViewModel
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PerikaTheme(
    appSettings: AppSettings,
    uiMode: UiMode,
    background: BackgroundViewModel,
    content: @Composable () -> Unit,
) {
    KernelSUTheme(appSettings, uiMode) {
        val context = LocalContext.current
        val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
        var powerSave by remember(powerManager) { mutableStateOf(powerManager?.isPowerSaveMode == true) }
        DisposableEffect(context, powerManager) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    powerSave = powerManager?.isPowerSaveMode == true
                }
            }
            ContextCompat.registerReceiver(
                context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            powerSave = powerManager?.isPowerSaveMode == true
            onDispose { context.unregisterReceiver(receiver) }
        }

        val enableBlur = LocalEnableBlur.current && !powerSave && isRuntimeShaderSupported()
        val backdrop = if (enableBlur) rememberLayerBackdrop() else null
        val surface = if (uiMode == UiMode.Miuix) MiuixTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer
        val accent = if (uiMode == UiMode.Miuix) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenAspect = if (maxWidth.value > 0f && maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
            PerikaBackground(
                image = background.applied,
                surface = surface,
                accent = accent,
                modifier = Modifier.matchParentSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            )
            CompositionLocalProvider(
                LocalBackgroundBackdrop provides backdrop,
                LocalPerikaAppearance provides true,
                LocalEnableBlur provides enableBlur,
                LocalOpenBackgroundEditor provides background::open,
            ) {
                content()
                BackgroundEditor(background, screenAspect)
            }
        }
    }
}
