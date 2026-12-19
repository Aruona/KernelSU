package com.lite.photoview.ui.component.uninstalldialog

import androidx.compose.runtime.Composable
import com.lite.photoview.ui.LocalUiMode
import com.lite.photoview.ui.UiMode

@Composable
fun UninstallDialog(
    show: Boolean,
    onDismissRequest: () -> Unit
) {
    when (LocalUiMode.current) {
        UiMode.Miuix -> UninstallDialogMiuix(show, onDismissRequest)
        UiMode.Material -> UninstallDialogMaterial(show, onDismissRequest)
    }
}
