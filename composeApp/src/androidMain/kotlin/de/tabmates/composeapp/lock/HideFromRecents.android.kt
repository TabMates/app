package de.tabmates.composeapp.lock

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

@Composable
actual fun HideFromRecents(
    isHidden: Boolean,
    coverColor: Color,
) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity, isHidden, coverColor) {
        activity.setHiddenFromRecents(isHidden)
        if (isHidden) activity.setBlankPreviewColor(coverColor)
        onDispose { activity.setHiddenFromRecents(false) }
    }
}

/** Without this, the blank preview comes in the stock theme's colors instead of the app's. */
private fun Activity.setBlankPreviewColor(color: Color) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    setTaskDescription(
        ActivityManager.TaskDescription
            .Builder()
            .setBackgroundColor(color.toArgb())
            .setStatusBarColor(color.toArgb())
            .setNavigationBarColor(color.toArgb())
            .build(),
    )
}

private fun Activity.setHiddenFromRecents(isHidden: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        setRecentsScreenshotEnabled(!isHidden)
    } else if (isHidden) {
        // The only way before Android 13. It also blocks screenshots, which is why newer versions
        // do not use it.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
