package de.tabmates.composeapp

import androidx.compose.runtime.Composable

/**
 * Reconciles the host platform's system bars (status + navigation) with the app's
 * active [darkTheme]. Android re-applies `enableEdgeToEdge` with a `SystemBarStyle` that
 * uses [darkTheme] for the `detectDarkMode` lambda, so the bar icons follow the in-app
 * `ThemeMode` override (Light / Dark / System) rather than mirroring the OS night-mode
 * flag. Web does the same through the page's `theme-color`, which colors the status bar of the
 * installed app. Other targets are no-ops because they don't expose a system bar concept here.
 */
@Composable
expect fun ApplySystemBars(darkTheme: Boolean)

/**
 * True when the host paints an opaque system navigation bar below the app, in a color the app
 * cannot set, instead of letting the app draw behind it.
 *
 * Only the web app installed on Android: Chrome ends the page above the system bar and fills the
 * bar with its own default, which is close to the theme background. The app's navigation bar uses
 * the background color there, so that the two read as one surface.
 */
expect fun hasOpaqueSystemNavigationBar(): Boolean
