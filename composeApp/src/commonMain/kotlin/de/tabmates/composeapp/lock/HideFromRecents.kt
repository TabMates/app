package de.tabmates.composeapp.lock

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Keeps the app's content out of the preview the system shows when switching apps.
 *
 * The lock alone does not: it only closes on the way back in, while the preview is taken on the
 * way out.
 *
 * @param coverColor fills the preview where the app has to draw the replacement itself (iOS).
 */
@Composable
expect fun HideFromRecents(
    isHidden: Boolean,
    coverColor: Color,
)
