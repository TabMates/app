package de.tabmates.composeapp.navigation

import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import kotlinx.browser.window
import org.w3c.dom.AddEventListenerOptions
import org.w3c.dom.events.Event
import org.w3c.dom.events.EventTarget
import org.w3c.dom.pointerevents.PointerEvent
import org.w3c.dom.pointerevents.PointerEventInit
import kotlin.math.abs

// Tuning defaults, in CSS pixels and milliseconds.
private const val EDGE_WIDTH = 24
private const val DRAG_SLOP = 8
private const val VELOCITY_PROJECTION_MS = 150

/**
 * Turns a swipe from the left screen edge into back events for Compose, so that `NavDisplay`,
 * dialogs and sheets follow the finger as they do with the Android back gesture.
 *
 * The listeners sit on the window in the capture phase: they see a touch before the Compose canvas
 * does, also while a dialog covers the screen. Once a touch turns out to be a back swipe, Compose
 * gets a `pointercancel` and no further events from it, so nothing below is pressed or scrolled.
 */
@OptIn(ExperimentalWasmJsInterop::class)
internal class EdgeSwipeBackInput : NavigationEventInput() {
    private class Swipe(
        val pointerId: Int,
        val target: EventTarget?,
        val startX: Int,
        val startY: Int,
    ) {
        var isBack = false
        var lastX = startX
        var lastTime = 0.0
        var velocity = 0.0
    }

    private var swipe: Swipe? = null
    private var canGoBack = false

    private val listeners: Map<String, (Event) -> Unit> =
        mapOf(
            "pointerdown" to { onDown(it as PointerEvent) },
            "pointermove" to { onMove(it as PointerEvent) },
            "pointerup" to { onEnd(it as PointerEvent, isCancelled = false) },
            "pointercancel" to { onEnd(it as PointerEvent, isCancelled = true) },
            // Only a cancelled touchmove keeps the browser from taking the touch over.
            "touchmove" to { if (swipe?.isBack == true && it.cancelable) it.preventDefault() },
        )

    fun attach() {
        listeners.forEach { (type, listener) ->
            window.addEventListener(type, listener, AddEventListenerOptions(passive = false, capture = true))
        }
    }

    fun detach() {
        listeners.forEach { (type, listener) -> window.removeEventListener(type, listener, true) }
        swipe = null
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        canGoBack = hasEnabledHandlers
    }

    private fun onDown(event: PointerEvent) {
        if (swipe != null || !canGoBack || event.pointerType != "touch" || event.clientX > EDGE_WIDTH) return
        swipe =
            Swipe(
                pointerId = event.pointerId,
                // The canvas lives in a shadow root, which event.target hides from the window.
                target = event.composedPath()[0],
                startX = event.clientX,
                startY = event.clientY,
            )
    }

    private fun onMove(event: PointerEvent) {
        val current = swipe?.takeIf { it.pointerId == event.pointerId } ?: return
        if (!current.isBack) {
            val dx = event.clientX - current.startX
            val dy = abs(event.clientY - current.startY)
            if (maxOf(abs(dx), dy) < DRAG_SLOP) return
            if (dx <= dy) {
                // A scroll or a drag in another direction: leave it to Compose.
                swipe = null
                return
            }
            current.isBack = true
            current.target?.dispatchEvent(cancelEvent(event))
            dispatchOnBackStarted(current.toNavigationEvent(event))
        }
        event.stopPropagation()

        val time = event.timeStamp.toDouble()
        val elapsed = time - current.lastTime
        if (current.lastTime > 0 && elapsed > 0) current.velocity = (event.clientX - current.lastX) / elapsed
        current.lastX = event.clientX
        current.lastTime = time
        dispatchOnBackProgressed(current.toNavigationEvent(event))
    }

    private fun onEnd(event: PointerEvent, isCancelled: Boolean) {
        // isTrusted: skip the pointercancel this class sends to Compose itself.
        val current = swipe?.takeIf { it.pointerId == event.pointerId && event.isTrusted } ?: return
        swipe = null
        if (!current.isBack) return
        event.stopPropagation()

        val projectedDistance = current.lastX - current.startX + current.velocity * VELOCITY_PROJECTION_MS
        if (!isCancelled && projectedDistance > window.innerWidth / 2) {
            dispatchOnBackCompleted()
        } else {
            dispatchOnBackCancelled()
        }
    }

    private fun Swipe.toNavigationEvent(event: PointerEvent) =
        NavigationEvent(
            swipeEdge = NavigationEvent.EDGE_LEFT,
            progress = ((event.clientX - startX).toFloat() / window.innerWidth).coerceIn(0f, 1f),
            touchX = event.clientX.toFloat().coerceAtLeast(0f),
            touchY = event.clientY.toFloat().coerceAtLeast(0f),
        )

    private fun cancelEvent(event: PointerEvent) =
        PointerEvent(
            "pointercancel",
            PointerEventInit(
                pointerId = event.pointerId,
                pointerType = event.pointerType,
                bubbles = true,
                composed = true,
            ),
        )
}
