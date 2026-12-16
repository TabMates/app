package de.tabmates.composeapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import de.tabmates.core.designsystem.theme.md_theme_dark_background
import de.tabmates.core.designsystem.theme.md_theme_light_background
import kotlinx.browser.document
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement

@Composable
actual fun ApplySystemBars(darkTheme: Boolean) {
    LaunchedEffect(darkTheme) {
        val background = if (darkTheme) md_theme_dark_background else md_theme_light_background
        val cssColor = background.toCssHex()

        // index.html declares one tag per OS color scheme. Both get the same color, because the
        // in-app theme can differ from the OS one.
        val themeColorTags = document.querySelectorAll("meta[name='theme-color']")
        for (index in 0 until themeColorTags.length) {
            (themeColorTags.item(index) as? Element)?.setAttribute("content", cssColor)
        }
        (document.documentElement as? HTMLElement)?.style?.backgroundColor = cssColor
    }
}

actual fun hasOpaqueSystemNavigationBar(): Boolean = isAndroidUserAgent() && isInstalledWebApp()

private fun Color.toCssHex(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
