package de.tabmates.composeapp

import androidx.compose.runtime.Composable

@Composable
actual fun ApplySystemBars(darkTheme: Boolean) {
    // Desktop window has no system status/navigation bar to style.
}

actual fun hasOpaqueSystemNavigationBar(): Boolean = false
