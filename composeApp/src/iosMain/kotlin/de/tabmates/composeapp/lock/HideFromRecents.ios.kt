package de.tabmates.composeapp.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.uikit.LocalUIViewController
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIColor
import platform.UIKit.UISceneActivationStateForegroundInactive
import platform.UIKit.UISceneDidActivateNotification
import platform.UIKit.UISceneWillDeactivateNotification
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelAlert
import platform.UIKit.UIWindowScene
import platform.darwin.NSObjectProtocol

@Composable
actual fun HideFromRecents(
    isHidden: Boolean,
    coverColor: Color,
) {
    val viewController = LocalUIViewController.current
    val cover = remember(viewController) { SceneCover(viewController) }
    DisposableEffect(cover) {
        cover.start()
        onDispose { cover.stop() }
    }
    SideEffect {
        cover.color = coverColor
        cover.isEnabled = isHidden
    }
}

/**
 * Covers the app with a plain window from the moment it stops being active, which is before the
 * app switcher shows it, until it is active again.
 *
 * It is a window of its own because dialogs are not necessarily part of the app's view.
 */
private class SceneCover(
    private val viewController: UIViewController,
) {
    var color: Color = Color.White

    // Switching this off leaves a visible cover alone. Coming back locks the app, and uncovering it
    // right then could show the old screen until the lock screen is drawn.
    var isEnabled: Boolean = false
        set(value) {
            val isTurnedOn = value && !field
            field = value
            // Face ID's own prompt makes the app inactive, so unlocking can happen in that state.
            if (isTurnedOn && scene?.activationState == UISceneActivationStateForegroundInactive) show()
        }

    private val scene: UIWindowScene?
        get() = viewController.view.window?.windowScene

    private var window: UIWindow? = null
    private var observers: List<NSObjectProtocol> = emptyList()

    fun start() {
        observers =
            listOf(
                observe(UISceneWillDeactivateNotification) { if (isEnabled) show() },
                observe(UISceneDidActivateNotification) { hide() },
            )
    }

    fun stop() {
        observers.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
        observers = emptyList()
        hide()
    }

    private fun observe(
        name: String?,
        onEvent: () -> Unit,
    ): NSObjectProtocol =
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = name,
            `object` = null,
            queue = null,
        ) { notification: NSNotification? ->
            // An iPad can show several windows of the app; only react to the own one.
            if (notification?.`object` == scene) onEvent()
        }

    private fun show() {
        val currentScene = scene ?: return
        if (window != null) return
        window =
            UIWindow(windowScene = currentScene).apply {
                rootViewController = UIViewController().apply { view.backgroundColor = color.toUIColor() }
                windowLevel = UIWindowLevelAlert + 1
                hidden = false
            }
    }

    private fun hide() {
        window?.hidden = true
        window = null
    }
}

private fun Color.toUIColor(): UIColor =
    UIColor(red = red.toDouble(), green = green.toDouble(), blue = blue.toDouble(), alpha = alpha.toDouble())
