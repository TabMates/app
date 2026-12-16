package de.tabmates.composeapp.promo

import de.tabmates.composeapp.isAndroidUserAgent
import de.tabmates.composeapp.isInstalledWebApp
import kotlinx.browser.window

actual fun isAndroidBrowser(): Boolean = isAndroidUserAgent() && !isInstalledWebApp()

actual fun openAppPromoTarget(url: String) {
    window.location.href = url
}
