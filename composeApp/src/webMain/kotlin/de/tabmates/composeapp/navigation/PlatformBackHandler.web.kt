package de.tabmates.composeapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import de.tabmates.composeapp.isIosHomeScreenApp
import kotlinx.browser.window
import org.w3c.dom.events.Event

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    if (remember { isIosHomeScreenApp() }) {
        EdgeSwipeBackHandler()
    } else {
        BrowserBackHandler(enabled, onBack)
    }
}

/**
 * Back for the app on the iOS home screen, which has no Back button, only the edge swipe.
 *
 * It must not touch the browser history: as soon as there is an entry to go back to, iOS answers
 * the swipe itself, by sliding the whole page away to a blank screen before the app shows again.
 * That looks like a reload, even on the start screen. Without one iOS does nothing, and
 * [EdgeSwipeBackInput] handles the swipe inside the app. On the start screen it has no effect; a
 * web app cannot close itself on iOS.
 */
@Composable
private fun EdgeSwipeBackHandler() {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return
    DisposableEffect(dispatcher) {
        val input = EdgeSwipeBackInput()
        dispatcher.addInput(input)
        input.attach()
        onDispose {
            input.detach()
            dispatcher.removeInput(input)
        }
    }
}

/**
 * Bridges the browser Back button to the Nav3 back stack.
 *
 * On mount a sentinel history entry is pushed on top of the loaded page, so the first
 * Back press produces a `popstate` we can intercept instead of unloading the app. On
 * every `popstate` the sentinel is immediately re-pushed — this pins the app to the top
 * of the browser history, so Back can never navigate away from it (stay-in-app at the
 * root) — and then, when [enabled], [onBack] pops one screen off the Compose back stack.
 *
 * Re-pushing truncates any forward history, so the browser Forward button is intentionally
 * inert; in-app navigation does not sync the address bar (back-button integration only).
 */
@OptIn(ExperimentalWasmJsInterop::class)
@Composable
private fun BrowserBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(Unit) {
        // Arm the sentinel: an extra history entry above the loaded page.
        window.history.pushState(null, "", window.location.href)

        val listener: (Event) -> Unit = {
            // Re-arm first so the app is never popped off the browser history.
            window.history.pushState(null, "", window.location.href)
            if (currentEnabled) {
                currentOnBack()
            }
        }
        window.addEventListener("popstate", listener)

        onDispose {
            window.removeEventListener("popstate", listener)
        }
    }
}
