package de.tabmates.composeapp

import kotlinx.browser.window

private const val STANDALONE_QUERY = "(display-mode: standalone)"

internal fun isAndroidUserAgent(): Boolean = window.navigator.userAgent.contains("Android", ignoreCase = true)

/** True when running as an installed app (home screen, launcher) rather than in a browser tab. */
internal fun isInstalledWebApp(): Boolean = window.matchMedia(STANDALONE_QUERY).matches

/** True in an app added to the iOS/iPadOS home screen: `navigator.standalone` exists only there. */
@OptIn(ExperimentalWasmJsInterop::class)
internal fun isIosHomeScreenApp(): Boolean = js("window.navigator.standalone === true")
